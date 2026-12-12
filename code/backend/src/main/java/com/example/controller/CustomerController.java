package com.example.controller;

import com.example.auth.AllowedRoles;
import com.example.auth.CurrentUser;
import com.example.auth.Role;

import com.example.common.Result;
import com.example.entity.Customer;
import com.example.service.CustomerService;
import com.github.pagehelper.PageInfo;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 顾客模块前端请求的接口入口
 */

@RestController
@RequestMapping("/customer")
@AllowedRoles(Role.ADMIN)
public class CustomerController {

    @Resource
    private CustomerService customerService;

    /**
     * 新增
     */
    @PostMapping("/add")
    public Result add(@RequestBody Customer customer){
        customerService.add(customer);
        return Result.success();
    }

    /**
     * 更新
     */
    @PutMapping("/update")
    @AllowedRoles({Role.ADMIN, Role.CUSTOMER})
    public Result update(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser user,
                         @RequestBody Customer customer){
        user.requireOwnerOrAdmin(customer.getId());
        if (user.role() == Role.ADMIN) {
            customerService.updateById(customer);
        } else {
            customerService.updateOwnProfile(customer);
        }
        return Result.success();
    }

    /**
     * 根据id删除
     */
    @DeleteMapping("/deleteById/{id}")
    public Result delete(@PathVariable Integer id){
        customerService.deleteById(id);
        return Result.success();
    }

    /**
     * 分页查询
     */
    @GetMapping("/selectPage")
    public Result selectPage(Customer customer,
                             @RequestParam(defaultValue = "1") Integer pageNum,
                             @RequestParam(defaultValue = "5") Integer pageSize){
        PageInfo<Customer> pageInfo = customerService.selectPage(customer,pageNum,pageSize);
        return Result.success(pageInfo);
    }
}
