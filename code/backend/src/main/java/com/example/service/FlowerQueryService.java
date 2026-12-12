package com.example.service;

import com.example.entity.Flower;
import com.example.entity.FlowerCatalogEntry;
import com.example.entity.FlowerSearchCriteria;
import com.example.entity.FlowerStatus;
import com.example.mapper.FlowerQueryMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class FlowerQueryService {
    private static final int PAGE_SIZE = 10;

    private final FlowerQueryMapper mapper;

    public FlowerQueryService(FlowerQueryMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageInfo<Flower> search(FlowerSearchCriteria criteria, int page) {
        if (page < 1 || page > Integer.MAX_VALUE / PAGE_SIZE) {
            throw new IllegalArgumentException("请输入有效的页码");
        }
        PageHelper.startPage(page, PAGE_SIZE, true).setReasonable(false);
        try {
            return PageInfo.of(mapper.search(criteria));
        } finally {
            PageHelper.clearPage();
        }
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public FilterOptions filterOptions() {
        return new FilterOptions(mapper.findVisibleColors(), mapper.findVisibleFestivals());
    }

    public Optional<Detail> find(int id) {
        return Optional.ofNullable(mapper.find(id)).map(Detail::from);
    }

    public record FilterOptions(List<String> colors, List<String> festivals) {
    }

    public record Detail(int id, String status, boolean bookable, String name, String image, String meaning,
                         String occasion, BigDecimal price, Integer stock, String merchantName,
                         LocalDate earliestDeliveryDate) {
        private static Detail from(FlowerCatalogEntry flower) {
            if (flower.getStatus() != FlowerStatus.ON_SHELF) {
                return new Detail(flower.getId(), "OFF_SHELF", false, null, null, null, null,
                        null, null, null, null);
            }
            int stock = flower.getStock() == null ? 0 : Math.max(0, flower.getStock());
            return new Detail(flower.getId(), stock > 0 ? "ON_SHELF" : "SOLD_OUT", stock > 0,
                    flower.getName(), flower.getImage(), flower.getMeaning(), flower.getOccasion(),
                    flower.getPrice(), stock, flower.getMerchantName(), flower.getEarliestDeliveryDate());
        }
    }
}
