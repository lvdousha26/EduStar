package com.cupk.module.course.controller;

import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.common.infrastructure.Result;
import com.cupk.module.course.dto.CourseCreateRequest;
import com.cupk.module.course.dto.CourseUpdateRequest;
import com.cupk.module.course.entity.Course;
import com.cupk.module.challenge.entity.Chapter;
import com.cupk.module.challenge.service.ChapterService;
import com.cupk.module.course.service.CourseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;
    private final ChapterService chapterService;

    @Value("${file.upload-path:uploads}")
    private String uploadPath;

    private File getUploadDir() {
        File dir = new File(uploadPath);
        if (!dir.isAbsolute()) {
            dir = new File(System.getProperty("user.dir"), uploadPath);
        }
        return dir;
    }

    // ==================== 学生端接口 ====================

    @GetMapping("/courses")
    public Result<List<Course>> listCourses(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false, defaultValue = "id") String sort,
            @RequestParam(required = false, defaultValue = "50") int pageSize) {
        if (keyword != null && !keyword.isEmpty()) {
            return Result.success(courseService.searchCourses(keyword));
        }
        if (tag != null && !tag.isEmpty()) {
            return Result.success(courseService.findByTag(tag, sort, pageSize));
        }
        return Result.success(courseService.findActive(sort, pageSize));
    }

    @GetMapping("/courses/{id}")
    public Result<Course> getCourseDetail(@PathVariable Integer id) {
        try {
            return Result.success(courseService.getCourseDetail(id));
        } catch (IllegalArgumentException e) {
            return Result.error(ErrorCode.COURSE_NOT_FOUND);
        }
    }

    @GetMapping("/courses/{id}/chapters")
    public Result<List<Chapter>> getCourseChapters(@PathVariable Integer id) {
        return Result.success(chapterService.listByCourse(id));
    }

    @GetMapping("/courses/{id}/has-challenges")
    public Result<Boolean> hasChallenges(@PathVariable Integer id) {
        return Result.success(chapterService.hasLevels(id));
    }

    @GetMapping("/courses/with-challenges")
    public Result<List<Course>> coursesWithChallenges() {
        List<Course> all = courseService.findActive("id", 100);
        List<Course> result = new java.util.ArrayList<>();
        for (Course c : all) {
            if (chapterService.hasLevels(c.getId())) {
                result.add(c);
            }
        }
        return Result.success(result);
    }

    // ==================== 管理端接口 ====================

    @GetMapping("/admin/courses")
    public Result<List<Course>> adminListCourses(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Integer teacherId,
            @RequestParam(required = false) Integer status) {
        if (name != null || teacherId != null || status != null) {
            return Result.success(courseService.findByCondition(name, teacherId, status));
        }
        return Result.success(courseService.findAll());
    }

    @GetMapping("/admin/courses/{id}")
    public Result<Course> adminGetCourse(@PathVariable Integer id) {
        try {
            return Result.success(courseService.findById(id));
        } catch (IllegalArgumentException e) {
            return Result.error(ErrorCode.COURSE_NOT_FOUND);
        }
    }

    @PostMapping("/admin/courses")
    public Result<Course> createCourse(@Valid @RequestBody CourseCreateRequest request) {
        Course course = new Course();
        BeanUtils.copyProperties(request, course);
        return Result.success(courseService.create(course));
    }

    @PutMapping("/admin/courses/{id}")
    public Result<Course> updateCourse(@PathVariable Integer id,
                                       @Valid @RequestBody CourseUpdateRequest request) {
        Course course = new Course();
        BeanUtils.copyProperties(request, course);
        try {
            return Result.success(courseService.update(id, course));
        } catch (IllegalArgumentException e) {
            return Result.error(ErrorCode.COURSE_NOT_FOUND);
        }
    }

    @DeleteMapping("/admin/courses/{id}")
    public Result<?> deleteCourse(@PathVariable Integer id) {
        try {
            courseService.delete(id);
            return Result.success();
        } catch (IllegalArgumentException e) {
            return Result.error(ErrorCode.COURSE_NOT_FOUND);
        }
    }

    @PatchMapping("/admin/courses/{id}/toggle")
    public Result<Course> toggleCourse(@PathVariable Integer id) {
        try {
            return Result.success(courseService.toggleStatus(id));
        } catch (IllegalArgumentException e) {
            return Result.error(ErrorCode.COURSE_NOT_FOUND);
        }
    }

    @PostMapping("/admin/courses/upload")
    public Result<String> uploadCover(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return Result.error(ErrorCode.FILE_UPLOAD_FAILED);
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.contains(".")) {
            return Result.error(ErrorCode.FILE_TYPE_NOT_ALLOWED);
        }

        String extension = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
        if (!extension.matches("\\.(jpg|jpeg|png|gif|webp)$")) {
            return Result.error(ErrorCode.FILE_TYPE_NOT_ALLOWED);
        }

        String savedName = UUID.randomUUID().toString() + extension;
        String relativeDir = "courses";
        File baseDir = getUploadDir();
        File dir = new File(baseDir, relativeDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        try {
            File dest = new File(dir, savedName);
            file.transferTo(dest);
            String url = "/uploads/" + relativeDir + "/" + savedName;
            log.info("课程封面上传成功: {}", url);
            return Result.success("上传成功", url);
        } catch (IOException e) {
            log.error("课程封面上传失败", e);
            return Result.error(ErrorCode.FILE_UPLOAD_FAILED);
        }
    }
}
