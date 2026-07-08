package com.cupk.module.ai.tool;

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



    // ==================== Student Tools ====================



    // ==================== Registry ====================

    private static final Map<String, String> REGISTRY = new HashMap<>();

    static {
        REGISTRY.put("navigate", NAVIGATE);
    }

    public static String getJson(String toolName) {
        return REGISTRY.get(toolName);
    }

    public static Map<String, String> getAll() {
        return new HashMap<>(REGISTRY);
    }

    // Tool name lists — populated as tools are added
    public static final List<String> STUDENT_TOOL_NAMES = List.of("navigate");
    public static final List<String> ADMIN_TOOL_NAMES = List.of("navigate");
}
