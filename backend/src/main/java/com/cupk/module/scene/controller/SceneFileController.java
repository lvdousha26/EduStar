package com.cupk.module.scene.controller;

import com.cupk.common.infrastructure.Result;
import com.cupk.module.scene.entity.SceneFile;
import com.cupk.module.scene.service.SceneFileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 算法场景 JS 文件接口
 * <p>
 * 所有接口需要登录（学生或教师身份均可）。
 * GET /api/scenes —— 场景列表
 * GET /api/scenes/{id} —— 场景元信息
 * GET /api/scenes/{id}/content —— 场景 JS 源码（供前端动态 import）
 */
@Slf4j
@RestController
@RequestMapping("/api/scenes")
@RequiredArgsConstructor
public class SceneFileController {

    private final SceneFileService sceneFileService;

    /**
     * 获取所有可用场景列表。
     * 返回元信息（group, id, name, hint, input 等），不含 JS 源码。
     */
    @GetMapping
    public Result<List<SceneFile>> listScenes() {
        return Result.success(sceneFileService.listAll());
    }

    /**
     * 获取单个场景元信息。
     */
    @GetMapping("/{id}")
    public Result<SceneFile> getScene(@PathVariable Long id) {
        return Result.success(sceneFileService.getSceneById(id));
    }

    /**
     * 获取场景 JS 源码。
     * 返回 Content-Type: application/javascript，前端可动态 import。
     */
    @GetMapping(value = "/{id}/content", produces = "application/javascript;charset=UTF-8")
    public String getSceneContent(@PathVariable Long id) {
        return sceneFileService.getContent(id);
    }

    /**
     * 手动触发同步 scenes 目录（管理端预留）。
     */
    @PostMapping("/_sync")
    public Result<String> syncScenes() {
        int added = sceneFileService.syncFromDirectory();
        return Result.success("同步完成，新增 " + added + " 个场景文件");
    }
}
