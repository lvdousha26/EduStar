package com.cupk.common.validator;

import com.cupk.common.annotation.FieldMatch;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.BeanWrapperImpl;

import java.util.Objects;

public class FieldMatchValidator implements ConstraintValidator<FieldMatch, Object> {

    private String firstFieldName;
    private String secondFieldName;

    @Override
    public void initialize(FieldMatch constraintAnnotation) {
        this.firstFieldName = constraintAnnotation.first();
        this.secondFieldName = constraintAnnotation.second();
    }

    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        try {
            // 根据字面值获得第一个校验变量值
            Object firstObj = getFieldValue(value, firstFieldName);
            // 获得第二个
            Object secondObj = getFieldValue(value, secondFieldName);
            return Objects.equals(firstObj, secondObj);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 根据设置的字面量获得对应变量值
     * 可以使用反射，但性能开销大；此处使用Spring的BeanWrapper
     * @param object 字段所属Object
     * @param fieldName 字段名
     * @return 字段值
     */
    private Object getFieldValue(Object object, String fieldName) {
        BeanWrapper wrapper = new BeanWrapperImpl(object);
        return wrapper.getPropertyValue(fieldName);
    }
}