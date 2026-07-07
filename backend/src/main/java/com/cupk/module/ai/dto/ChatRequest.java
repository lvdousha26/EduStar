package com.cupk.module.ai.dto;

import lombok.Data;

@Data
public class ChatRequest {
    private Integer sessionId;
    private String message;
}
