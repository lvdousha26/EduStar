package com.cupk.common.infrastructure;

import lombok.Getter;

@Getter
public enum UserStatus {

    ACTIVE(0),
    FORBIDDEN(1);


    private final int code;

    UserStatus(int code) {
        this.code = code;
    }
}
