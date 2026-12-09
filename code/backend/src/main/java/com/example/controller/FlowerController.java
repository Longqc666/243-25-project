package com.example.controller;

import com.example.common.Result;
import com.example.entity.Flower;
import com.example.service.FlowerService;
import com.github.pagehelper.PageInfo;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 花朵模块前端请求的接口入口
 */

@RestController
@RequestMapping("/flower")
public class FlowerController {

    @Resource
    private FlowerService flowerService;

    /**
     * 新增
     */
    @PostMapping("/add")
    public Result add(@RequestBody Flower flower){
        flowerService.add(flower);
        return Result.success();
    }

    /**
     * 更新
     */
    @PutMapping("/update")
    public Result update(@RequestBody Flower flower){
        flowerService.updateById(flower);
        return Result.success();
    }


    /**
     * 根据id删除
     */
    @DeleteMapping("/deleteById/{id}")
    public Result delete(@PathVariable Integer id){
        flowerService.deleteById(id);
        return Result.success();
    }

    /**
     * 分页查询
     */
    @GetMapping("/selectPage")
    public Result selectPage(Flower flower,
                             @RequestParam(defaultValue = "1") Integer pageNum,
                             @RequestParam(defaultValue = "5") Integer pageSize){
        PageInfo<Flower> pageInfo = flowerService.selectPage(flower,pageNum,pageSize);
        return Result.success(pageInfo);
    }
}
