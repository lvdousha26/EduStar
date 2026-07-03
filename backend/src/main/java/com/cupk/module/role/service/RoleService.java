package com.cupk.module.role.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.common.exception.DatabaseException;
import com.cupk.module.role.entity.SysRole;
import com.cupk.module.role.entity.UserRole;
import com.cupk.module.role.mapper.SysRoleMapper;
import com.cupk.module.role.mapper.UserRoleMapper;
import org.springframework.stereotype.Service;

@Service
public class RoleService {

    public static final int ROLE_ADMIN_ID = 1;
    public static final int ROLE_TEACHER_ID = 2;
    public static final int ROLE_STUDENT_ID = 3;

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_TEACHER = "TEACHER";
    public static final String ROLE_STUDENT = "STUDENT";

    private final SysRoleMapper sysRoleMapper;
    private final UserRoleMapper userRoleMapper;

    public RoleService(SysRoleMapper sysRoleMapper, UserRoleMapper userRoleMapper) {
        this.sysRoleMapper = sysRoleMapper;
        this.userRoleMapper = userRoleMapper;
    }

    public SysRole getRoleByUserId(Integer userId) {
        UserRole userRole = userRoleMapper.selectOne(
                new LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, userId));
        if (userRole == null) {
            return null;
        }
        return sysRoleMapper.selectById(userRole.getRoleId());
    }

    public SysRole getRoleById(Integer roleId) {
        return sysRoleMapper.selectById(roleId);
    }

    public void assignRole(Integer userId, Integer roleId) {
        UserRole userRole = new UserRole();
        userRole.setUserId(userId);
        userRole.setRoleId(roleId);
        int inserted = userRoleMapper.insert(userRole);
        if (inserted <= 0) {
            throw new DatabaseException("分配用户角色失败");
        }
    }

    public static String getRoleDisplayName(String roleCode) {
        return switch (roleCode) {
            case ROLE_ADMIN -> "管理员";
            case ROLE_TEACHER -> "教师";
            case ROLE_STUDENT -> "学生";
            default -> roleCode;
        };
    }

    public static boolean isStudent(String roleCode) {
        return ROLE_STUDENT.equals(roleCode);
    }

    public static boolean isAdminOrTeacher(String roleCode) {
        return ROLE_ADMIN.equals(roleCode) || ROLE_TEACHER.equals(roleCode);
    }
}
