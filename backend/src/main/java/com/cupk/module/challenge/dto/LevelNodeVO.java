package com.cupk.module.challenge.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LevelNodeVO {
    private Integer levelId;
    private String levelName;
    private Integer sortOrder;
    /** 关卡状态: COMPLETED / UNLOCKED / LOCKED */
    private String status;
    /** 获得的星级（仅已完成时有值） */
    private Integer stars;
    /** 是否已通关 */
    private Boolean completed;
    /** 金币奖励 */
    private Integer coinReward;
    /** 总习题数 */
    private Integer totalQuestions;
}
