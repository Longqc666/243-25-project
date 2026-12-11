package com.example.service;

import com.example.common.CurrentUser;
import com.example.entity.Flower;
import com.example.entity.FlowerStatus;
import com.example.exception.CustomException;
import com.example.mapper.FlowerMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 花束发布/管理服务层测试：默认状态、归属、校验、上下架、删除。
 */
@ExtendWith(MockitoExtension.class)
class FlowerServiceTest {

    private static final int MERCHANT_ID = 7;
    private static final int OTHER_MERCHANT_ID = 8;

    @Mock
    private FlowerMapper flowerMapper;

    @InjectMocks
    private FlowerService flowerService;

    @Test
    void addDefaultsToOffShelfAndUsesLoginMerchant() {
        when(flowerMapper.countByNameAndMerchant("红玫瑰·初见", MERCHANT_ID, null)).thenReturn(0);

        Flower input = validFlower();
        // 前端伪造的归属、状态、版本必须被忽略
        input.setId(99);
        input.setMerchantId(OTHER_MERCHANT_ID);
        input.setStatus(FlowerStatus.ON_SHELF);
        input.setListedAt(LocalDateTime.now());
        input.setVersion(12L);

        Flower saved = flowerService.add(input, MERCHANT_ID);

        ArgumentCaptor<Flower> captor = ArgumentCaptor.forClass(Flower.class);
        verify(flowerMapper).insert(captor.capture());
        Flower inserted = captor.getValue();
        assertThat(inserted.getMerchantId()).isEqualTo(MERCHANT_ID);
        assertThat(inserted.getStatus()).isEqualTo(FlowerStatus.OFF_SHELF);
        assertThat(inserted.getListedAt()).isNull();
        assertThat(inserted.getVersion()).isZero();
        assertThat(inserted.getId()).isNull();
        assertThat(saved.getName()).isEqualTo("红玫瑰·初见");
    }

    @Test
    void addRejectsInvalidFieldsWithoutWriting() {
        Flower input = validFlower();
        input.setName("   ");
        input.setPrice(BigDecimal.ZERO);
        input.setStock(-1);
        input.setImage("http://localhost:9091/files/download/a.gif");
        input.setCategory("不存在的分类");
        input.setEarliestDeliveryDate(LocalDate.now().minusDays(1));

        assertThatThrownBy(() -> flowerService.add(input, MERCHANT_ID))
                .isInstanceOf(CustomException.class)
                .hasMessageContaining("请输入花名")
                .hasMessageContaining("单价必须大于 0")
                .hasMessageContaining("可预订数量不能小于 0")
                .hasMessageContaining("图片只支持 jpg/jpeg/png 格式")
                .hasMessageContaining("分类不在可选范围内")
                .hasMessageContaining("最早送达日期不能早于今天");

        verifyNoInteractions(flowerMapper);
    }

    @Test
    void addRejectsDuplicateNameForSameMerchant() {
        when(flowerMapper.countByNameAndMerchant("红玫瑰·初见", MERCHANT_ID, null)).thenReturn(1);

        assertThatThrownBy(() -> flowerService.add(validFlower(), MERCHANT_ID))
                .isInstanceOf(CustomException.class)
                .hasMessageContaining("同名花束");

        verify(flowerMapper, never()).insert(any());
    }

    @Test
    void updateRejectsOtherMerchantsBouquet() {
        Flower db = existingFlower(FlowerStatus.OFF_SHELF, OTHER_MERCHANT_ID);
        when(flowerMapper.selectById(3)).thenReturn(db);

        CustomException error = catchCustomException(() -> flowerService.updateById(validFlowerWithId(3), MERCHANT_ID));

        assertThat(error.getCode()).isEqualTo("403");
        assertThat(error.getMsg()).contains("他人的花束");
        verify(flowerMapper, never()).updateById(any());
    }

    @Test
    void updateKeepsStatusAndMerchantAndBumpsVersion() {
        Flower db = existingFlower(FlowerStatus.ON_SHELF, MERCHANT_ID);
        db.setVersion(4L);
        when(flowerMapper.selectById(3)).thenReturn(db);
        when(flowerMapper.countByNameAndMerchant("新名字", MERCHANT_ID, 3)).thenReturn(0);
        when(flowerMapper.updateById(any(Flower.class))).thenReturn(1);

        Flower request = validFlowerWithId(3);
        request.setName("新名字");
        request.setPrice(new BigDecimal("288.00"));
        request.setStatus(FlowerStatus.OFF_SHELF);      // 请求体里的状态不生效
        request.setMerchantId(OTHER_MERCHANT_ID);       // 请求体里的归属不生效
        flowerService.updateById(request, MERCHANT_ID);

        ArgumentCaptor<Flower> captor = ArgumentCaptor.forClass(Flower.class);
        verify(flowerMapper).updateById(captor.capture());
        Flower updated = captor.getValue();
        assertThat(updated.getName()).isEqualTo("新名字");
        assertThat(updated.getPrice()).isEqualByComparingTo("288.00");
        assertThat(updated.getStatus()).isEqualTo(FlowerStatus.ON_SHELF);
        assertThat(updated.getMerchantId()).isEqualTo(MERCHANT_ID);
        assertThat(updated.getVersion()).isEqualTo(4L);
    }

    @Test
    void updateReportsConflictWhenVersionChanged() {
        Flower db = existingFlower(FlowerStatus.OFF_SHELF, MERCHANT_ID);
        when(flowerMapper.selectById(3)).thenReturn(db);
        when(flowerMapper.countByNameAndMerchant("红玫瑰·初见", MERCHANT_ID, 3)).thenReturn(0);
        when(flowerMapper.updateById(any(Flower.class))).thenReturn(0);

        assertThatThrownBy(() -> flowerService.updateById(validFlowerWithId(3), MERCHANT_ID))
                .isInstanceOf(CustomException.class)
                .hasMessageContaining("刷新后重试");
    }

    @Test
    void publishTurnsOnShelfAndRecordsListedTime() {
        Flower db = existingFlower(FlowerStatus.OFF_SHELF, MERCHANT_ID);
        when(flowerMapper.selectById(3)).thenReturn(db);
        when(flowerMapper.updateById(any(Flower.class))).thenReturn(1);

        Flower published = flowerService.publish(3, MERCHANT_ID);

        assertThat(published.getStatus()).isEqualTo(FlowerStatus.ON_SHELF);
        assertThat(published.getListedAt()).isNotNull();
        verify(flowerMapper).updateById(db);
    }

    @Test
    void publishRejectsBouquetWithoutImage() {
        Flower db = existingFlower(FlowerStatus.OFF_SHELF, MERCHANT_ID);
        db.setImage(null);
        when(flowerMapper.selectById(3)).thenReturn(db);

        assertThatThrownBy(() -> flowerService.publish(3, MERCHANT_ID))
                .isInstanceOf(CustomException.class)
                .hasMessageContaining("请上传花束图片");
        verify(flowerMapper, never()).updateById(any());
    }

    @Test
    void publishRejectsOtherMerchantsBouquet() {
        Flower db = existingFlower(FlowerStatus.OFF_SHELF, OTHER_MERCHANT_ID);
        when(flowerMapper.selectById(3)).thenReturn(db);

        CustomException error = catchCustomException(() -> flowerService.publish(3, MERCHANT_ID));

        assertThat(error.getCode()).isEqualTo("403");
        verify(flowerMapper, never()).updateById(any());
    }

    @Test
    void unpublishIsIdempotent() {
        Flower db = existingFlower(FlowerStatus.OFF_SHELF, MERCHANT_ID);
        when(flowerMapper.selectById(3)).thenReturn(db);

        Flower result = flowerService.unpublish(3, MERCHANT_ID);

        assertThat(result.getStatus()).isEqualTo(FlowerStatus.OFF_SHELF);
        verify(flowerMapper, never()).updateById(any());
    }

    @Test
    void deleteRejectsBouquetWithOrderHistory() {
        Flower db = existingFlower(FlowerStatus.OFF_SHELF, MERCHANT_ID);
        when(flowerMapper.selectById(3)).thenReturn(db);
        when(flowerMapper.countOrderItems(3)).thenReturn(2);

        assertThatThrownBy(() -> flowerService.deleteById(3, new CurrentUser(MERCHANT_ID, "EMPLOYEE")))
                .isInstanceOf(CustomException.class)
                .hasMessageContaining("已有订单记录");
        verify(flowerMapper, never()).deleteById(anyInt());
    }

    @Test
    void adminCanDeleteOthersBouquetWithoutOrders() {
        Flower db = existingFlower(FlowerStatus.OFF_SHELF, OTHER_MERCHANT_ID);
        when(flowerMapper.selectById(3)).thenReturn(db);
        when(flowerMapper.countOrderItems(3)).thenReturn(0);

        flowerService.deleteById(3, new CurrentUser(1, "ADMIN"));

        verify(flowerMapper).deleteById(3);
    }

    private Flower validFlower() {
        Flower flower = new Flower();
        flower.setName("红玫瑰·初见");
        flower.setMeaning("热烈的爱");
        flower.setPrice(new BigDecimal("199.00"));
        flower.setStock(10);
        flower.setImage("http://localhost:9091/files/download/abc.png");
        flower.setCategory("玫瑰");
        flower.setColor("红色");
        flower.setOccasion("表白");
        flower.setFestival("情人节");
        flower.setEarliestDeliveryDate(LocalDate.now().plusDays(1));
        return flower;
    }

    private Flower validFlowerWithId(int id) {
        Flower flower = validFlower();
        flower.setId(id);
        return flower;
    }

    private Flower existingFlower(FlowerStatus status, int merchantId) {
        Flower flower = validFlowerWithId(3);
        flower.setMerchantId(merchantId);
        flower.setStatus(status);
        flower.setVersion(0L);
        if (status == FlowerStatus.ON_SHELF) {
            flower.setListedAt(LocalDateTime.now().minusDays(1));
        }
        return flower;
    }

    private CustomException catchCustomException(Runnable action) {
        try {
            action.run();
        } catch (CustomException e) {
            return e;
        }
        throw new AssertionError("预期抛出 CustomException，但没有抛出");
    }
}
