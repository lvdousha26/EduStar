package com.cupk.module.challenge.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class QuestionVO {
    private Integer id;
    private String questionType;
    private String stem;
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;
    private String explanation;
    private Integer sortOrder;
    /** 前端提交答案后服务端返回是否正确 */
    private Boolean correct;
    /** 反馈消息 */
    private String feedback;
}
