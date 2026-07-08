package com.cupk.module.scene.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.module.scene.entity.SceneFile;
import com.cupk.module.scene.mapper.SceneFileMapper;
import com.cupk.module.scene.util.SceneMetaParser;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 场景 JS 文件服务
 */
@Slf4j
@Service
public class SceneFileService extends ServiceImpl<SceneFileMapper, SceneFile> {

    private final Path scenesDir;
    private final String publicBaseUrl;

    public SceneFileService(@Value("${file.upload-path:uploads}") String uploadPath,
                            @Value("${app.file.public-base-url:/uploads}") String publicBaseUrl) {
        Path uploadRoot = Paths.get(uploadPath).toAbsolutePath().normalize();
        this.scenesDir = uploadRoot.resolve("scenes");
        this.publicBaseUrl = publicBaseUrl;
    }

    /**
     * 应用启动后自动扫描 scenes 目录，将新文件同步到数据库。
     * 使用 ApplicationReadyEvent 确保数据库连接已就绪。
     */
    @EventListener(ApplicationReadyEvent.class)
    public void initSync() {
        try {
            int added = syncFromDirectory();
            log.info("场景文件自动同步完成，新增 {} 个", added);
        } catch (Exception e) {
            log.error("启动时同步场景文件失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 列出所有启用的场景文件。
     */
    public List<SceneFile> listAll() {
        LambdaQueryWrapper<SceneFile> wrapper = new LambdaQueryWrapper<SceneFile>()
                .eq(SceneFile::getDeleted, 0)
                .eq(SceneFile::getStatus, 1)
                .orderByAsc(SceneFile::getSceneGroup)
                .orderByAsc(SceneFile::getId);
        return list(wrapper);
    }

    /**
     * 根据 ID 获取场景文件元信息。
     */
    public SceneFile getSceneById(Long id) {
        SceneFile scene = getById(id);
        if (scene == null || Integer.valueOf(1).equals(scene.getDeleted())) {
            throw new BusinessException(ErrorCode.SCENE_NOT_FOUND);
        }
        return scene;
    }

    /**
     * 读取场景 JS 文件的原始内容。
     */
    public String getContent(Long id) {
        SceneFile scene = getSceneById(id);
        Path filePath = scenesDir.resolve(scene.getStoredName());
        if (!Files.exists(filePath)) {
            throw new BusinessException(ErrorCode.SCENE_NOT_FOUND, "场景 JS 文件不存在于磁盘");
        }
        try {
            return Files.readString(filePath);
        } catch (IOException e) {
            log.error("读取场景文件失败: {}", filePath, e);
            throw new BusinessException(ErrorCode.SERVER_INTERNAL_ERROR, "读取场景文件失败");
        }
    }

    /**
     * 扫描 scenes 目录，将 .scene.js 文件同步到数据库。
     * 以 stored_name 为唯一键，已存在则跳过，不存在则新增。
     *
     * @return 本次同步新增的文件数量
     */
    @Transactional
    public int syncFromDirectory() {
        if (!Files.exists(scenesDir)) {
            try {
                Files.createDirectories(scenesDir);
                log.info("场景目录已创建: {}", scenesDir);
            } catch (IOException e) {
                log.error("创建场景目录失败: {}", scenesDir, e);
                return 0;
            }
            return 0;
        }

        int added = 0;

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(scenesDir, "*.scene.js")) {
            for (Path filePath : stream) {
                try {
                    if (Files.isDirectory(filePath)) continue;

                    String fileName = filePath.getFileName().toString();
                    String storedName = fileName; // 手动放置的文件直接用原名作为 storedName

                    // 检查是否已存在
                    LambdaQueryWrapper<SceneFile> existCheck = new LambdaQueryWrapper<SceneFile>()
                            .eq(SceneFile::getStoredName, storedName)
                            .eq(SceneFile::getDeleted, 0);
                    if (count(existCheck) > 0) {
                        log.debug("场景文件已存在，跳过: {}", fileName);
                        continue;
                    }

                    long fileSize = Files.size(filePath);
                    String jsContent = Files.readString(filePath);

                    // 解析 meta
                    JsonNode meta = SceneMetaParser.parseMeta(jsContent);

                    SceneFile scene = new SceneFile();
                    scene.setFileName(fileName);
                    scene.setStoredName(storedName);
                    scene.setFileSize(fileSize);
                    scene.setFileUrl(buildUrl(storedName));
                    scene.setStatus(1);
                    scene.setDeleted(0);
                    scene.setCreateTime(LocalDateTime.now());
                    scene.setUpdateTime(LocalDateTime.now());

                    if (meta != null) {
                        scene.setSceneGroup(SceneMetaParser.extractGroup(meta));
                        scene.setSceneId(SceneMetaParser.extractSceneId(meta));
                        scene.setSceneName(SceneMetaParser.extractSceneName(meta));
                        scene.setHint(SceneMetaParser.extractHint(meta));
                        scene.setInputType(SceneMetaParser.extractInputType(meta));
                        scene.setInputConfig(SceneMetaParser.extractInputConfig(meta));
                        log.info("场景文件同步成功 [group={}, id={}, name={}]: {}",
                                scene.getSceneGroup(), scene.getSceneId(), scene.getSceneName(), fileName);
                    } else {
                        log.info("场景文件同步成功（无 meta）: {}", fileName);
                    }

                    save(scene);
                    added++;

                } catch (Exception e) {
                    log.warn("同步场景文件失败: {}", filePath.getFileName(), e);
                }
            }
        } catch (IOException e) {
            log.error("扫描场景目录失败: {}", scenesDir, e);
        }

        log.info("场景文件同步完成，新增 {} 个", added);
        return added;
    }

    /**
     * 上传场景 JS 文件（预留，暂未实现前端调用）。
     */
    @Transactional
    public SceneFile uploadSceneFile(String originalName, byte[] content) {
        String extension = ".scene.js";
        if (originalName.contains(".")) {
            int idx = originalName.lastIndexOf('.');
            extension = originalName.substring(idx);
        }

        String storedName = UUID.randomUUID().toString().replace("-", "") + extension;

        try {
            Files.createDirectories(scenesDir);
            Path targetPath = scenesDir.resolve(storedName);
            Files.write(targetPath, content);
        } catch (IOException e) {
            log.error("场景文件写入失败: {}", storedName, e);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "场景文件写入失败");
        }

        String jsContent = new String(content);
        JsonNode meta = SceneMetaParser.parseMeta(jsContent);

        SceneFile scene = new SceneFile();
        scene.setFileName(originalName);
        scene.setStoredName(storedName);
        scene.setFileSize((long) content.length);
        scene.setFileUrl(buildUrl(storedName));
        scene.setStatus(1);
        scene.setDeleted(0);
        scene.setCreateTime(LocalDateTime.now());
        scene.setUpdateTime(LocalDateTime.now());

        if (meta != null) {
            scene.setSceneGroup(SceneMetaParser.extractGroup(meta));
            scene.setSceneId(SceneMetaParser.extractSceneId(meta));
            scene.setSceneName(SceneMetaParser.extractSceneName(meta));
            scene.setHint(SceneMetaParser.extractHint(meta));
            scene.setInputType(SceneMetaParser.extractInputType(meta));
            scene.setInputConfig(SceneMetaParser.extractInputConfig(meta));
        }

        save(scene);
        log.info("场景文件上传成功: {} → {}", originalName, storedName);
        return scene;
    }

    /**
     * 删除场景文件（逻辑删除 + 删除磁盘文件）。
     */
    @Transactional
    public void deleteScene(Long id) {
        SceneFile scene = getSceneById(id);
        scene.setDeleted(1);
        scene.setUpdateTime(LocalDateTime.now());
        updateById(scene);

        try {
            Path filePath = scenesDir.resolve(scene.getStoredName());
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            log.warn("删除场景磁盘文件失败: {}", scene.getStoredName(), e);
        }

        log.info("场景文件已删除: {}", scene.getFileName());
    }

    private String buildUrl(String storedName) {
        String base = publicBaseUrl.endsWith("/")
                ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                : publicBaseUrl;
        return base + "/scenes/" + storedName;
    }
}
