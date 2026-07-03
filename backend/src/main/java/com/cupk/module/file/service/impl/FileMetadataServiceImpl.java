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
import java.util.UUID;

@Slf4j
@Service
public class FileMetadataServiceImpl extends ServiceImpl<FileMetadataMapper, FileMetadata> implements FileMetadataService {

    private final Path storageRoot;
    private final String publicBaseUrl;

    public FileMetadataServiceImpl(@Value("${app.file.storage-path:upload-files}") String storagePath,
                                   @Value("${app.file.public-base-url:/files}") String publicBaseUrl) {
        this.storageRoot = Paths.get(storagePath).toAbsolutePath().normalize();
        this.publicBaseUrl = publicBaseUrl;
    }

    @Override
    @Transactional
    public FileMetadata upload(MultipartFile file, String businessType, String businessId) throws IOException {
        validateFile(file, businessType);
        Files.createDirectories(storageRoot);

        String originalName = Objects.requireNonNullElse(file.getOriginalFilename(), "unknown");
        String extension = extractExtension(originalName);
        String storedName = UUID.randomUUID().toString().replace("-", "") + extension;
        Path targetPath = storageRoot.resolve(storedName);
        file.transferTo(targetPath);

        try {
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
                safeDelete(targetPath);
                throw new IllegalStateException("文件元数据入库失败");
            }

            return metadata;
        } catch (RuntimeException ex) {
            safeDelete(targetPath);
            throw ex;
        }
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

        metadata.setDeleted(1);
        metadata.setUpdateTime(LocalDateTime.now());

        boolean updated = updateById(metadata);
        if (!updated) {
            throw new IllegalStateException("文件记录删除失败");
        }

        deleteFileAfterCommit(metadata.getStoredName());
    }

    @Override
    @Transactional
    public FileMetadata replace(Long id, MultipartFile file) throws IOException {
        FileMetadata metadata = getById(id);
        if (metadata == null || Integer.valueOf(1).equals(metadata.getDeleted())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "文件记录不存在");
        }

        validateFile(file, metadata.getBusinessType());
        Files.createDirectories(storageRoot);

        String originalName = Objects.requireNonNullElse(file.getOriginalFilename(), "unknown");
        String extension = extractExtension(originalName);
        String newStoredName = UUID.randomUUID().toString().replace("-", "") + extension;
        Path newPath = storageRoot.resolve(newStoredName);
        file.transferTo(newPath);
        StoredFileRec result = new StoredFileRec(originalName, newStoredName, newPath);

        String oldStoredName = metadata.getStoredName();

        try {
            metadata.setOriginalName(result.originalName());
            metadata.setStoredName(result.newStoredName());
            metadata.setFileType(detectFileType(file, result.originalName()));
            metadata.setFileSize(file.getSize());
            metadata.setUrl(buildUrl(result.newStoredName()));
            metadata.setVersion(metadata.getVersion() == null ? 1 : metadata.getVersion() + 1);
            metadata.setUpdateTime(LocalDateTime.now());

            boolean updated = updateById(metadata);
            if (!updated) {
                safeDelete(result.newPath());
                throw new IllegalStateException("文件替换失败");
            }

            deleteFileAfterCommit(oldStoredName);
            return metadata;
        } catch (RuntimeException ex) {
            safeDelete(result.newPath());
            throw ex;
        }
    }

    private record StoredFileRec(String originalName, String newStoredName, Path newPath) {
    }

    private void validateFile(MultipartFile file, String businessType) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件不能为空");
        }
        if (businessType == null || businessType.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "业务类型不能为空");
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

    private void safeDelete(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ex) {
            log.warn("文件回滚删除失败: {}", path, ex);
        }
    }
}