package com.elderly.controller;

import com.elderly.common.Result;
import com.elderly.dto.LoginDTO;
import com.elderly.dto.LoginResult;
import com.elderly.dto.RegisterDTO;
import com.elderly.service.SysUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录 / 注册 / 退出
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class LoginController {

    private final SysUserService sysUserService;

    /** 登录：返回 token + 用户信息 + 角色标识 */
    @PostMapping("/login")
    public Result<LoginResult> login(@Valid @RequestBody LoginDTO loginDTO) {
        return Result.success(sysUserService.login(loginDTO));
    }

    /** 退出登录（后端无状态，直接成功） */
    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.success();
    }

    /** 注册（默认 user 角色） */
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterDTO registerDTO) {
        sysUserService.register(registerDTO);
        return Result.success();
    }
}
