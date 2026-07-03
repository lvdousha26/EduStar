package com.cupk.module.file.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.cupk.module.file.entity.FileMetadata;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface FileMetadataService extends IService<FileMetadata> {
    FileMetadata upload(MultipartFile file, String businessType, String businessId) throws IOException;

    Page<FileMetadata> pageQuery(int pageNo, int pageSize, String businessType, String keyword);

    void removeByIdWithFile(Long id);

    FileMetadata replace(Long id, MultipartFile file) throws IOException;
}
