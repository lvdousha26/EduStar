package com.cupk.module.homework.controller;

import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.common.infrastructure.Result;
import com.cupk.module.homework.dto.*;
import com.cupk.module.homework.entity.Homework;
import com.cupk.module.homework.entity.HomeworkSubmission;
import com.cupk.module.homework.service.HomeworkService;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.CurrentUserInfoHolder;
import jakarta.validation.Valid;
import com.cupk.module.classes.mapper.UserClassMapper;
import com.cupk.module.classes.entity.UserClass;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class HomeworkController {

    private final HomeworkService homeworkService;
    private final UserClassMapper userClassMapper;

    @Value("${file.upload-path:uploads}")
    private String uploadPath;

    // ==================== 学生端接口 ====================

    @GetMapping("/student/homeworks")
    public Result<List<HomeworkVO>> studentListHomeworks() {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        // 学生默认查看所有作业（实际应根据学生所属班级筛选）
        List<Homework> homeworks = homeworkService.listForStudent(
                getUserClassIds(user.getUserId()), user.getUserId());
        List<HomeworkVO> vos = new ArrayList<>();
        for (Homework hw : homeworks) {
            HomeworkVO vo = new HomeworkVO();
            BeanUtils.copyProperties(hw, vo);
            HomeworkSubmission sub = homeworkService.getMySubmission(hw.getId(), user.getUserId());
            vo.setSubmitted(sub != null);
            vos.add(vo);
        }
        return Result.success(vos);
    }

    @GetMapping("/student/homeworks/{id}")
    public Result<HomeworkVO> studentGetHomework(@PathVariable Integer id) {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        Homework hw = homeworkService.getHomeworkDetail(id);
        HomeworkVO vo = new HomeworkVO();
        BeanUtils.copyProperties(hw, vo);
        HomeworkSubmission sub = homeworkService.getMySubmission(id, user.getUserId());
        if (sub != null) {
            vo.setSubmitted(true);
        }
        return Result.success(vo);
    }

    @PostMapping("/student/homeworks/{id}/submit")
    public Result<HomeworkSubmission> studentSubmit(@PathVariable Integer id,
                                                     @RequestBody SubmissionRequest request) {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        return Result.success(homeworkService.submit(id, user.getUserId(),
                request.getContent(), request.getFileUrl()));
    }

    @GetMapping("/student/homeworks/{id}/my-submission")
    public Result<HomeworkSubmission> studentGetMySubmission(@PathVariable Integer id) {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        HomeworkSubmission sub = homeworkService.getMySubmission(id, user.getUserId());
        if (sub == null) {
            return Result.success();
        }
        return Result.success(sub);
    }

    // ==================== 教师端接口 ====================

    @GetMapping("/admin/homeworks")
    public Result<List<Homework>> adminListHomeworks() {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        return Result.success(homeworkService.listByTeacher(user.getUserId()));
    }

    @GetMapping("/admin/homeworks/{id}")
    public Result<Homework> adminGetHomework(@PathVariable Integer id) {
        return Result.success(homeworkService.getHomeworkDetail(id));
    }

    @PostMapping("/admin/homeworks")
    public Result<Homework> adminCreateHomework(@Valid @RequestBody HomeworkCreateRequest request) {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        Homework homework = new Homework();
        BeanUtils.copyProperties(request, homework);
        homework.setTeacherId(user.getUserId());
        return Result.success(homeworkService.create(homework));
    }

    @PutMapping("/admin/homeworks/{id}")
    public Result<Homework> adminUpdateHomework(@PathVariable Integer id,
                                                 @RequestBody HomeworkUpdateRequest request) {
        Homework homework = new Homework();
        BeanUtils.copyProperties(request, homework);
        return Result.success(homeworkService.update(id, homework));
    }

    @DeleteMapping("/admin/homeworks/{id}")
    public Result<?> adminDeleteHomework(@PathVariable Integer id) {
        homeworkService.delete(id);
        return Result.success();
    }

    @GetMapping("/admin/homeworks/{id}/submissions")
    public Result<List<HomeworkSubmission>> adminListSubmissions(@PathVariable Integer id) {
        return Result.success(homeworkService.listSubmissions(id));
    }

    @PutMapping("/admin/homeworks/submissions/{submissionId}/grade")
    public Result<HomeworkSubmission> adminGradeSubmission(@PathVariable Long submissionId,
                                                            @RequestBody GradeRequest request) {
        return Result.success(homeworkService.grade(submissionId, request.getScore(), request.getComment()));
    }

    @PostMapping("/student/homeworks/upload")
    public Result<String> uploadFile(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) return Result.error(ErrorCode.FILE_UPLOAD_FAILED);
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.contains(".")) {
            return Result.error(ErrorCode.FILE_TYPE_NOT_ALLOWED);
        }
        String extension = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
        if (!extension.matches("\\.(txt|pdf|doc|docx|zip|rar|7z)$")) {
            return Result.error(ErrorCode.FILE_TYPE_NOT_ALLOWED);
        }
        String savedName = UUID.randomUUID().toString() + extension;
        File baseDir = new File(uploadPath);
        if (!baseDir.isAbsolute()) baseDir = new File(System.getProperty("user.dir"), uploadPath);
        File dir = new File(baseDir, "homework");
        if (!dir.exists()) dir.mkdirs();
        try {
            file.transferTo(new File(dir, savedName));
            return Result.success("上传成功", "/uploads/homework/" + savedName);
        } catch (IOException e) {
            return Result.error(ErrorCode.FILE_UPLOAD_FAILED);
        }
    }

    // ==================== 内部辅助 ====================

    private List<Integer> getUserClassIds(Integer userId) {
        List<UserClass> userClasses = userClassMapper.findByUserId(userId);
        List<Integer> ids = new ArrayList<>();
        for (UserClass uc : userClasses) {
            ids.add(uc.getClassId());
        }
        if (ids.isEmpty()) {
            ids.add(-1); // 未加入班级则无作业
        }
        return ids;
    }

    // ==================== 内部 DTO ====================

    @lombok.Data
    static class SubmissionRequest {
        private String content;
        private String fileUrl;
    }

    @lombok.Data
    static class GradeRequest {
        private Integer score;
        private String comment;
    }
}
