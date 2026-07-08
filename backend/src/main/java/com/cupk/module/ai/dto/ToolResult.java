package com.cupk.module.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ToolResult {
    private String toolName;
    private boolean success;
    private String type;
    private String message;
    private Object data;

    public static ToolResult success(String toolName, String type, String message, Object data) {
        return new ToolResult(toolName, true, type, message, data);
    }

    public static ToolResult success(String toolName, String type, String message) {
        return new ToolResult(toolName, true, type, message, null);
    }

    public static ToolResult error(String toolName, String message) {
        return new ToolResult(toolName, false, "error", message, null);
    }
}
