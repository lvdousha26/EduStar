package com.cupk.module.file.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cupk.common.infrastructure.PageResult;
import com.cupk.common.infrastructure.Result;
import com.cupk.module.file.dto.FileUploadRequest;
import com.cupk.module.file.entity.FileMetadata;
import com.cupk.module.file.service.FileMetadataService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@RequestMapping("/api/files")
public class FileMetadataController {

    private final FileMetadataService fileMetadataService;

    public FileMetadataController(FileMetadataService fileMetadataService) {
        this.fileMetadataService = fileMetadataService;
    }

    @PostMapping(value = "/upload", consumes = "multipart/form-data")
    public Result<FileMetadata> upload(@Valid @ModelAttribute FileUploadRequest request) throws IOException {
        return Result.success(fileMetadataService.upload(
                request.getFile(),
                request.getBusinessType(),
                request.getBusinessId()
        ));
    }

    @GetMapping
    public Result<PageResult<FileMetadata>> page(@RequestParam(defaultValue = "1") int pageNo,
                                                 @RequestParam(defaultValue = "10") int pageSize,
                                                 @RequestParam(required = false) String businessType,
                                                 @RequestParam(required = false) String keyword) {
        Page<FileMetadata> page = fileMetadataService.pageQuery(pageNo, pageSize, businessType, keyword);
        return Result.page(PageResult.from(page));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        fileMetadataService.removeByIdWithFile(id);
        return Result.success();
    }

    @PutMapping(value = "/{id}/replace", consumes = "multipart/form-data")
    public Result<FileMetadata> replace(@PathVariable Long id,
                                        @RequestParam("file") org.springframework.web.multipart.MultipartFile file) throws IOException {
        return Result.success(fileMetadataService.replace(id, file));
    }
}