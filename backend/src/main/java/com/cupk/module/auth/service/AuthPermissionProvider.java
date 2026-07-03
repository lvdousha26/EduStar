package com.cupk.module.auth.service;

import com.cupk.module.auth.dto.DataScopeDTO;
import com.cupk.module.auth.dto.MenuInfoDTO;
import com.cupk.module.auth.dto.PermissionsResponse;
import com.cupk.module.auth.dto.RoleInfoDTO;
import com.cupk.module.role.service.RoleService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AuthPermissionProvider {

    public PermissionsResponse buildPermissions(Integer userId, String roleCode) {
        RoleInfoDTO role = new RoleInfoDTO(roleCode, RoleService.getRoleDisplayName(roleCode));
        return new PermissionsResponse(
                userId,
                List.of(role),
                menusFor(roleCode),
                buttonsFor(roleCode),
                dataScopeFor(roleCode)
        );
    }

    private List<MenuInfoDTO> menusFor(String roleCode) {
        return switch (roleCode) {
            case RoleService.ROLE_ADMIN -> List.of(
                    menu("dashboard", "可视化首页", "/admin/dashboard", "chart", 1),
                    menu("users", "用户管理", "/admin/users", "user", 2),
                    menu("classes", "班级管理", "/admin/classes", "team", 3),
                    menu("courses", "课程管理", "/admin/courses", "book", 4),
                    menu("orders", "订单管理", "/admin/orders", "shopping", 5),
                    menu("questions", "题库管理", "/admin/questions", "database", 6),
                    menu("homework", "作业管理", "/admin/homework", "edit", 7),
                    menu("forum", "论坛管理", "/admin/forum", "message", 8),
                    menu("banner", "Banner管理", "/admin/banner", "picture", 9),
                    menu("profile", "个人中心", "/admin/profile", "user-circle", 10)
            );
            case RoleService.ROLE_TEACHER -> List.of(
                    menu("dashboard", "可视化首页", "/admin/dashboard", "chart", 1),
                    menu("classes", "班级管理", "/admin/classes", "team", 2),
                    menu("courses", "课程管理", "/admin/courses", "book", 3),
                    menu("questions", "题库管理", "/admin/questions", "database", 4),
                    menu("homework", "作业管理", "/admin/homework", "edit", 5),
                    menu("forum", "论坛管理", "/admin/forum", "message", 6),
                    menu("profile", "个人中心", "/admin/profile", "user-circle", 7)
            );
            default -> List.of(
                    menu("home", "首页", "/student/home", "home", 1),
                    menu("courses", "课程中心", "/student/courses", "book", 2),
                    menu("challenge", "闯关学习", "/student/challenges", "game", 3),
                    menu("messages", "消息中心", "/student/messages", "message", 4),
                    menu("homework", "我的作业", "/student/homework", "edit", 5),
                    menu("grades", "我的成绩", "/student/grades", "trophy", 6),
                    menu("announcements", "校园公告", "/student/announcements", "bell", 7),
                    menu("forum", "学习论坛", "/student/forum", "comment", 8),
                    menu("heatmap", "学习热力图", "/student/heatmap", "fire", 9),
                    menu("orders", "我的订单", "/student/orders", "shopping", 10),
                    menu("profile", "个人中心", "/student/profile", "user", 11)
            );
        };
    }

    private List<String> buttonsFor(String roleCode) {
        return switch (roleCode) {
            case RoleService.ROLE_ADMIN -> List.of(
                    "user:manage", "class:manage", "course:manage", "order:manage",
                    "question:manage", "homework:manage", "forum:manage", "banner:manage"
            );
            case RoleService.ROLE_TEACHER -> List.of(
                    "class:manage", "course:manage", "question:manage", "homework:manage", "forum:manage"
            );
            default -> List.of(
                    "course:view", "challenge:play", "ai:chat", "forum:post", "message:send"
            );
        };
    }

    private DataScopeDTO dataScopeFor(String roleCode) {
        return switch (roleCode) {
            case RoleService.ROLE_ADMIN -> new DataScopeDTO("ALL", "全部数据", null);
            case RoleService.ROLE_TEACHER -> new DataScopeDTO("CLASS_SCOPE", "所管班级数据", null);
            default -> new DataScopeDTO("SELF", "本人数据", null);
        };
    }

    private MenuInfoDTO menu(String code, String name, String path, String icon, int sort) {
        return new MenuInfoDTO(code, name, path, icon, sort);
    }
}
