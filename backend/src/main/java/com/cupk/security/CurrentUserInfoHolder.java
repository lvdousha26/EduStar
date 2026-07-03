package com.cupk.security;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;

public class CurrentUserInfoHolder {
    private static final ThreadLocal<CurrentUserInfo> HOLDER = new ThreadLocal<>();

    public static void set(CurrentUserInfo currentUserInfo) {
        HOLDER.set(currentUserInfo);
    }

    public static CurrentUserInfo get() throws BusinessException {
        CurrentUserInfo currentUserInfo = HOLDER.get();
        if (currentUserInfo == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "用户未登录");
        }
        return currentUserInfo;
    }

    public static java.util.Optional<CurrentUserInfo> optional() {
        return java.util.Optional.ofNullable(HOLDER.get());
    }

    public static void clear() {
        HOLDER.remove();
    }
}
