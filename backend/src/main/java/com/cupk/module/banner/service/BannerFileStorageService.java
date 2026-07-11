package com.cupk.module.banner.service;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class BannerFileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");

    @Value("${file.upload-path:uploads}")
    private String uploadPath;

    @Value("${app.file.public-base-url:/uploads}")
    private String publicBaseUrl;

    public String storeBannerImage(MultipartFile file) {
        validateFile(file);
        String originalFilename = Objects.requireNonNullElse(file.getOriginalFilename(), "unknown");
        String extension = extractExtension(originalFilename);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException(ErrorCode.FILE_TYPE_NOT_ALLOWED);
        }

        String savedName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        File targetDir = getBannerDir();
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "创建上传目录失败");
        }

        try {
            Path target = targetDir.toPath().resolve(savedName);
            file.transferTo(target);
            return buildPublicUrl(savedName);
        } catch (IOException ex) {
            log.error("Banner图片上传失败", ex);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "Banner图片上传失败");
        }
    }

    public void deleteBannerImageByUrl(String imageUrl) {
        Path filePath = resolvePathFromUrl(imageUrl);
        if (filePath == null) {
            return;
        }
        Runnable deleteTask = () -> {
            try {
                Files.deleteIfExists(filePath);
            } catch (IOException ex) {
                log.warn("删除Banner图片失败: {}", filePath, ex);
            }
        };

        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deleteTask.run();
                }
            });
        } else {
            deleteTask.run();
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件不能为空");
        }
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.contains(".")) {
            throw new BusinessException(ErrorCode.FILE_TYPE_NOT_ALLOWED);
        }
    }

    private String extractExtension(String originalFilename) {
        int index = originalFilename.lastIndexOf('.');
        if (index < 0 || index == originalFilename.length() - 1) {
            throw new BusinessException(ErrorCode.FILE_TYPE_NOT_ALLOWED);
        }
        return originalFilename.substring(index + 1).toLowerCase(Locale.ROOT);
    }

    private File getBannerDir() {
        File dir = new File(uploadPath);
        if (!dir.isAbsolute()) {
            dir = new File(System.getProperty("user.dir"), uploadPath);
        }
        return new File(dir, "banners");
    }

    private Path resolvePathFromUrl(String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) {
            return null;
        }
        String normalized = extractPath(imageUrl.trim());
        if (!normalized.startsWith("/uploads/banners/")) {
            return null;
        }
        String fileName = normalized.substring("/uploads/banners/".length());
        if (fileName.isBlank() || fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            log.warn("跳过非法Banner图片路径: {}", imageUrl);
            return null;
        }
        return getBannerDir().toPath().resolve(fileName);
    }

    private String buildPublicUrl(String savedName) {
        String base = publicBaseUrl.endsWith("/")
                ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                : publicBaseUrl;
        return base + "/banners/" + savedName;
    }

    private String extractPath(String imageUrl) {
        try {
            if (imageUrl.startsWith("http://") || imageUrl.startsWith("https://")) {
                return java.net.URI.create(imageUrl).getPath();
            }
        } catch (Exception ex) {
            log.warn("解析Banner图片URL失败: {}", imageUrl, ex);
        }
        return imageUrl;
    }
}
