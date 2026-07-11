package com.cupk.module.classes.controller;

import com.cupk.common.infrastructure.Result;
import com.cupk.module.classes.entity.Class;
import com.cupk.module.classes.entity.UserClass;
import com.cupk.module.classes.service.ClassService;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.CurrentUserInfoHolder;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ClassController {

    private final ClassService classService;

    private Integer currentUserId() {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        return user.getUserId();
    }

    // ==================== 管理端 ====================

    @GetMapping("/admin/classes")
    public Result<List<Class>> listClasses() {
        return Result.success(classService.listAll());
    }

    @GetMapping("/admin/classes/{id}")
    public Result<Class> getClass(@PathVariable Integer id) {
        return Result.success(classService.detail(id));
    }

    @PostMapping("/admin/classes")
    public Result<Class> createClass(@Valid @RequestBody Map<String, Object> body) {
        Class c = new Class();
        c.setCourseId((Integer) body.get("courseId"));
        c.setClassName((String) body.get("className"));
        return Result.success("创建成功", classService.create(c));
    }

    @PutMapping("/admin/classes/{id}")
    public Result<Class> updateClass(@PathVariable Integer id, @Valid @RequestBody Map<String, Object> body) {
        Class c = new Class();
        c.setCourseId((Integer) body.get("courseId"));
        c.setClassName((String) body.get("className"));
        return Result.success("更新成功", classService.update(id, c));
    }

    @DeleteMapping("/admin/classes/{id}")
    public Result<?> deleteClass(@PathVariable Integer id) {
        classService.delete(id);
        return Result.success("解散成功");
    }

    // ==================== 成员管理 ====================

    @GetMapping("/admin/classes/{id}/members")
    public Result<List<UserClass>> listMembers(@PathVariable Integer id) {
        return Result.success(classService.listMembers(id));
    }

    @PostMapping("/admin/classes/{id}/members")
    public Result<?> addStudent(@PathVariable Integer id, @RequestBody Map<String, Integer> body) {
        classService.addStudent(id, body.get("userId"));
        return Result.success("添加成功");
    }

    @DeleteMapping("/admin/classes/{id}/members/{userId}")
    public Result<?> removeStudent(@PathVariable Integer id, @PathVariable Integer userId) {
        classService.removeStudent(id, userId);
        return Result.success("移出成功");
    }

    // ==================== 学生端 ====================

    @PostMapping("/classes/join")
    public Result<Class> joinClass(@RequestBody Map<String, String> body) {
        return Result.success("加入成功", classService.joinByInviteCode(currentUserId(), body.get("inviteCode")));
    }

    @GetMapping("/classes/my")
    public Result<List<UserClass>> myClasses() {
        return Result.success(classService.myClasses(currentUserId()));
    }
}
