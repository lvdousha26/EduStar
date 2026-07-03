package com.cupk.common.annotation;

import com.cupk.common.validator.FieldMatchValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

/**
 * 校验两个字段是否相等
 * <p>
 * 用于检查密码确认逻辑
 * <p>
 * 作用在类上：@FieldMatch(first = "password", second = "confirmPassword", message = "两次密码输入不一致")
 */
//必须作用在类上，因为要比较两个字段
@Target({ElementType.TYPE})
//运行时检查
@Retention(RetentionPolicy.RUNTIME)
//设置校验器
@Constraint(validatedBy = FieldMatchValidator.class)
public @interface FieldMatch {
    //提醒信息
    String message() default "两次输入的值不匹配";
    //分组校验
    Class<?>[] groups() default {};
    //负载信息
    Class<? extends Payload>[] payload() default {};

    String first();  // 第一个字段名
    String second(); // 第二个字段名
}