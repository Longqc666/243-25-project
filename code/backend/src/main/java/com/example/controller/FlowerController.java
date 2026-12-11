package com.example.controller;

import com.example.common.CurrentUser;
import com.example.common.CurrentUserProvider;
import com.example.common.Result;
import com.example.entity.Flower;
import com.example.exception.CustomException;
import com.example.service.FlowerService;
import com.github.pagehelper.PageInfo;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 花朵模块前端请求的接口入口。
 *
 * <p>写接口都从登录身份取商家 id，不接受请求体里的 merchantId；
 * 未登录返回 401，非商家返回 403，操作他人花束返回 403。</p>
 */
@RestController
@RequestMapping("/flower")
public class FlowerController {

    private final FlowerService flowerService;
    private final CurrentUserProvider currentUserProvider;

    public FlowerController(FlowerService flowerService, CurrentUserProvider currentUserProvider) {
        this.flowerService = flowerService;
        this.currentUserProvider = currentUserProvider;
    }

    /**
     * 发布花束：默认待上架，顾客检索不到。
     */
    @PostMapping("/add")
    public Result add(@RequestBody Flower flower, HttpServletRequest request) {
        CurrentUser user = currentUserProvider.requireEmployee(request);
        return Result.success(flowerService.add(flower, user.id()));
    }

    /**
     * 编辑本人花束；不能通过本接口改上下架状态和归属。
     */
    @PutMapping("/update")
    public Result update(@RequestBody Flower flower, HttpServletRequest request) {
        CurrentUser user = currentUserProvider.requireEmployee(request);
        return Result.success(flowerService.updateById(flower, user.id()));
    }

    /**
     * 根据 id 删除：商家只能删本人花束，管理员可做内容清理。
     */
    @DeleteMapping("/deleteById/{id}")
    public Result delete(@PathVariable Integer id, HttpServletRequest request) {
        CurrentUser user = currentUserProvider.requireEmployeeOrAdmin(request);
        flowerService.deleteById(requireId(id), user);
        return Result.success();
    }

    /**
     * 分页查询：管理员看全量，商家只看本人。
     */
    @GetMapping("/selectPage")
    public Result selectPage(@RequestParam(required = false) String keyword,
                             @RequestParam(required = false) String status,
                             @RequestParam(defaultValue = "1") Integer pageNum,
                             @RequestParam(defaultValue = "5") Integer pageSize,
                             HttpServletRequest request) {
        CurrentUser user = currentUserProvider.requireEmployeeOrAdmin(request);
        PageInfo<Flower> pageInfo = user.isAdmin()
                ? flowerService.selectPage(keyword, status, pageNum, pageSize)
                : flowerService.selectMyPage(user.id(), keyword, status, pageNum, pageSize);
        return Result.success(pageInfo);
    }

    /**
     * 我的花束：只返回当前商家发布的花束。
     */
    @GetMapping("/my")
    public Result my(@RequestParam(required = false) String keyword,
                     @RequestParam(required = false) String status,
                     @RequestParam(defaultValue = "1") Integer pageNum,
                     @RequestParam(defaultValue = "5") Integer pageSize,
                     HttpServletRequest request) {
        CurrentUser user = currentUserProvider.requireEmployee(request);
        return Result.success(flowerService.selectMyPage(user.id(), keyword, status, pageNum, pageSize));
    }

    /**
     * 上架本人花束。
     */
    @PutMapping("/publish/{id}")
    public Result publish(@PathVariable Integer id, HttpServletRequest request) {
        CurrentUser user = currentUserProvider.requireEmployee(request);
        return Result.success(flowerService.publish(requireId(id), user.id()));
    }

    /**
     * 下架本人花束。
     */
    @PutMapping("/unpublish/{id}")
    public Result unpublish(@PathVariable Integer id, HttpServletRequest request) {
        CurrentUser user = currentUserProvider.requireEmployee(request);
        return Result.success(flowerService.unpublish(requireId(id), user.id()));
    }

    private int requireId(Integer id) {
        if (id == null || id < 1) {
            throw new CustomException("花束编号无效", "400");
        }
        return id;
    }
}
