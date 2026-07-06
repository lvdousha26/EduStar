package com.cupk.module.user.controller;

import com.cupk.common.infrastructure.Result;
import com.cupk.module.user.entity.User;
import com.cupk.module.user.mapper.UserMapper;
import com.cupk.module.role.entity.SysRole;
import com.cupk.module.role.entity.UserRole;
import com.cupk.module.role.mapper.SysRoleMapper;
import com.cupk.module.role.mapper.UserRoleMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final SysRoleMapper sysRoleMapper;

    @GetMapping("/users")
    public Result<List<User>> listUsers(@RequestParam(required = false) String role) {
        if (role != null && !role.isEmpty()) {
            SysRole sysRole = sysRoleMapper.selectOne(
                new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleName, role)
            );
            if (sysRole != null) {
                List<Integer> userIds = userRoleMapper.selectList(
                    new LambdaQueryWrapper<UserRole>().eq(UserRole::getRoleId, sysRole.getId())
                ).stream().map(UserRole::getUserId).collect(Collectors.toList());

                if (!userIds.isEmpty()) {
                    return Result.success(userMapper.selectBatchIds(userIds));
                }
            }
            return Result.success(List.of());
        }
        return Result.success(userMapper.selectList(null));
    }
}
