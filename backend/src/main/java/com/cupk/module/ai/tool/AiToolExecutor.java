package com.cupk.module.ai.tool;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.module.ai.dto.ToolResult;
import com.cupk.module.announcement.dto.AnnouncementDTO;
import com.cupk.module.announcement.dto.AnnouncementQueryDTO;
import com.cupk.module.announcement.service.AnnouncementService;
import com.cupk.module.banner.entity.Banner;
import com.cupk.module.banner.service.BannerService;
import com.cupk.module.classes.entity.Class;
import com.cupk.module.classes.service.ClassService;
import com.cupk.module.course.entity.Course;
import com.cupk.module.course.service.CourseService;
import com.cupk.module.forum.dto.PostListQuery;
import com.cupk.module.forum.service.ForumService;
import com.cupk.module.homework.entity.Homework;
import com.cupk.module.homework.service.HomeworkService;
import com.cupk.module.oj.dto.ProblemCreateRequest;
import com.cupk.module.message.entity.PrivateMessage;
import com.cupk.module.message.mapper.PrivateMessageMapper;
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
import java.util.HashMap;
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
    private final PrivateMessageMapper privateMessageMapper;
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
                          PrivateMessageMapper privateMessageMapper,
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
        this.privateMessageMapper = privateMessageMapper;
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
            case "list_courses" -> listCourses(args);
            case "create_course" -> createCourse(args);
            case "update_course" -> updateCourse(args);
            case "delete_course" -> deleteCourse(args);
            case "toggle_course" -> toggleCourse(args);
            case "list_classes" -> listClasses(args);
            case "create_class" -> createClass(args);
            case "delete_class" -> deleteClass(args);
            case "add_student_to_class" -> addStudentToClass(args);
            case "remove_student_from_class" -> removeStudentFromClass(args);
            case "list_banners" -> listBanners(args);
            case "create_banner" -> createBanner(args);
            case "update_banner" -> updateBanner(args);
            case "delete_banner" -> deleteBanner(args);
            case "toggle_banner" -> toggleBanner(args);
            case "list_announcements" -> listAnnouncements(args);
            case "create_announcement" -> createAnnouncement(args);
            case "delete_announcement" -> deleteAnnouncement(args);
            case "toggle_announcement_publish" -> toggleAnnouncementPublish(args);
            case "list_homeworks" -> listHomeworks(userId);
            case "create_homework" -> createHomework(args, userId);
            case "delete_homework" -> deleteHomework(args);
            case "list_oj_problems" -> listOjProblems(args);
            case "create_oj_problem" -> createOjProblem(args, userId);
            case "delete_oj_problem" -> deleteOjProblem(args);
            case "list_forum_posts" -> listForumPosts(args);
            case "delete_forum_post" -> deleteForumPost(args);
            case "toggle_forum_pin" -> toggleForumPin(args);
            case "join_class" -> joinClass(args, userId);
            case "send_message" -> sendMessage(args, userId);
            case "analyze_learning" -> analyzeLearning(args, userId);
            case "navigate" -> navigate(args);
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

    // ==================== Course Management ====================

    private ToolResult listCourses(Map<String, Object> args) {
        try {
            String keyword = (String) args.get("keyword");
            String statusStr = args.get("status") != null ? args.get("status").toString() : null;

            List<Course> courses;
            if (StringUtils.hasText(keyword) || statusStr != null) {
                Integer status = statusStr != null ? Integer.valueOf(statusStr) : null;
                courses = courseService.findByCondition(
                        StringUtils.hasText(keyword) ? keyword : null, null, status);
            } else {
                courses = courseService.findAll();
            }

            List<Map<String, Object>> list = courses.stream().limit(20).map(c -> {
                String statusText = c.getStatus() != null && c.getStatus() == 1 ? "已上架" : "已下架";
                return Map.<String, Object>of(
                        "id", c.getId() != null ? c.getId() : 0,
                        "name", c.getName() != null ? c.getName() : "",
                        "description", c.getDescription() != null ? c.getDescription() : "",
                        "credits", c.getCredits() != null ? c.getCredits() : 0,
                        "hours", c.getHours() != null ? c.getHours() : 0,
                        "studentCount", c.getStudentCount() != null ? c.getStudentCount() : 0,
                        "status", statusText,
                        "teacherName", c.getTeacherName() != null ? c.getTeacherName() : ""
                );
            }).collect(Collectors.toList());

            return ToolResult.success("list_courses", "list",
                    "共查询到 " + courses.size() + " 门课程" + (courses.size() > 20 ? "（仅显示前20条）" : ""),
                    list);
        } catch (Exception e) {
            log.error("list_courses failed", e);
            return ToolResult.error("list_courses", e.getMessage());
        }
    }

    private ToolResult createCourse(Map<String, Object> args) {
        try {
            Course course = new Course();
            course.setName((String) args.get("name"));
            course.setDescription((String) args.get("description"));
            if (args.get("credits") != null) course.setCredits((Integer) args.get("credits"));
            if (args.get("hours") != null) course.setHours((Integer) args.get("hours"));

            Course created = courseService.create(course);
            Map<String, Object> data = Map.of(
                    "id", created.getId(), "name", created.getName());
            return ToolResult.success("create_course", "create",
                    "课程 " + created.getName() + " 创建成功", data);
        } catch (Exception e) {
            log.error("create_course failed", e);
            return ToolResult.error("create_course", e.getMessage());
        }
    }

    private ToolResult updateCourse(Map<String, Object> args) {
        try {
            Integer courseId = (Integer) args.get("courseId");
            Course existing = courseService.findById(courseId);
            if (args.containsKey("name")) existing.setName((String) args.get("name"));
            if (args.containsKey("description")) existing.setDescription((String) args.get("description"));
            if (args.containsKey("credits")) existing.setCredits((Integer) args.get("credits"));
            if (args.containsKey("hours")) existing.setHours((Integer) args.get("hours"));

            Course updated = courseService.update(courseId, existing);
            return ToolResult.success("update_course", "update",
                    "课程 " + updated.getName() + " 信息已更新", Map.of("id", courseId));
        } catch (Exception e) {
            log.error("update_course failed", e);
            return ToolResult.error("update_course", e.getMessage());
        }
    }

    private ToolResult deleteCourse(Map<String, Object> args) {
        try {
            Integer courseId = (Integer) args.get("courseId");
            Course course = courseService.findById(courseId);
            courseService.delete(courseId);
            return ToolResult.success("delete_course", "delete",
                    "课程 " + course.getName() + " 已删除", Map.of("id", courseId));
        } catch (Exception e) {
            log.error("delete_course failed", e);
            return ToolResult.error("delete_course", e.getMessage());
        }
    }

    private ToolResult toggleCourse(Map<String, Object> args) {
        try {
            Integer courseId = (Integer) args.get("courseId");
            Course course = courseService.findById(courseId);
            Course updated = courseService.toggleStatus(courseId);
            String newStatus = updated.getStatus() == 1 ? "已上架" : "已下架";
            return ToolResult.success("toggle_course", "toggle",
                    "课程 " + updated.getName() + " 已" + newStatus, Map.of("id", courseId, "status", newStatus));
        } catch (Exception e) {
            log.error("toggle_course failed", e);
            return ToolResult.error("toggle_course", e.getMessage());
        }
    }

    // ==================== Class Management ====================

    private ToolResult listClasses(Map<String, Object> args) {
        try {
            List<Class> classes = classService.listAll();
            List<Map<String, Object>> list = classes.stream().limit(20).map(c ->
                    Map.<String, Object>of(
                            "id", c.getId() != null ? c.getId() : 0,
                            "className", c.getClassName() != null ? c.getClassName() : "",
                            "courseName", c.getCourseName() != null ? c.getCourseName() : "",
                            "teacherName", c.getTeacherName() != null ? c.getTeacherName() : "",
                            "studentCount", c.getStudentCount() != null ? c.getStudentCount() : 0,
                            "inviteCode", c.getInviteCode() != null ? c.getInviteCode() : ""
                    )
            ).collect(Collectors.toList());

            return ToolResult.success("list_classes", "list",
                    "共查询到 " + classes.size() + " 个班级", list);
        } catch (Exception e) {
            log.error("list_classes failed", e);
            return ToolResult.error("list_classes", e.getMessage());
        }
    }

    private ToolResult createClass(Map<String, Object> args) {
        try {
            Integer courseId = (Integer) args.get("courseId");
            String className = (String) args.get("className");

            Class c = new Class();
            c.setCourseId(courseId);
            c.setClassName(className);

            Class created = classService.create(c);
            Map<String, Object> data = Map.of(
                    "id", created.getId(),
                    "className", created.getClassName(),
                    "inviteCode", created.getInviteCode()
            );
            return ToolResult.success("create_class", "create",
                    "班级 " + created.getClassName() + " 创建成功，邀请码：" + created.getInviteCode(), data);
        } catch (Exception e) {
            log.error("create_class failed", e);
            return ToolResult.error("create_class", e.getMessage());
        }
    }

    private ToolResult deleteClass(Map<String, Object> args) {
        try {
            Integer classId = (Integer) args.get("classId");
            Class c = classService.detail(classId);
            classService.delete(classId);
            return ToolResult.success("delete_class", "delete",
                    "班级 " + c.getClassName() + " 已删除", Map.of("id", classId));
        } catch (Exception e) {
            log.error("delete_class failed", e);
            return ToolResult.error("delete_class", e.getMessage());
        }
    }

    private ToolResult addStudentToClass(Map<String, Object> args) {
        try {
            Integer classId = (Integer) args.get("classId");
            Integer studentId = (Integer) args.get("userId");

            Class c = classService.detail(classId);
            classService.addStudent(classId, studentId);

            return ToolResult.success("add_student_to_class", "create",
                    "已将学生(ID=" + studentId + ") 添加到班级 " + c.getClassName(), Map.of("classId", classId, "userId", studentId));
        } catch (Exception e) {
            log.error("add_student_to_class failed", e);
            return ToolResult.error("add_student_to_class", e.getMessage());
        }
    }

    private ToolResult removeStudentFromClass(Map<String, Object> args) {
        try {
            Integer classId = (Integer) args.get("classId");
            Integer studentId = (Integer) args.get("userId");

            Class c = classService.detail(classId);
            classService.removeStudent(classId, studentId);

            return ToolResult.success("remove_student_from_class", "delete",
                    "已将学生(ID=" + studentId + ") 从班级 " + c.getClassName() + " 移除",
                    Map.of("classId", classId, "userId", studentId));
        } catch (Exception e) {
            log.error("remove_student_from_class failed", e);
            return ToolResult.error("remove_student_from_class", e.getMessage());
        }
    }

    // ==================== Banner Management ====================

    private ToolResult listBanners(Map<String, Object> args) {
        try {
            List<Banner> banners = bannerService.findAll();
            List<Map<String, Object>> list = banners.stream().map(b ->
                    Map.<String, Object>of(
                            "id", b.getId() != null ? b.getId() : 0,
                            "title", b.getTitle() != null ? b.getTitle() : "",
                            "subtitle", b.getSubtitle() != null ? b.getSubtitle() : "",
                            "isActive", b.getIsActive() != null ? b.getIsActive() : false,
                            "sortOrder", b.getSortOrder() != null ? b.getSortOrder() : 0,
                            "buttonText", b.getButtonText() != null ? b.getButtonText() : ""
                    )
            ).collect(Collectors.toList());

            return ToolResult.success("list_banners", "list",
                    "共查询到 " + banners.size() + " 个Banner", list);
        } catch (Exception e) {
            log.error("list_banners failed", e);
            return ToolResult.error("list_banners", e.getMessage());
        }
    }

    private ToolResult createBanner(Map<String, Object> args) {
        try {
            Banner banner = new Banner();
            banner.setTitle((String) args.get("title"));
            banner.setImageUrl((String) args.get("imageUrl"));
            if (args.get("subtitle") != null) banner.setSubtitle((String) args.get("subtitle"));
            if (args.get("buttonText") != null) banner.setButtonText((String) args.get("buttonText"));
            if (args.get("buttonLink") != null) banner.setButtonLink((String) args.get("buttonLink"));
            if (args.get("bgColor") != null) banner.setBgColor((String) args.get("bgColor"));

            Banner created = bannerService.create(banner);
            return ToolResult.success("create_banner", "create",
                    "Banner " + created.getTitle() + " 创建成功", Map.of("id", created.getId()));
        } catch (Exception e) {
            log.error("create_banner failed", e);
            return ToolResult.error("create_banner", e.getMessage());
        }
    }

    private ToolResult updateBanner(Map<String, Object> args) {
        try {
            Integer bannerId = (Integer) args.get("bannerId");
            Banner existing = bannerService.findById(bannerId);
            if (args.containsKey("title")) existing.setTitle((String) args.get("title"));
            if (args.containsKey("subtitle")) existing.setSubtitle((String) args.get("subtitle"));
            if (args.containsKey("imageUrl")) existing.setImageUrl((String) args.get("imageUrl"));
            if (args.containsKey("buttonText")) existing.setButtonText((String) args.get("buttonText"));
            if (args.containsKey("buttonLink")) existing.setButtonLink((String) args.get("buttonLink"));
            if (args.containsKey("bgColor")) existing.setBgColor((String) args.get("bgColor"));

            Banner updated = bannerService.update(bannerId, existing);
            return ToolResult.success("update_banner", "update",
                    "Banner " + updated.getTitle() + " 已更新", Map.of("id", bannerId));
        } catch (Exception e) {
            log.error("update_banner failed", e);
            return ToolResult.error("update_banner", e.getMessage());
        }
    }

    private ToolResult deleteBanner(Map<String, Object> args) {
        try {
            Integer bannerId = (Integer) args.get("bannerId");
            Banner banner = bannerService.findById(bannerId);
            bannerService.delete(bannerId);
            return ToolResult.success("delete_banner", "delete",
                    "Banner " + banner.getTitle() + " 已删除", Map.of("id", bannerId));
        } catch (Exception e) {
            log.error("delete_banner failed", e);
            return ToolResult.error("delete_banner", e.getMessage());
        }
    }

    private ToolResult toggleBanner(Map<String, Object> args) {
        try {
            Integer bannerId = (Integer) args.get("bannerId");
            Banner updated = bannerService.toggleStatus(bannerId);
            String statusText = Boolean.TRUE.equals(updated.getIsActive()) ? "已启用" : "已禁用";
            return ToolResult.success("toggle_banner", "toggle",
                    "Banner " + updated.getTitle() + " " + statusText,
                    Map.of("id", bannerId, "isActive", updated.getIsActive()));
        } catch (Exception e) {
            log.error("toggle_banner failed", e);
            return ToolResult.error("toggle_banner", e.getMessage());
        }
    }

    // ==================== Announcement Management ====================

    private ToolResult listAnnouncements(Map<String, Object> args) {
        try {
            var query = new AnnouncementQueryDTO();
            if (args.get("keyword") != null) query.setTitle((String) args.get("keyword"));
            query.setPageNo(1);
            query.setPageSize(20);
            var result = announcementService.pageForAdmin(query);
            List<Map<String, Object>> list = result.getRecords().stream().map(a ->
                    Map.<String, Object>of(
                            "id", a.getId() != null ? a.getId() : 0,
                            "title", a.getTitle() != null ? a.getTitle() : "",
                            "status", a.getStatus() != null ? a.getStatus() : 0,
                            "scope", a.getScope() != null ? a.getScope() : "ALL",
                            "createTime", a.getCreateTime() != null ? a.getCreateTime().toString() : ""
                    )
            ).collect(Collectors.toList());
            return ToolResult.success("list_announcements", "list",
                    "共查询到 " + result.getTotal() + " 条公告", list);
        } catch (Exception e) {
            log.error("list_announcements failed", e);
            return ToolResult.error("list_announcements", e.getMessage());
        }
    }

    private ToolResult createAnnouncement(Map<String, Object> args) {
        try {
            var dto = new AnnouncementDTO();
            dto.setTitle((String) args.get("title"));
            dto.setContent((String) args.get("content"));
            if (args.get("scope") != null) dto.setScope((String) args.get("scope"));
            dto.setStatus(1);

            var created = announcementService.create(dto);
            return ToolResult.success("create_announcement", "create",
                    "公告 " + created.getTitle() + " 已发布", Map.of("id", created.getId()));
        } catch (Exception e) {
            log.error("create_announcement failed", e);
            return ToolResult.error("create_announcement", e.getMessage());
        }
    }

    private ToolResult deleteAnnouncement(Map<String, Object> args) {
        try {
            Integer id = (Integer) args.get("announcementId");
            var announcement = announcementService.getById(id);
            announcementService.delete(id);
            return ToolResult.success("delete_announcement", "delete",
                    "公告 " + announcement.getTitle() + " 已删除", Map.of("id", id));
        } catch (Exception e) {
            log.error("delete_announcement failed", e);
            return ToolResult.error("delete_announcement", e.getMessage());
        }
    }

    private ToolResult toggleAnnouncementPublish(Map<String, Object> args) {
        try {
            Integer id = (Integer) args.get("announcementId");
            Integer status = (Integer) args.get("status");
            var updated = announcementService.togglePublish(id, status);
            String statusText = status == 1 ? "已发布" : "已下架";
            return ToolResult.success("toggle_announcement_publish", "toggle",
                    "公告 " + updated.getTitle() + " " + statusText, Map.of("id", id, "status", status));
        } catch (Exception e) {
            log.error("toggle_announcement_publish failed", e);
            return ToolResult.error("toggle_announcement_publish", e.getMessage());
        }
    }

    // ==================== Homework Management ====================

    private ToolResult listHomeworks(Integer userId) {
        try {
            List<Homework> homeworks = homeworkService.listByTeacher(userId);
            List<Map<String, Object>> list = homeworks.stream().map(h ->
                    Map.<String, Object>of(
                            "id", h.getId() != null ? h.getId() : 0,
                            "title", h.getTitle() != null ? h.getTitle() : "",
                            "classId", h.getClassId() != null ? h.getClassId() : 0,
                            "deadline", h.getDeadline() != null ? h.getDeadline().toString() : "",
                            "createdAt", h.getCreateTime() != null ? h.getCreateTime().toString() : ""
                    )
            ).collect(Collectors.toList());
            return ToolResult.success("list_homeworks", "list",
                    "共查询到 " + homeworks.size() + " 个作业", list);
        } catch (Exception e) {
            log.error("list_homeworks failed", e);
            return ToolResult.error("list_homeworks", e.getMessage());
        }
    }

    private ToolResult createHomework(Map<String, Object> args, Integer userId) {
        try {
            Homework hw = new Homework();
            hw.setTitle((String) args.get("title"));
            hw.setContent((String) args.get("content"));
            hw.setClassId((Integer) args.get("classId"));
            hw.setTeacherId(userId);
            if (args.get("deadline") != null) {
                hw.setDeadline(java.time.LocalDateTime.parse((String) args.get("deadline"),
                        java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
            }
            Homework created = homeworkService.create(hw);
            return ToolResult.success("create_homework", "create",
                    "作业 " + created.getTitle() + " 创建成功", Map.of("id", created.getId()));
        } catch (Exception e) {
            log.error("create_homework failed", e);
            return ToolResult.error("create_homework", e.getMessage());
        }
    }

    private ToolResult deleteHomework(Map<String, Object> args) {
        try {
            Integer id = (Integer) args.get("homeworkId");
            homeworkService.delete(id);
            return ToolResult.success("delete_homework", "delete",
                    "作业已删除", Map.of("id", id));
        } catch (Exception e) {
            log.error("delete_homework failed", e);
            return ToolResult.error("delete_homework", e.getMessage());
        }
    }

    // ==================== OJ Problem Management ====================

    private ToolResult listOjProblems(Map<String, Object> args) {
        try {
            var problems = ojService.listAll();
            List<Map<String, Object>> list = problems.stream().limit(20).map(p ->
                    Map.<String, Object>of(
                            "id", p.getId() != null ? p.getId() : 0,
                            "title", p.getTitle() != null ? p.getTitle() : "",
                            "difficulty", p.getDifficulty() != null ? p.getDifficulty() : "",
                            "isPublic", p.getIsPublic() != null ? p.getIsPublic() : 1
                    )
            ).collect(Collectors.toList());
            return ToolResult.success("list_oj_problems", "list",
                    "共查询到 " + problems.size() + " 个OJ题目", list);
        } catch (Exception e) {
            log.error("list_oj_problems failed", e);
            return ToolResult.error("list_oj_problems", e.getMessage());
        }
    }

    private ToolResult createOjProblem(Map<String, Object> args, Integer userId) {
        try {
            ProblemCreateRequest req = new ProblemCreateRequest();
            req.setTitle((String) args.get("title"));
            req.setDescription((String) args.get("description"));
            req.setDifficulty((String) args.get("difficulty"));
            if (args.get("inputDescription") != null) req.setInputDescription((String) args.get("inputDescription"));
            if (args.get("outputDescription") != null) req.setOutputDescription((String) args.get("outputDescription"));
            if (args.get("timeLimitMs") != null) req.setTimeLimitMs((Integer) args.get("timeLimitMs"));
            if (args.get("memoryLimitKb") != null) req.setMemoryLimitKb((Integer) args.get("memoryLimitKb"));
            req.setIsPublic(1);
            req.setJudgeMode("EXACT");

            var created = ojService.create(req, userId);
            return ToolResult.success("create_oj_problem", "create",
                    "OJ题目 " + created.getTitle() + " 创建成功", Map.of("id", created.getId()));
        } catch (Exception e) {
            log.error("create_oj_problem failed", e);
            return ToolResult.error("create_oj_problem", e.getMessage());
        }
    }

    private ToolResult deleteOjProblem(Map<String, Object> args) {
        try {
            Integer id = (Integer) args.get("problemId");
            ojService.delete(id);
            return ToolResult.success("delete_oj_problem", "delete",
                    "OJ题目已删除", Map.of("id", id));
        } catch (Exception e) {
            log.error("delete_oj_problem failed", e);
            return ToolResult.error("delete_oj_problem", e.getMessage());
        }
    }

    // ==================== Forum Management ====================

    private ToolResult listForumPosts(Map<String, Object> args) {
        try {
            var query = new PostListQuery();
            query.setPageNo(1);
            query.setPageSize(20);
            if (args.get("keyword") != null) query.setKeyword((String) args.get("keyword"));
            var result = forumService.getPostList(query);

            @SuppressWarnings("unchecked")
            List<Object> records = (List<Object>) result.get("records");
            long total = ((Number) result.get("total")).longValue();

            return ToolResult.success("list_forum_posts", "list",
                    "共查询到 " + total + " 个帖子", records != null ? records : List.of());
        } catch (Exception e) {
            log.error("list_forum_posts failed", e);
            return ToolResult.error("list_forum_posts", e.getMessage());
        }
    }

    private ToolResult deleteForumPost(Map<String, Object> args) {
        try {
            Object postIdObj = args.get("postId");
            if (postIdObj == null) {
                return ToolResult.error("delete_forum_post", "请指定要删除的帖子ID");
            }
            Long postId = ((Number) postIdObj).longValue();
            forumService.deletePost(postId);
            return ToolResult.success("delete_forum_post", "delete",
                    "帖子已删除", Map.of("id", postId));
        } catch (Exception e) {
            log.error("delete_forum_post failed", e);
            return ToolResult.error("delete_forum_post", e.getMessage());
        }
    }

    private ToolResult toggleForumPin(Map<String, Object> args) {
        try {
            Object postIdObj = args.get("postId");
            if (postIdObj == null) {
                return ToolResult.error("toggle_forum_pin", "请指定要操作的帖子ID");
            }
            Long postId = ((Number) postIdObj).longValue();
            var updated = forumService.togglePin(postId);
            String statusText = Boolean.TRUE.equals(updated.getIsPinned()) ? "已置顶" : "已取消置顶";
            return ToolResult.success("toggle_forum_pin", "toggle",
                    "帖子 " + updated.getTitle() + " " + statusText,
                    Map.of("id", postId, "isPinned", updated.getIsPinned()));
        } catch (Exception e) {
            log.error("toggle_forum_pin failed", e);
            return ToolResult.error("toggle_forum_pin", e.getMessage());
        }
    }

    // ==================== Student Tools ====================

    private ToolResult joinClass(Map<String, Object> args, Integer userId) {
        try {
            String inviteCode = (String) args.get("inviteCode");
            Class joined = classService.joinByInviteCode(userId, inviteCode);
            return ToolResult.success("join_class", "create",
                    "已成功加入班级 " + joined.getClassName() + "，授课教师：" + joined.getTeacherName(),
                    Map.of("classId", joined.getId(), "className", joined.getClassName()));
        } catch (Exception e) {
            log.error("join_class failed", e);
            return ToolResult.error("join_class", e.getMessage());
        }
    }

    private ToolResult sendMessage(Map<String, Object> args, Integer userId) {
        try {
            Integer receiverId = (Integer) args.get("receiverId");
            String content = (String) args.get("content");

            User receiver = userMapper.selectById(receiverId);
            if (receiver == null) {
                return ToolResult.error("send_message", "接收者用户不存在");
            }

            PrivateMessage msg = new PrivateMessage();
            msg.setSenderId(userId);
            msg.setReceiverId(receiverId);
            msg.setContent(content);
            msg.setIsRead(0);
            msg.setCreateTime(LocalDateTime.now());
            privateMessageMapper.insert(msg);

            return ToolResult.success("send_message", "create",
                    "已向 " + receiver.getRealName() + " 发送私信", Map.of("receiverId", receiverId));
        } catch (Exception e) {
            log.error("send_message failed", e);
            return ToolResult.error("send_message", e.getMessage());
        }
    }

    private ToolResult analyzeLearning(Map<String, Object> args, Integer userId) {
        try {
            Map<String, Object> data = new HashMap<>();

            // Learning stats
            Integer passedLevels = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM user_level_progress WHERE user_id = ? AND is_completed = 1",
                    Integer.class, userId);
            Integer completedHomeworks = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM homework_submission WHERE student_id = ?",
                    Integer.class, userId);
            Integer forumPosts = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM forum_post WHERE author_id = ? AND is_deleted = 0",
                    Integer.class, userId);
            Integer ojSubmissions = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM oj_submission WHERE student_id = ?",
                    Integer.class, userId);
            Integer aiMessages = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM ai_chat_message m JOIN ai_chat_session s ON m.session_id = s.id WHERE s.user_id = ? AND m.role = 'user'",
                    Integer.class, userId);

            data.put("passedLevels", passedLevels != null ? passedLevels : 0);
            data.put("completedHomeworks", completedHomeworks != null ? completedHomeworks : 0);
            data.put("forumPosts", forumPosts != null ? forumPosts : 0);
            data.put("ojSubmissions", ojSubmissions != null ? ojSubmissions : 0);
            data.put("aiConversations", aiMessages != null ? aiMessages : 0);

            // Recent 7-day activity from heatmap
            List<Map<String, Object>> recentActivity = jdbcTemplate.query(
                    "SELECT activity_date, SUM(daily_minutes) as minutes FROM (" +
                    " SELECT DATE(m.create_time) as activity_date, COUNT(*) * 15 as daily_minutes" +
                    " FROM ai_chat_message m JOIN ai_chat_session s ON m.session_id = s.id" +
                    " WHERE s.user_id = ? AND m.role = 'user' AND m.create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)" +
                    " GROUP BY DATE(m.create_time)" +
                    " UNION ALL" +
                    " SELECT DATE(completion_time), COUNT(*) * 30" +
                    " FROM user_level_progress WHERE user_id = ? AND is_completed = 1 AND completion_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)" +
                    " GROUP BY DATE(completion_time)" +
                    " UNION ALL" +
                    " SELECT DATE(submit_time), COUNT(*) * 20" +
                    " FROM oj_submission WHERE student_id = ? AND submit_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)" +
                    " GROUP BY DATE(submit_time)" +
                    " UNION ALL" +
                    " SELECT DATE(submit_time), COUNT(*) * 25" +
                    " FROM homework_submission WHERE student_id = ? AND submit_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)" +
                    " GROUP BY DATE(submit_time)" +
                    ") t GROUP BY activity_date ORDER BY activity_date",
                    new Object[]{userId, userId, userId, userId},
                    (rs, rowNum) -> Map.<String, Object>of(
                            "date", rs.getDate("activity_date").toString(),
                            "minutes", rs.getInt("minutes")
                    )
            );
            data.put("recentActivity", recentActivity);

            int totalMinutes = recentActivity.stream()
                    .mapToInt(m -> ((Number) m.get("minutes")).intValue()).sum();
            data.put("totalMinutes7Days", totalMinutes);
            data.put("avgMinutesPerDay", recentActivity.isEmpty() ? 0 : totalMinutes / recentActivity.size());

            return ToolResult.success("analyze_learning", "info",
                    "学习数据已生成。请AI根据这些数据给出分析和建议。", data);
        } catch (Exception e) {
            log.error("analyze_learning failed", e);
            return ToolResult.error("analyze_learning", e.getMessage());
        }
    }

    private ToolResult navigate(Map<String, Object> args) {
        String path = (String) args.get("path");
        if (path == null) {
            return ToolResult.error("navigate", "缺少 path 参数");
        }
        return ToolResult.success("navigate", "navigate", "跳转到 " + path,
                Map.of("path", path));
    }
}
