package com.cupk.module.file.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.module.file.entity.FileMetadata;
import com.cupk.module.file.mapper.FileMetadataMapper;
import com.cupk.module.file.service.FileMetadataService;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.CurrentUserInfoHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class FileMetadataServiceImpl extends ServiceImpl<FileMetadataMapper, FileMetadata> implements FileMetadataService {

    private final Path storageRoot;
    private final String publicBaseUrl;

    public FileMetadataServiceImpl(@Value("${file.upload-path:uploads}") String storagePath,
                                   @Value("${app.file.public-base-url:/uploads}") String publicBaseUrl) {
        this.storageRoot = Paths.get(storagePath).toAbsolutePath().normalize();
        this.publicBaseUrl = publicBaseUrl;
    }

    @Override
    @Transactional
    public FileMetadata upload(MultipartFile file, String businessType, String businessId) {
        validateFile(file, businessType);

        String originalName = Objects.requireNonNullElse(file.getOriginalFilename(), "unknown");
        String extension = extractExtension(originalName);
        String storedName = UUID.randomUUID().toString().replace("-", "") + extension;
        CurrentUserInfo currentUserInfo = CurrentUserInfoHolder.optional().orElse(null);

        FileMetadata metadata = new FileMetadata();
        metadata.setOriginalName(originalName);
        metadata.setStoredName(storedName);
        metadata.setFileType(detectFileType(file, originalName));
        metadata.setFileSize(file.getSize());
        metadata.setUrl(buildUrl(storedName));
        metadata.setUploaderId(currentUserInfo == null ? null : currentUserInfo.getUserId());
        metadata.setUploaderName(currentUserInfo == null ? null : currentUserInfo.getRealName());
        metadata.setBusinessType(businessType);
        metadata.setBusinessId(businessId);
        metadata.setVersion(1);
        metadata.setDeleted(0);
        metadata.setCreateTime(LocalDateTime.now());
        metadata.setUpdateTime(LocalDateTime.now());

        boolean saved = save(metadata);
        if (!saved) {
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "文件元数据入库失败");
        }

        try {
            Files.createDirectories(storageRoot);
            Path targetPath = storageRoot.resolve(storedName);
            file.transferTo(targetPath);
        } catch (IOException ex) {
            log.error("文件写入磁盘失败: {}", storedName, ex);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "文件写入磁盘失败");
        }

        return metadata;
    }

    @Override
    public Page<FileMetadata> pageQuery(int pageNo, int pageSize, String businessType, String keyword) {
        LambdaQueryWrapper<FileMetadata> wrapper = new LambdaQueryWrapper<FileMetadata>()
                .eq(FileMetadata::getDeleted, 0)
                .eq(businessType != null && !businessType.isBlank(), FileMetadata::getBusinessType, businessType)
                .and(keyword != null && !keyword.isBlank(), query -> query
                        .like(FileMetadata::getOriginalName, keyword)
                        .or()
                        .like(FileMetadata::getStoredName, keyword)
                        .or()
                        .like(FileMetadata::getBusinessId, keyword))
                .orderByDesc(FileMetadata::getId);

        return page(new Page<>(pageNo, pageSize), wrapper);
    }

    @Override
    @Transactional
    public void removeByIdWithFile(Long id) {
        FileMetadata metadata = getById(id);
        if (metadata == null || Integer.valueOf(1).equals(metadata.getDeleted())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "文件记录不存在");
        }

        CurrentUserInfo currentUserInfo = CurrentUserInfoHolder.optional().orElse(null);
        if (currentUserInfo != null && metadata.getUploaderId() != null
                && !metadata.getUploaderId().equals(currentUserInfo.getUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权操作他人文件");
        }

        metadata.setDeleted(1);
        metadata.setUpdateTime(LocalDateTime.now());

        boolean updated = updateById(metadata);
        if (!updated) {
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "文件记录删除失败");
        }

        deleteFileAfterCommit(metadata.getStoredName());
    }

    @Override
    @Transactional
    public FileMetadata replace(Long id, MultipartFile file) {
        FileMetadata metadata = getById(id);
        if (metadata == null || Integer.valueOf(1).equals(metadata.getDeleted())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "文件记录不存在");
        }

        CurrentUserInfo currentUserInfo = CurrentUserInfoHolder.optional().orElse(null);
        if (currentUserInfo != null && metadata.getUploaderId() != null
                && !metadata.getUploaderId().equals(currentUserInfo.getUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权操作他人文件");
        }

        validateFile(file, metadata.getBusinessType());

        String originalName = Objects.requireNonNullElse(file.getOriginalFilename(), "unknown");
        String extension = extractExtension(originalName);
        String newStoredName = UUID.randomUUID().toString().replace("-", "") + extension;
        String oldStoredName = metadata.getStoredName();

        metadata.setOriginalName(originalName);
        metadata.setStoredName(newStoredName);
        metadata.setFileType(detectFileType(file, originalName));
        metadata.setFileSize(file.getSize());
        metadata.setUrl(buildUrl(newStoredName));
        metadata.setVersion(metadata.getVersion() == null ? 1 : metadata.getVersion() + 1);
        metadata.setUpdateTime(LocalDateTime.now());

        boolean updated = updateById(metadata);
        if (!updated) {
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "文件替换失败");
        }

        try {
            Files.createDirectories(storageRoot);
            Path newPath = storageRoot.resolve(newStoredName);
            file.transferTo(newPath);
        } catch (IOException ex) {
            log.error("替换文件写入磁盘失败: {}", newStoredName, ex);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "文件写入磁盘失败");
        }

        deleteFileAfterCommit(oldStoredName);
        return metadata;
    }

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "gif", "webp", "bmp", "svg",
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "txt", "md", "csv", "json", "xml", "yaml", "yml",
            "zip", "rar", "7z", "tar", "gz",
            "mp3", "mp4", "avi", "mov", "wmv"
    );

    private void validateFile(MultipartFile file, String businessType) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件不能为空");
        }
        if (businessType == null || businessType.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "业务类型不能为空");
        }
        String originalName = file.getOriginalFilename();
        if (originalName != null && originalName.contains(".")) {
            String ext = originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase();
            if (!ALLOWED_EXTENSIONS.contains(ext)) {
                throw new BusinessException(ErrorCode.FILE_TYPE_NOT_ALLOWED);
            }
        }
    }

    private String extractExtension(String originalName) {
        int index = originalName.lastIndexOf('.');
        return index >= 0 ? originalName.substring(index) : "";
    }

    private String detectFileType(MultipartFile file, String originalName) {
        String contentType = file.getContentType();
        if (contentType != null && !contentType.isBlank()) {
            return contentType;
        }
        int index = originalName.lastIndexOf('.');
        return index >= 0 ? originalName.substring(index + 1) : "unknown";
    }

    private String buildUrl(String storedName) {
        String normalizedBase = publicBaseUrl.endsWith("/")
                ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                : publicBaseUrl;
        return normalizedBase + "/" + storedName;
    }

    private void deleteFileAfterCommit(String storedName) {
        Runnable deleteTask = () -> {
            try {
                Files.deleteIfExists(storageRoot.resolve(storedName));
            } catch (IOException ex) {
                log.warn("文件清理失败: {}", storedName, ex);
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

}