package com.cupk.module.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MenuInfoDTO {

    private String menuCode;
    private String menuName;
    private String path;
    private String icon;
    private int sort;
}
