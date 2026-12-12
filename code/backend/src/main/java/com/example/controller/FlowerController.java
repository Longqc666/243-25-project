package com.example.controller;

import com.example.auth.AllowedRoles;
import com.example.auth.Role;
import com.example.common.Result;
import com.example.entity.Flower;
import com.example.service.FlowerService;
import com.github.pagehelper.PageInfo;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * 花朵模块前端请求的接口入口
 */

@RestController
@RequestMapping("/flower")
public class FlowerController {

    @Resource
    private FlowerService flowerService;

    // 旧接口没有商家归属校验，禁止通过它直接改价、改库存或删除花束。
    @RequestMapping({"/add", "/update", "/deleteById/{id}"})
    public Result rejectLegacyWrite() {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "旧商品管理接口已停用");
    }

    /**
     * 分页查询
     */
    @GetMapping("/selectPage")
    @AllowedRoles(Role.ADMIN)
    public Result selectPage(Flower flower,
                             @RequestParam(defaultValue = "1") Integer pageNum,
                             @RequestParam(defaultValue = "5") Integer pageSize){
        PageInfo<Flower> pageInfo = flowerService.selectPage(flower,pageNum,pageSize);
        return Result.success(pageInfo);
    }
}
