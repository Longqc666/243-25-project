package com.example.controller;

import com.example.auth.AllowedRoles;
import com.example.auth.CurrentUser;
import com.example.auth.Role;

import com.example.common.Result;
import com.example.entity.Employee;
import com.example.service.EmployeeService;
import com.github.pagehelper.PageInfo;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 员工模块前端请求的接口入口
 */

@RestController
@RequestMapping("/employee")
@AllowedRoles(Role.ADMIN)
public class EmployeeController {

    @Resource
    private EmployeeService employeeService;

    /**
     * 新增
     */
    @PostMapping("/add")
    public Result add(@RequestBody Employee employee){
        employeeService.add(employee);
        return Result.success();
    }

    /**
     * 更新
     */
    @PutMapping("/update")
    @AllowedRoles({Role.ADMIN, Role.EMPLOYEE})
    public Result update(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser user,
                         @RequestBody Employee employee){
        user.requireOwnerOrAdmin(employee.getId());
        if (user.role() == Role.ADMIN) {
            employeeService.updateById(employee);
        } else {
            employeeService.updateOwnProfile(employee);
        }
        return Result.success();
    }

    /**
     * 根据id删除
     */
    @DeleteMapping("/deleteById/{id}")
    public Result delete(@PathVariable Integer id){
        employeeService.deleteById(id);
        return Result.success();
    }

    /**
     * 分页查询
     */
    @GetMapping("/selectPage")
    public Result selectPage(Employee employee,
                             @RequestParam(defaultValue = "1") Integer pageNum,
                             @RequestParam(defaultValue = "5") Integer pageSize){
        PageInfo<Employee> pageInfo = employeeService.selectPage(employee,pageNum,pageSize);
        return Result.success(pageInfo);
    }
}
