package com.cupk.module.oj.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class OjTestCase {
    private Integer id;
    private Integer problemId;
    private String inputData;
    private String expectedOutput;
    private Integer isSample;
    private Integer sortOrder;
    private LocalDateTime createTime;
}
