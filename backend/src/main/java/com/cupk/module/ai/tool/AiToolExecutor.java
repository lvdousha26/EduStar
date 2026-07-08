package com.cupk.module.ai.tool;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.module.ai.dto.ToolResult;
import com.cupk.module.announcement.service.AnnouncementService;
import com.cupk.module.banner.service.BannerService;
import com.cupk.module.classes.service.ClassService;
import com.cupk.module.course.service.CourseService;
import com.cupk.module.forum.service.ForumService;
import com.cupk.module.homework.service.HomeworkService;
import com.cupk.module.message.service.MessageService;
import com.cupk.module.oj.service.OjService;
import com.cupk.module.role.entity.SysRole;
import com.cupk.module.role.entity.UserRole;
import com.cupk.module.role.mapper.SysRoleMapper;
import com.cupk.module.role.mapper.UserRoleMapper;
import com.cupk.module.user.entity.User;
import com.cupk.module.user.mapper.UserMapper;
import com.cupk.module.usercenter.service.UserCenterService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AiToolExecutor {

    private final UserMapper userMapper;
    private final SysRoleMapper sysRoleMapper;
    private final UserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final CourseService courseService;
    private final ClassService classService;
    private final BannerService bannerService;
    private final AnnouncementService announcementService;
    private final HomeworkService homeworkService;
    private final OjService ojService;
    private final ForumService forumService;
    private final MessageService messageService;
    private final UserCenterService userCenterService;
    private final JdbcTemplate jdbcTemplate;

    public AiToolExecutor(UserMapper userMapper,
                          SysRoleMapper sysRoleMapper,
                          UserRoleMapper userRoleMapper,
                          PasswordEncoder passwordEncoder,
                          CourseService courseService,
                          ClassService classService,
                          BannerService bannerService,
                          AnnouncementService announcementService,
                          HomeworkService homeworkService,
                          OjService ojService,
                          ForumService forumService,
                          MessageService messageService,
                          UserCenterService userCenterService,
                          JdbcTemplate jdbcTemplate) {
        this.userMapper = userMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.userRoleMapper = userRoleMapper;
        this.passwordEncoder = passwordEncoder;
        this.courseService = courseService;
        this.classService = classService;
        this.bannerService = bannerService;
        this.announcementService = announcementService;
        this.homeworkService = homeworkService;
        this.ojService = ojService;
        this.forumService = forumService;
        this.messageService = messageService;
        this.userCenterService = userCenterService;
        this.jdbcTemplate = jdbcTemplate;
    }

    public ToolResult execute(String toolName, Map<String, Object> args,
                              Integer userId, String roleName) {
        // Admin tools only for TEACHER
        if (!"TEACHER".equals(roleName) && !"navigate".equals(toolName)
                && !"join_class".equals(toolName) && !"send_message".equals(toolName)
                && !"analyze_learning".equals(toolName)) {
            return ToolResult.error(toolName, "权限不足，仅教师可执行此操作");
        }

        return switch (toolName) {
            case "list_users" -> listUsers(args);
            case "create_user" -> createUser(args);
            case "delete_user" -> deleteUser(args);
            default -> ToolResult.error(toolName, "工具 " + toolName + " 尚未实现");
        };
    }

    // ==================== User Management ====================

    private ToolResult listUsers(Map<String, Object> args) {
        try {
            String role = (String) args.get("role");
            String keyword = (String) args.get("keyword");

            LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
            if (StringUtils.hasText(keyword)) {
                wrapper.and(w -> w.like(User::getUsername, keyword)
                        .or().like(User::getRealName, keyword));
            }
            wrapper.orderByDesc(User::getCreateTime);
            List<User> users = userMapper.selectList(wrapper);

            if (StringUtils.hasText(role)) {
                users = users.stream().filter(u -> {
                    List<UserRole> userRoles = userRoleMapper.selectList(
                            new LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, u.getId()));
                    List<Integer> roleIds = userRoles.stream().map(UserRole::getRoleId).toList();
                    List<SysRole> roles = sysRoleMapper.selectBatchIds(roleIds);
                    return roles.stream().anyMatch(r -> r.getRoleName().equalsIgnoreCase(role));
                }).collect(Collectors.toList());
            }

            List<Map<String, Object>> list = users.stream().limit(20).map(u -> {
                List<UserRole> userRoles = userRoleMapper.selectList(
                        new LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, u.getId()));
                List<Integer> roleIds = userRoles.stream().map(UserRole::getRoleId).toList();
                List<SysRole> roles = sysRoleMapper.selectBatchIds(roleIds);
                String roleNames = roles.stream().map(SysRole::getRoleName)
                        .collect(Collectors.joining(","));
                return Map.<String, Object>of(
                        "id", u.getId(),
                        "username", u.getUsername(),
                        "realName", u.getRealName() != null ? u.getRealName() : "",
                        "email", u.getEmail() != null ? u.getEmail() : "",
                        "role", roleNames,
                        "status", u.getStatus() != null ? u.getStatus() : 1,
                        "createdAt", u.getCreateTime() != null ? u.getCreateTime().toString() : ""
                );
            }).collect(Collectors.toList());

            return ToolResult.success("list_users", "list",
                    "共查询到 " + users.size() + " 个用户" + (users.size() > 20 ? "（仅显示前20条）" : ""),
                    list);
        } catch (Exception e) {
            log.error("list_users failed", e);
            return ToolResult.error("list_users", e.getMessage());
        }
    }

    private ToolResult createUser(Map<String, Object> args) {
        try {
            String username = (String) args.get("username");
            String password = (String) args.get("password");
            String realName = (String) args.get("realName");
            String email = (String) args.get("email");
            String roleCode = (String) args.get("roleCode");

            // Check username uniqueness
            Long exists = userMapper.selectCount(
                    new LambdaQueryWrapper<User>().eq(User::getUsername, username));
            if (exists > 0) {
                return ToolResult.error("create_user", "用户名 " + username + " 已存在");
            }

            User user = new User();
            user.setUsername(username);
            user.setPassword(passwordEncoder.encode(password));
            user.setRealName(realName);
            user.setEmail(email);
            user.setStatus(1);
            user.setCreateTime(LocalDateTime.now());
            user.setUpdateTime(LocalDateTime.now());
            userMapper.insert(user);

            // Assign role
            SysRole role = sysRoleMapper.selectOne(
                    new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleName, roleCode));
            if (role != null) {
                UserRole userRole = new UserRole();
                userRole.setUserId(user.getId());
                userRole.setRoleId(role.getId());
                userRoleMapper.insert(userRole);
            }

            Map<String, Object> data = Map.of(
                    "id", user.getId(),
                    "username", user.getUsername(),
                    "realName", user.getRealName(),
                    "role", roleCode
            );
            return ToolResult.success("create_user", "create",
                    "用户 " + username + "（" + realName + "）创建成功", data);
        } catch (Exception e) {
            log.error("create_user failed", e);
            return ToolResult.error("create_user", e.getMessage());
        }
    }

    private ToolResult deleteUser(Map<String, Object> args) {
        try {
            Integer targetUserId = (Integer) args.get("userId");
            if (targetUserId == null) {
                return ToolResult.error("delete_user", "请指定要删除的用户ID");
            }

            User user = userMapper.selectById(targetUserId);
            if (user == null) {
                return ToolResult.error("delete_user", "用户ID=" + targetUserId + " 不存在");
            }

            // Remove role assignments
            userRoleMapper.delete(new LambdaQueryWrapper<UserRole>()
                    .eq(UserRole::getUserId, targetUserId));

            userMapper.deleteById(targetUserId);

            Map<String, Object> data = Map.of("id", targetUserId);
            return ToolResult.success("delete_user", "delete",
                    "用户 " + user.getUsername() + " 已删除", data);
        } catch (Exception e) {
            log.error("delete_user failed", e);
            return ToolResult.error("delete_user", e.getMessage());
        }
    }
}
