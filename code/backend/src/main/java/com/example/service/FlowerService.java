package com.example.service;

import com.example.common.CurrentUser;
import com.example.common.FlowerDictionary;
import com.example.entity.Flower;
import com.example.entity.FlowerStatus;
import com.example.exception.CustomException;
import com.example.mapper.FlowerMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 花束发布与管理（FR-01 / FR-02，UC-01 / UC-07）。
 *
 * <p>职责边界：</p>
 * <ul>
 *   <li>商家归属只从当前登录身份取，请求体里的 {@code merchantId} 一律忽略；</li>
 *   <li>发布默认 {@code OFF_SHELF}，上架/下架走独立方法，编辑不能顺带改状态；</li>
 *   <li>编辑、删除、上下架都要校验“这束花是不是当前商家的”，越权返回 403；</li>
 *   <li>所有写操作先逐项校验再落库，校验不通过不产生任何数据变更。</li>
 * </ul>
 */
@Service
public class FlowerService {

    private static final int DEFAULT_PAGE_SIZE = 5;
    private static final int MAX_PAGE_SIZE = 50;
    private static final int MAX_STOCK = 99999;
    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_MEANING_LENGTH = 255;
    private static final int MAX_FESTIVAL_LENGTH = 128;
    private static final int MAX_IMAGE_LENGTH = 500;
    private static final BigDecimal MAX_PRICE = new BigDecimal("999999.99");
    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png");

    private final FlowerMapper flowerMapper;

    public FlowerService(FlowerMapper flowerMapper) {
        this.flowerMapper = flowerMapper;
    }

    /**
     * 发布花束：默认“待上架”，商家归属取当前登录身份。
     */
    @Transactional
    public Flower add(Flower input, int merchantId) {
        normalize(input);
        validate(input);
        ensureUniqueName(input.getName(), merchantId, null);

        input.setId(null);
        input.setMerchantId(merchantId);
        input.setStatus(FlowerStatus.OFF_SHELF);
        input.setListedAt(null);
        input.setVersion(0L);
        flowerMapper.insert(input);
        return input;
    }

    /**
     * 编辑花束：只接受可编辑字段，状态、归属、上架时间不接受前端传值。
     */
    @Transactional
    public Flower updateById(Flower input, int merchantId) {
        if (input.getId() == null) {
            throw new CustomException("花束编号不能为空", "400");
        }
        Flower db = requireOwned(input.getId(), merchantId);

        normalize(input);
        validate(input);
        ensureUniqueName(input.getName(), merchantId, input.getId());

        db.setName(input.getName());
        db.setMeaning(input.getMeaning());
        db.setPrice(input.getPrice());
        db.setStock(input.getStock());
        db.setImage(input.getImage());
        db.setCategory(input.getCategory());
        db.setOccasion(input.getOccasion());
        db.setColor(input.getColor());
        db.setFestival(input.getFestival());
        db.setEarliestDeliveryDate(input.getEarliestDeliveryDate());
        if (db.getVersion() == null) {
            db.setVersion(0L);
        }
        if (flowerMapper.updateById(db) == 0) {
            throw new CustomException("花束已被其他操作修改，请刷新后重试", "409");
        }
        return flowerMapper.selectById(input.getId());
    }

    /**
     * 上架：本人花束、基础信息完整才允许；重复上架直接返回当前状态。
     */
    @Transactional
    public Flower publish(int id, int merchantId) {
        Flower db = requireOwned(id, merchantId);
        if (db.getStatus() == FlowerStatus.ON_SHELF) {
            return db;
        }
        validate(db);
        db.setStatus(FlowerStatus.ON_SHELF);
        db.setListedAt(LocalDateTime.now());
        return saveWithVersion(db);
    }

    /**
     * 下架：本人花束；重复下架直接返回当前状态。
     */
    @Transactional
    public Flower unpublish(int id, int merchantId) {
        Flower db = requireOwned(id, merchantId);
        if (db.getStatus() == FlowerStatus.OFF_SHELF) {
            return db;
        }
        db.setStatus(FlowerStatus.OFF_SHELF);
        return saveWithVersion(db);
    }

    /**
     * 删除：商家只能删本人花束，管理员可做内容清理；已有订单明细的花束不能物理删除。
     */
    @Transactional
    public void deleteById(int id, CurrentUser user) {
        Flower db = flowerMapper.selectById(id);
        if (db == null) {
            throw new CustomException("花束不存在", "404");
        }
        if (!user.isAdmin() && !Integer.valueOf(user.id()).equals(db.getMerchantId())) {
            throw new CustomException("无权操作他人的花束", "403");
        }
        if (flowerMapper.countOrderItems(id) > 0) {
            throw new CustomException("该花束已有订单记录，不能删除；请改为下架", "409");
        }
        flowerMapper.deleteById(id);
    }

    /**
     * 管理员视角：全量分页。
     */
    public PageInfo<Flower> selectPage(String keyword, String status, Integer pageNum, Integer pageSize) {
        startPage(pageNum, pageSize);
        try {
            return PageInfo.of(flowerMapper.selectPageAll(trimToNull(keyword), normalizeStatus(status)));
        } finally {
            PageHelper.clearPage();
        }
    }

    /**
     * 商家视角：只返回本人花束。
     */
    public PageInfo<Flower> selectMyPage(int merchantId, String keyword, String status,
                                         Integer pageNum, Integer pageSize) {
        startPage(pageNum, pageSize);
        try {
            return PageInfo.of(flowerMapper.selectPageByMerchant(merchantId, trimToNull(keyword),
                    normalizeStatus(status)));
        } finally {
            PageHelper.clearPage();
        }
    }

    private Flower saveWithVersion(Flower db) {
        if (db.getVersion() == null) {
            db.setVersion(0L);
        }
        if (flowerMapper.updateById(db) == 0) {
            throw new CustomException("花束已被其他操作修改，请刷新后重试", "409");
        }
        return flowerMapper.selectById(db.getId());
    }

    private Flower requireOwned(Integer id, int merchantId) {
        Flower db = flowerMapper.selectById(id);
        if (db == null) {
            throw new CustomException("花束不存在", "404");
        }
        if (!Integer.valueOf(merchantId).equals(db.getMerchantId())) {
            throw new CustomException("无权操作他人的花束", "403");
        }
        return db;
    }

    private void ensureUniqueName(String name, int merchantId, Integer excludeId) {
        if (flowerMapper.countByNameAndMerchant(name, merchantId, excludeId) > 0) {
            throw new CustomException("你已发布过同名花束，请换一个花名", "409");
        }
    }

    private void startPage(Integer pageNum, Integer pageSize) {
        int page = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int size = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        PageHelper.startPage(page, size);
    }

    private String normalizeStatus(String status) {
        String value = trimToNull(status);
        if (value != null && !FlowerStatus.ON_SHELF.name().equals(value) && !FlowerStatus.OFF_SHELF.name().equals(value)) {
            throw new CustomException("状态筛选值无效", "400");
        }
        return value;
    }

    private void normalize(Flower flower) {
        flower.setName(trimToNull(flower.getName()));
        flower.setMeaning(trimToNull(flower.getMeaning()));
        flower.setImage(trimToNull(flower.getImage()));
        flower.setCategory(trimToNull(flower.getCategory()));
        flower.setOccasion(trimToNull(flower.getOccasion()));
        flower.setColor(trimToNull(flower.getColor()));
        flower.setFestival(trimToNull(flower.getFestival()));
    }

    /**
     * 逐项校验，能一次报出多个问题，避免用户改一个提交一次。
     */
    private void validate(Flower flower) {
        List<String> errors = new ArrayList<>();

        if (flower.getName() == null) {
            errors.add("请输入花名");
        } else if (flower.getName().length() > MAX_NAME_LENGTH) {
            errors.add("花名不能超过 " + MAX_NAME_LENGTH + " 个字符");
        }

        if (flower.getPrice() == null) {
            errors.add("请输入单价");
        } else if (flower.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            errors.add("单价必须大于 0");
        } else if (flower.getPrice().stripTrailingZeros().scale() > 2) {
            errors.add("单价最多保留两位小数");
        } else if (flower.getPrice().compareTo(MAX_PRICE) > 0) {
            errors.add("单价不能超过 " + MAX_PRICE);
        }

        if (flower.getStock() == null) {
            errors.add("请输入可预订数量");
        } else if (flower.getStock() < 0) {
            errors.add("可预订数量不能小于 0");
        } else if (flower.getStock() > MAX_STOCK) {
            errors.add("可预订数量不能超过 " + MAX_STOCK);
        }

        if (flower.getImage() == null) {
            errors.add("请上传花束图片");
        } else if (flower.getImage().length() > MAX_IMAGE_LENGTH) {
            errors.add("图片地址过长");
        } else if (!hasAllowedImageExtension(flower.getImage())) {
            errors.add("图片只支持 jpg/jpeg/png 格式");
        }

        if (!FlowerDictionary.isValidCategory(flower.getCategory())) {
            errors.add("分类不在可选范围内，请重新选择");
        }
        if (!FlowerDictionary.isValidColor(flower.getColor())) {
            errors.add("颜色不在可选范围内，请重新选择");
        }
        if (!FlowerDictionary.isValidOccasion(flower.getOccasion())) {
            errors.add("适用场景不在可选范围内，请重新选择");
        }

        if (flower.getMeaning() != null && flower.getMeaning().length() > MAX_MEANING_LENGTH) {
            errors.add("花语不能超过 " + MAX_MEANING_LENGTH + " 个字符");
        }
        if (flower.getFestival() != null && flower.getFestival().length() > MAX_FESTIVAL_LENGTH) {
            errors.add("节日档期不能超过 " + MAX_FESTIVAL_LENGTH + " 个字符");
        }
        if (flower.getEarliestDeliveryDate() != null
                && flower.getEarliestDeliveryDate().isBefore(LocalDate.now())) {
            errors.add("最早送达日期不能早于今天");
        }

        if (!errors.isEmpty()) {
            throw new CustomException(String.join("；", errors), "400");
        }
    }

    private boolean hasAllowedImageExtension(String image) {
        String path = image;
        int query = path.indexOf('?');
        if (query >= 0) {
            path = path.substring(0, query);
        }
        int fragment = path.indexOf('#');
        if (fragment >= 0) {
            path = path.substring(0, fragment);
        }
        int dot = path.lastIndexOf('.');
        if (dot < 0 || dot == path.length() - 1) {
            return false;
        }
        return IMAGE_EXTENSIONS.contains(path.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
