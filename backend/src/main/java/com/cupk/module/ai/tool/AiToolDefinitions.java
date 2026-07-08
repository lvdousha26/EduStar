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

    // ==================== Student Tools ====================



    // ==================== Registry ====================

    private static final Map<String, String> REGISTRY = new HashMap<>();

    static {
        REGISTRY.put("navigate", NAVIGATE);
        REGISTRY.put("list_users", LIST_USERS);
        REGISTRY.put("create_user", CREATE_USER);
        REGISTRY.put("delete_user", DELETE_USER);
    }

    public static String getJson(String toolName) {
        return REGISTRY.get(toolName);
    }

    public static Map<String, String> getAll() {
        return new HashMap<>(REGISTRY);
    }

    // Tool name lists — populated as tools are added
    public static final List<String> STUDENT_TOOL_NAMES = new ArrayList<>(List.of("navigate"));
    public static final List<String> ADMIN_TOOL_NAMES = new ArrayList<>(List.of("navigate", "list_users", "create_user", "delete_user"));
}
