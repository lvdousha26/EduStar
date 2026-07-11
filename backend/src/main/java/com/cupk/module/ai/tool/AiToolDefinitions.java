package com.cupk.module.ai.tool;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AiToolDefinitions {

    private AiToolDefinitions() {}

    // ==================== Navigation ====================

    public static final String NAVIGATE = """
            {
              "type": "function",
              "function": {
                "name": "navigate",
                "description": "跳转到学生端页面。当学生要求打开、前往、跳转某个页面时调用。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "path": {
                      "type": "string",
                      "enum": [
                        "/student/home","/student/courses","/student/challenges",
                        "/student/oj","/student/lab","/student/homeworks",
                        "/student/forum","/student/messages","/student/notices",
                        "/student/profile","/student/heatmap","/student/orders","/student/grades"
                      ]
                    }
                  },
                  "required": ["path"]
                }
              }
            }""";

    // ==================== User Management (admin) ====================

    public static final String LIST_USERS = """
            {
              "type": "function",
              "function": {
                "name": "list_users",
                "description": "查询用户列表。可选按角色筛选或关键词搜索。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "role": {
                      "type": "string",
                      "description": "角色筛选：TEACHER 或 STUDENT，不填则查询全部"
                    },
                    "keyword": {
                      "type": "string",
                      "description": "按用户名或真实姓名模糊搜索"
                    }
                  },
                  "required": []
                }
              }
            }""";

    public static final String CREATE_USER = """
            {
              "type": "function",
              "function": {
                "name": "create_user",
                "description": "创建新用户。需要提供用户名、密码、姓名、邮箱和角色。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "username": {"type": "string", "description": "登录用户名"},
                    "password": {"type": "string", "description": "登录密码"},
                    "realName": {"type": "string", "description": "真实姓名"},
                    "email": {"type": "string", "description": "电子邮箱"},
                    "roleCode": {"type": "string", "description": "角色：STUDENT 或 TEACHER", "enum": ["STUDENT", "TEACHER"]}
                  },
                  "required": ["username", "password", "realName", "email", "roleCode"]
                }
              }
            }""";

    public static final String DELETE_USER = """
            {
              "type": "function",
              "function": {
                "name": "delete_user",
                "description": "删除指定用户。请谨慎操作，删除后不可恢复。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "userId": {"type": "integer", "description": "要删除的用户ID"}
                  },
                  "required": ["userId"]
                }
              }
            }""";

    // ==================== Course Management (admin) ====================

    public static final String LIST_COURSES = """
            {
              "type": "function",
              "function": {
                "name": "list_courses",
                "description": "查询课程列表，可选按名称或状态筛选。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "keyword": {"type": "string", "description": "按课程名称模糊搜索"},
                    "status": {"type": "integer", "description": "状态筛选：1=已上架，0=已下架"}
                  },
                  "required": []
                }
              }
            }""";

    public static final String CREATE_COURSE = """
            {
              "type": "function",
              "function": {
                "name": "create_course",
                "description": "创建新课程。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "name": {"type": "string", "description": "课程名称"},
                    "description": {"type": "string", "description": "课程简介"},
                    "credits": {"type": "integer", "description": "学分，默认0"},
                    "hours": {"type": "integer", "description": "学时，默认0"}
                  },
                  "required": ["name"]
                }
              }
            }""";

    public static final String UPDATE_COURSE = """
            {
              "type": "function",
              "function": {
                "name": "update_course",
                "description": "编辑已有课程的信息。只需提供要修改的字段。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "courseId": {"type": "integer", "description": "课程ID"},
                    "name": {"type": "string", "description": "新的课程名称"},
                    "description": {"type": "string", "description": "新的课程简介"},
                    "credits": {"type": "integer", "description": "学分"},
                    "hours": {"type": "integer", "description": "学时"}
                  },
                  "required": ["courseId"]
                }
              }
            }""";

    public static final String DELETE_COURSE = """
            {
              "type": "function",
              "function": {
                "name": "delete_course",
                "description": "删除指定课程。请谨慎操作。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "courseId": {"type": "integer", "description": "要删除的课程ID"}
                  },
                  "required": ["courseId"]
                }
              }
            }""";

    public static final String TOGGLE_COURSE = """
            {
              "type": "function",
              "function": {
                "name": "toggle_course",
                "description": "上架或下架课程（切换课程状态）。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "courseId": {"type": "integer", "description": "课程ID"}
                  },
                  "required": ["courseId"]
                }
              }
            }""";

    // ==================== Class Management (admin) ====================

    public static final String LIST_CLASSES = """
            {
              "type": "function",
              "function": {
                "name": "list_classes",
                "description": "查询所有班级列表，包含班级人数和课程信息。",
                "parameters": {
                  "type": "object",
                  "properties": {},
                  "required": []
                }
              }
            }""";

    public static final String CREATE_CLASS = """
            {
              "type": "function",
              "function": {
                "name": "create_class",
                "description": "创建新班级。需要指定所属课程和班级名称。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "courseId": {"type": "integer", "description": "所属课程ID"},
                    "className": {"type": "string", "description": "班级名称，如'计科2101班'"}
                  },
                  "required": ["courseId", "className"]
                }
              }
            }""";

    public static final String DELETE_CLASS = """
            {
              "type": "function",
              "function": {
                "name": "delete_class",
                "description": "删除指定班级。该班级下的所有学生关联也将被移除。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "classId": {"type": "integer", "description": "要删除的班级ID"}
                  },
                  "required": ["classId"]
                }
              }
            }""";

    public static final String ADD_STUDENT_TO_CLASS = """
            {
              "type": "function",
              "function": {
                "name": "add_student_to_class",
                "description": "将学生添加到指定班级。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "classId": {"type": "integer", "description": "班级ID"},
                    "userId": {"type": "integer", "description": "学生用户ID"}
                  },
                  "required": ["classId", "userId"]
                }
              }
            }""";

    public static final String REMOVE_STUDENT_FROM_CLASS = """
            {
              "type": "function",
              "function": {
                "name": "remove_student_from_class",
                "description": "将学生从指定班级移除。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "classId": {"type": "integer", "description": "班级ID"},
                    "userId": {"type": "integer", "description": "学生用户ID"}
                  },
                  "required": ["classId", "userId"]
                }
              }
            }""";

    // ==================== Banner Management (admin) ====================

    public static final String LIST_BANNERS = """
            {
              "type": "function",
              "function": {
                "name": "list_banners",
                "description": "查询所有Banner列表。",
                "parameters": {
                  "type": "object",
                  "properties": {},
                  "required": []
                }
              }
            }""";

    public static final String CREATE_BANNER = """
            {
              "type": "function",
              "function": {
                "name": "create_banner",
                "description": "创建新Banner。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "title": {"type": "string", "description": "Banner标题"},
                    "subtitle": {"type": "string", "description": "副标题"},
                    "imageUrl": {"type": "string", "description": "图片URL"},
                    "buttonText": {"type": "string", "description": "按钮文字"},
                    "buttonLink": {"type": "string", "description": "按钮跳转链接"},
                    "bgColor": {"type": "string", "description": "背景颜色，如#FF5733"}
                  },
                  "required": ["title", "imageUrl"]
                }
              }
            }""";

    public static final String UPDATE_BANNER = """
            {
              "type": "function",
              "function": {
                "name": "update_banner",
                "description": "编辑已有Banner的信息。只需提供要修改的字段。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "bannerId": {"type": "integer", "description": "Banner ID"},
                    "title": {"type": "string", "description": "新标题"},
                    "subtitle": {"type": "string", "description": "新副标题"},
                    "imageUrl": {"type": "string", "description": "新图片URL"},
                    "buttonText": {"type": "string", "description": "新按钮文字"},
                    "buttonLink": {"type": "string", "description": "新按钮链接"},
                    "bgColor": {"type": "string", "description": "新背景颜色"}
                  },
                  "required": ["bannerId"]
                }
              }
            }""";

    public static final String DELETE_BANNER = """
            {
              "type": "function",
              "function": {
                "name": "delete_banner",
                "description": "删除指定Banner。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "bannerId": {"type": "integer", "description": "要删除的Banner ID"}
                  },
                  "required": ["bannerId"]
                }
              }
            }""";

    public static final String TOGGLE_BANNER = """
            {
              "type": "function",
              "function": {
                "name": "toggle_banner",
                "description": "启用或禁用指定Banner。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "bannerId": {"type": "integer", "description": "Banner ID"}
                  },
                  "required": ["bannerId"]
                }
              }
            }""";

    // ==================== Announcement Management (admin) ====================

    public static final String LIST_ANNOUNCEMENTS = """
            {
              "type": "function",
              "function": {
                "name": "list_announcements",
                "description": "查询公告列表。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "keyword": {"type": "string", "description": "按标题模糊搜索"}
                  },
                  "required": []
                }
              }
            }""";

    public static final String CREATE_ANNOUNCEMENT = """
            {
              "type": "function",
              "function": {
                "name": "create_announcement",
                "description": "创建新公告。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "title": {"type": "string", "description": "公告标题"},
                    "content": {"type": "string", "description": "公告内容"},
                    "scope": {"type": "string", "description": "可见范围：ALL=全校，CLASS=指定班级"}
                  },
                  "required": ["title", "content"]
                }
              }
            }""";

    public static final String DELETE_ANNOUNCEMENT = """
            {
              "type": "function",
              "function": {
                "name": "delete_announcement",
                "description": "删除指定公告。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "announcementId": {"type": "integer", "description": "公告ID"}
                  },
                  "required": ["announcementId"]
                }
              }
            }""";

    public static final String TOGGLE_ANNOUNCEMENT_PUBLISH = """
            {
              "type": "function",
              "function": {
                "name": "toggle_announcement_publish",
                "description": "发布或下架指定公告。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "announcementId": {"type": "integer", "description": "公告ID"},
                    "status": {"type": "integer", "description": "1=发布，0=下架"}
                  },
                  "required": ["announcementId", "status"]
                }
              }
            }""";

    // ==================== Homework Management (admin) ====================

    public static final String LIST_HOMEWORKS = """
            {
              "type": "function",
              "function": {
                "name": "list_homeworks",
                "description": "查询当前教师创建的作业列表。",
                "parameters": {
                  "type": "object",
                  "properties": {},
                  "required": []
                }
              }
            }""";

    public static final String CREATE_HOMEWORK = """
            {
              "type": "function",
              "function": {
                "name": "create_homework",
                "description": "创建新作业。需要指定班级和截止时间。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "title": {"type": "string", "description": "作业标题"},
                    "content": {"type": "string", "description": "作业内容/要求"},
                    "classId": {"type": "integer", "description": "目标班级ID"},
                    "deadline": {"type": "string", "description": "截止时间，格式：YYYY-MM-DD HH:mm"}
                  },
                  "required": ["title", "content", "classId"]
                }
              }
            }""";

    public static final String DELETE_HOMEWORK = """
            {
              "type": "function",
              "function": {
                "name": "delete_homework",
                "description": "删除指定作业。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "homeworkId": {"type": "integer", "description": "作业ID"}
                  },
                  "required": ["homeworkId"]
                }
              }
            }""";

    // ==================== OJ Problem Management (admin) ====================

    public static final String LIST_OJ_PROBLEMS = """
            {
              "type": "function",
              "function": {
                "name": "list_oj_problems",
                "description": "查询OJ编程题目列表。",
                "parameters": {
                  "type": "object",
                  "properties": {},
                  "required": []
                }
              }
            }""";

    public static final String CREATE_OJ_PROBLEM = """
            {
              "type": "function",
              "function": {
                "name": "create_oj_problem",
                "description": "创建新的OJ编程题目。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "title": {"type": "string", "description": "题目标题"},
                    "description": {"type": "string", "description": "题目描述"},
                    "difficulty": {"type": "string", "description": "难度：easy/medium/hard"},
                    "inputDescription": {"type": "string", "description": "输入说明"},
                    "outputDescription": {"type": "string", "description": "输出说明"},
                    "timeLimitMs": {"type": "integer", "description": "时间限制（毫秒）"},
                    "memoryLimitKb": {"type": "integer", "description": "内存限制（KB）"}
                  },
                  "required": ["title", "description", "difficulty"]
                }
              }
            }""";

    public static final String DELETE_OJ_PROBLEM = """
            {
              "type": "function",
              "function": {
                "name": "delete_oj_problem",
                "description": "删除指定OJ题目。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "problemId": {"type": "integer", "description": "题目ID"}
                  },
                  "required": ["problemId"]
                }
              }
            }""";

    // ==================== Forum Management (admin) ====================

    public static final String LIST_FORUM_POSTS = """
            {
              "type": "function",
              "function": {
                "name": "list_forum_posts",
                "description": "查询论坛帖子列表。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "keyword": {"type": "string", "description": "按标题模糊搜索"}
                  },
                  "required": []
                }
              }
            }""";

    public static final String DELETE_FORUM_POST = """
            {
              "type": "function",
              "function": {
                "name": "delete_forum_post",
                "description": "删除指定论坛帖子。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "postId": {"type": "integer", "description": "帖子ID"}
                  },
                  "required": ["postId"]
                }
              }
            }""";

    public static final String TOGGLE_FORUM_PIN = """
            {
              "type": "function",
              "function": {
                "name": "toggle_forum_pin",
                "description": "置顶或取消置顶指定帖子。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "postId": {"type": "integer", "description": "帖子ID"}
                  },
                  "required": ["postId"]
                }
              }
            }""";

    // ==================== Student Tools ====================

    public static final String JOIN_CLASS = """
            {
              "type": "function",
              "function": {
                "name": "join_class",
                "description": "使用邀请码加入班级。当学生提供邀请码并要求加入班级时调用。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "inviteCode": {"type": "string", "description": "6位班级邀请码"}
                  },
                  "required": ["inviteCode"]
                }
              }
            }""";

    public static final String SEND_MESSAGE = """
            {
              "type": "function",
              "function": {
                "name": "send_message",
                "description": "发送私信给其他用户。当学生要求给某人发消息时调用。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "receiverId": {"type": "integer", "description": "接收者用户ID"},
                    "content": {"type": "string", "description": "消息内容"}
                  },
                  "required": ["receiverId", "content"]
                }
              }
            }""";

    public static final String ANALYZE_LEARNING = """
            {
              "type": "function",
              "function": {
                "name": "analyze_learning",
                "description": "分析学生的学习数据，包括学习时长、闯关进度、作业完成情况等，并提供个性化的学习建议。",
                "parameters": {
                  "type": "object",
                  "properties": {},
                  "required": []
                }
              }
            }""";

    // ==================== Registry ====================

    private static final Map<String, String> REGISTRY = new HashMap<>();

    static {
        REGISTRY.put("navigate", NAVIGATE);
        REGISTRY.put("list_users", LIST_USERS);
        REGISTRY.put("create_user", CREATE_USER);
        REGISTRY.put("delete_user", DELETE_USER);
        REGISTRY.put("list_courses", LIST_COURSES);
        REGISTRY.put("create_course", CREATE_COURSE);
        REGISTRY.put("update_course", UPDATE_COURSE);
        REGISTRY.put("delete_course", DELETE_COURSE);
        REGISTRY.put("toggle_course", TOGGLE_COURSE);
        REGISTRY.put("list_classes", LIST_CLASSES);
        REGISTRY.put("create_class", CREATE_CLASS);
        REGISTRY.put("delete_class", DELETE_CLASS);
        REGISTRY.put("add_student_to_class", ADD_STUDENT_TO_CLASS);
        REGISTRY.put("remove_student_from_class", REMOVE_STUDENT_FROM_CLASS);
        REGISTRY.put("list_banners", LIST_BANNERS);
        REGISTRY.put("create_banner", CREATE_BANNER);
        REGISTRY.put("update_banner", UPDATE_BANNER);
        REGISTRY.put("delete_banner", DELETE_BANNER);
        REGISTRY.put("toggle_banner", TOGGLE_BANNER);
        REGISTRY.put("list_announcements", LIST_ANNOUNCEMENTS);
        REGISTRY.put("create_announcement", CREATE_ANNOUNCEMENT);
        REGISTRY.put("delete_announcement", DELETE_ANNOUNCEMENT);
        REGISTRY.put("toggle_announcement_publish", TOGGLE_ANNOUNCEMENT_PUBLISH);
        REGISTRY.put("list_homeworks", LIST_HOMEWORKS);
        REGISTRY.put("create_homework", CREATE_HOMEWORK);
        REGISTRY.put("delete_homework", DELETE_HOMEWORK);
        REGISTRY.put("list_oj_problems", LIST_OJ_PROBLEMS);
        REGISTRY.put("create_oj_problem", CREATE_OJ_PROBLEM);
        REGISTRY.put("delete_oj_problem", DELETE_OJ_PROBLEM);
        REGISTRY.put("list_forum_posts", LIST_FORUM_POSTS);
        REGISTRY.put("delete_forum_post", DELETE_FORUM_POST);
        REGISTRY.put("toggle_forum_pin", TOGGLE_FORUM_PIN);
        REGISTRY.put("join_class", JOIN_CLASS);
        REGISTRY.put("send_message", SEND_MESSAGE);
        REGISTRY.put("analyze_learning", ANALYZE_LEARNING);
    }

    public static String getJson(String toolName) {
        return REGISTRY.get(toolName);
    }

    public static Map<String, String> getAll() {
        return new HashMap<>(REGISTRY);
    }

    // Tool name lists — populated as tools are added
    public static final List<String> STUDENT_TOOL_NAMES = new ArrayList<>(List.of(
            "navigate", "join_class", "send_message", "analyze_learning"));
    public static final List<String> ADMIN_TOOL_NAMES = new ArrayList<>(List.of(
            "navigate", "list_users", "create_user", "delete_user",
            "list_courses", "create_course", "update_course", "delete_course", "toggle_course",
            "list_classes", "create_class", "delete_class",
            "add_student_to_class", "remove_student_from_class",
            "list_banners", "create_banner", "update_banner", "delete_banner", "toggle_banner",
            "list_announcements", "create_announcement", "delete_announcement", "toggle_announcement_publish",
            "list_homeworks", "create_homework", "delete_homework",
            "list_oj_problems", "create_oj_problem", "delete_oj_problem",
            "list_forum_posts", "delete_forum_post", "toggle_forum_pin"));
}
