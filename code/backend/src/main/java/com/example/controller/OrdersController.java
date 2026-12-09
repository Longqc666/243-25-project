package com.example.controller;

import com.example.common.Result;
import com.example.entity.Customer;
import com.example.entity.Orders;
import com.example.service.CustomerService;
import com.example.service.OrdersService;
import com.github.pagehelper.PageInfo;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 订单模块前端请求的接口入口
 */

@RestController
@RequestMapping("/orders")
public class OrdersController {

    @Resource
    private OrdersService ordersService;
    @Resource
    private CustomerService customerService;


    /**
     * 新增
     */
    @PostMapping("/add")
    public Result add(@RequestBody Orders orders){
        System.out.println("接收到参数: " + orders);

        ordersService.add(orders);
        return Result.success();
    }
    
    /**
     * 更新
     */
    @PutMapping("/update")
    public Result update(@RequestBody Orders orders){
        ordersService.updateById(orders);
        return Result.success();
    }


    /**
     * 根据id删除
     */
    @DeleteMapping("/deleteById/{id}")
    public Result delete(@PathVariable Integer id){
        ordersService.deleteById(id);
        return Result.success();
    }

    /**
     * 分页查询
     */
    @GetMapping("/selectPage")
    public Result selectPage(
                             @RequestParam Integer customerId,
                             @RequestParam String role,
                             @RequestParam(defaultValue = "1") Integer pageNum,
                             @RequestParam(defaultValue = "5") Integer pageSize){
        PageInfo<Orders> pageInfo = ordersService.selectPage(customerId,role,pageNum,pageSize);
        return Result.success(pageInfo);
    }


    /**
     *  查询名字
     */
    @GetMapping("getName")
    public Result getName(@RequestParam String name){
        Customer customer = customerService.getByName(name);
        if (customer == null) {
            return Result.success(-1);
        }
        return Result.success(customer.getId());
    }
}
