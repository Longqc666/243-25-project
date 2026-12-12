package com.example.service;

import com.example.auth.CurrentUser;
import com.example.auth.Role;
import com.example.entity.Orders;
import com.example.mapper.OrdersMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

@Service
public class OrdersService {
    private final OrdersMapper orders;

    public OrdersService(OrdersMapper orders) {
        this.orders = orders;
    }

    public PageInfo<Orders> selectPage(CurrentUser user, Integer customerId, String customerName,
                                       String status, int pageNum, int pageSize) {
        if (status != null && !Set.of("VALID", "CANCELLED", "COMPLETED").contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "订单状态无效");
        }
        if (pageSize < 1 || pageSize > 100 || pageNum < 1 || pageNum > Integer.MAX_VALUE / pageSize) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "分页参数无效");
        }
        if (user.role() != Role.ADMIN) {
            customerId = user.role() == Role.CUSTOMER ? user.id() : null;
            customerName = null;
        } else if (customerId != null && customerId == 0) {
            customerId = null;
        }
        Integer merchantId = user.role() == Role.EMPLOYEE ? user.id() : null;
        try {
            PageHelper.startPage(pageNum, pageSize);
            return PageInfo.of(orders.selectPage(customerId, merchantId, customerName, status));
        } finally {
            PageHelper.clearPage();
        }
    }
}
