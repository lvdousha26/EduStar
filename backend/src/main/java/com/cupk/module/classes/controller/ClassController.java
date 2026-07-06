package com.cupk.module.classes.controller;

import com.cupk.common.infrastructure.Result;
import com.cupk.module.classes.dto.ClassVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

/**
 * 班级管理接口（stub）
 * <p>
 * 班级模块尚未完整实现，当前返回空列表供前端正常对接。
 * 班级模块开发完成后，替换此 Controller 即可，无需修改前端代码。
 *
 * @author edu-star
 * @since 1.0
 */
@RestController
@RequestMapping("/api/admin")
public class ClassController {

    /**
     * 查询所有班级（stub：当前返回空列表）
     */
    @GetMapping("/classes")
    public Result<List<ClassVO>> listClasses() {
        return Result.success(Collections.emptyList());
    }
}
