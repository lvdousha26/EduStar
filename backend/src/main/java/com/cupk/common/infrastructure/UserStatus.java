package com.cupk.common.infrastructure;

import lombok.Getter;

@Getter
public enum UserStatus {

    /** 禁用 */
    DISABLED(0, "禁用"),
    /** 启用 */
    ENABLED(1, "启用");

    private final int code;
    private final String label;

    UserStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public static String labelOf(Integer status) {
        if (status == null) {
            return null;
        }
        for (UserStatus value : values()) {
            if (value.code == status) {
                return value.label;
            }
        }
        return null;
    }
}
