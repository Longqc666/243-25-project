package com.example.controller;

import com.example.common.CurrentUser;
import com.example.common.Result;
import com.example.dto.PlaceOrderRequest;
import com.example.service.OrderService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 下单与我的订单（FR-05、FR-06 / UC-03、UC-08）。
 * 顾客身份一律取自 CurrentUser，不接受请求体传入。
 */
@RestController
@RequestMapping("/orders")
public class OrderController {

    @Resource
    private OrderService orderService;

    /** 提交预订；同一幂等键重复提交返回首次订单 */
    @PostMapping("/place")
    public Result place(@RequestBody PlaceOrderRequest request) {
        return Result.success(orderService.placeOrder(request, CurrentUser.id()));
    }

    /** 我的订单：只返回本人，可按状态筛选并分页 */
    @GetMapping("/my")
    public Result my(@RequestParam(required = false) String status,
                     @RequestParam(defaultValue = "1") Integer pageNum,
                     @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.success(orderService.myOrders(CurrentUser.id(), status, pageNum, pageSize));
    }

    /** 订单详情：非本人返回统一拒绝提示 */
    @GetMapping("/{id}")
    public Result detail(@PathVariable Integer id) {
        return Result.success(orderService.detail(CurrentUser.id(), id));
    }
}
