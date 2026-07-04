package com.cupk.module.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DataScopeDTO {

    private String scopeType;
    private String scopeName;
    private Integer classId;
}
