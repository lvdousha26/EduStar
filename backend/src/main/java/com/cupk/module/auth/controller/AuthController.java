package com.cupk.module.auth.controller;

import com.cupk.common.Result;
import com.cupk.module.auth.dto.LoginDTO;
import com.cupk.module.auth.dto.RefreshDTO;
import com.cupk.module.auth.dto.TokenDTO;
import com.cupk.module.auth.service.AuthService;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.CurrentUserInfoHolder;
import org.springframework.web.bind.annotation.*;

/**
 * 认证接口控制器
 *
 * @author edu-star
 * @since 1.0
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public Result<TokenDTO> login(@RequestBody LoginDTO dto) {
        TokenDTO token = authService.login(dto);
        return Result.success("登录成功", token);
    }

    /**
     * 获取当前用户信息
     */
    @GetMapping("/me")
    public Result<CurrentUserInfo> me() {
        return Result.success(CurrentUserInfoHolder.get());
    }

    /**
     * 刷新Token
     */
    @PostMapping("/refresh")
    public Result<TokenDTO> refresh(@RequestBody RefreshDTO dto) {
        TokenDTO token = authService.refresh(dto.getRefreshToken());
        return Result.success(token);
    }
}
