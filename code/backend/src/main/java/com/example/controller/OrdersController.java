package com.example.controller;

import com.example.auth.CurrentUser;
import com.example.common.Result;
import com.example.service.OrdersService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/orders")
public class OrdersController {
    private final OrdersService orders;

    public OrdersController(OrdersService orders) {
        this.orders = orders;
    }

    @GetMapping("/selectPage")
    public Result selectPage(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser user,
                             @RequestParam(required = false) Integer customerId,
                             @RequestParam(required = false) String customerName,
                             @RequestParam(required = false) String status,
                             @RequestParam(defaultValue = "1") int pageNum,
                             @RequestParam(defaultValue = "10") int pageSize) {
        return Result.success(orders.selectPage(user, customerId, customerName, status, pageNum, pageSize));
    }

    // 旧入口不具备事务和流水保障，任何角色都不能直接改写历史订单。
    @RequestMapping(path = {"/add", "/update", "/deleteById/{id}"},
            method = {RequestMethod.POST, RequestMethod.PUT, RequestMethod.DELETE})
    public Result rejectLegacyWrite() {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "请使用预订或取消操作");
    }
}
