package com.example.controller;

import com.example.auth.AllowedRoles;
import com.example.auth.CurrentUser;
import com.example.auth.Role;
import com.example.common.Result;
import com.example.dto.PlaceOrderRequest;
import com.example.exception.CustomException;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.server.ResponseStatusException;
import com.example.service.OrderService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 下单与我的订单（FR-05、FR-06 / UC-03、UC-08）。
 *
 * <p>顾客身份一律取自登录态（{@link CurrentUser}），不接受请求体传入。</p>
 */
@RestController
@RequestMapping("/orders")
@AllowedRoles(Role.CUSTOMER)
public class OrderController {

    @Resource
    private OrderService orderService;

    /** 提交预订；同一幂等键重复提交返回首次订单。 */
    @PostMapping("/place")
    public Result place(@RequestBody PlaceOrderRequest request,
                        @RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser user) {
        return Result.success(orderService.placeOrder(request, user.id()));
    }

    /** 我的订单：只返回本人，可按状态筛选并分页。 */
    @GetMapping("/my")
    public Result my(@RequestParam(required = false) String status,
                     @RequestParam(defaultValue = "1") Integer pageNum,
                     @RequestParam(defaultValue = "10") Integer pageSize,
                     @RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser user) {
        return Result.success(orderService.myOrders(user.id(), status, pageNum, pageSize));
    }

    /** 订单详情：非本人返回统一拒绝提示。 */
    @GetMapping("/{id}")
    public Result detail(@PathVariable Integer id,
                         @RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser user) {
        return Result.success(orderService.detail(user.id(), id));
    }

    /** 取消本人有效订单；同一取消键重复提交返回首次结果。 */
    @PostMapping("/{id}/cancel")
    public Result cancel(@PathVariable Integer id,
                         @RequestBody CancelRequest request,
                         @RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser user) {
        try {
            return Result.success(orderService.cancelOrder(id, user.id(), request.cancelIdempotencyKey()));
        } catch (CustomException e) {
            throw new ResponseStatusException(HttpStatusCode.valueOf(Integer.parseInt(e.getCode())), e.getMsg());
        }
    }

    record CancelRequest(String cancelIdempotencyKey) {}
}
