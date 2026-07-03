package com.cupk.testsupport;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.module.role.mapper.SysRoleMapper;
import com.cupk.module.role.mapper.UserRoleMapper;
import com.cupk.module.user.mapper.UserMapper;

/**
 * 测试库清理工具：按外键依赖顺序清空 user_role → user → sys_role。
 */
public final class DatabaseTestSupport {

    private DatabaseTestSupport() {
    }

    public static void cleanAll(UserRoleMapper userRoleMapper,
                                UserMapper userMapper,
                                SysRoleMapper sysRoleMapper) {
        userRoleMapper.delete(new LambdaQueryWrapper<>());
        userMapper.delete(new LambdaQueryWrapper<>());
        sysRoleMapper.delete(new LambdaQueryWrapper<>());
    }
}
