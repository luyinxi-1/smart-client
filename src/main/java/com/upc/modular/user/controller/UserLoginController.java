package com.upc.modular.user.controller;


import com.upc.common.responseparam.R;
import com.upc.modular.user.service.IUserLoginService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;

/**
 * <p>
 *  前端控制器
 * </p>
 *
 * @author la
 * @since 2025-08-28
 */
@Api(tags = "用户管理")
@RestController
@RequestMapping("/user-login")
public class UserLoginController {

    @Autowired
    private IUserLoginService userLoginService;;


    @ApiOperation(value = "存储当前登录用户的user_id")
    @PostMapping("/saveUserId")
    public R<String> saveUserId(@RequestParam Long userId) {
        Boolean saved = userLoginService.saveUserId(userId);
        return saved ? R.ok("保存成功") : R.fail("保存失败");
    }

    @ApiOperation(value = "获取最后一次登录的用户ID")
    @GetMapping("/getUserId")
    public R<Long> getUserId() {
        Long userId = userLoginService.getUserId();
        return R.ok(userId);
    }

    @ApiOperation(value = "获取当前登录的用户ID")
    @GetMapping("/getCurrentUserId")
    public R<Long> getCurrentUserId(HttpServletRequest request) {
        String token = request.getHeader("token");
        Long userId = userLoginService.getCurrentUserIdByToken(token);
        return R.ok(userId);
    }

}
