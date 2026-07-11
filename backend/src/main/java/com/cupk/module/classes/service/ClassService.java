package com.cupk.module.classes.service;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.module.classes.entity.Class;
import com.cupk.module.classes.entity.UserClass;
import com.cupk.module.classes.mapper.ClassMapper;
import com.cupk.module.classes.mapper.UserClassMapper;
import com.cupk.module.course.entity.Course;
import com.cupk.module.course.mapper.CourseMapper;
import com.cupk.module.role.service.RoleService;
import com.cupk.module.role.entity.SysRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class ClassService {

    private final ClassMapper classMapper;
    private final UserClassMapper userClassMapper;
    private final CourseMapper courseMapper;
    private final RoleService roleService;

    // ==================== 班级 CRUD ====================

    public List<Class> listAll() {
        return classMapper.findAllWithInfo();
    }

    public Class detail(Integer id) {
        Class c = classMapper.findByIdWithInfo(id);
        if (c == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return c;
    }

    @Transactional
    public Class create(Class c) {
        Course course = courseMapper.findById(c.getCourseId());
        if (course == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "课程不存在");
        }
        c.setTeacherId(course.getTeacherId());
        c.setInviteCode(generateInviteCode());
        classMapper.insert(c);
        return classMapper.findByIdWithInfo(c.getId());
    }

    public Class update(Integer id, Class c) {
        Class existing = classMapper.findByIdWithInfo(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "班级不存在");
        }
        c.setId(id);
        classMapper.update(c);
        return classMapper.findByIdWithInfo(id);
    }

    @Transactional
    public void delete(Integer id) {
        Class existing = classMapper.findByIdWithInfo(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "班级不存在");
        }
        userClassMapper.deleteByClassId(id);
        classMapper.deleteById(id);
    }

    // ==================== 成员管理 ====================

    public List<UserClass> listMembers(Integer classId) {
        return userClassMapper.findByClassId(classId);
    }

    public void addStudent(Integer classId, Integer userId) {
        SysRole role = roleService.getRoleByUserId(userId);
        if (role == null || !RoleService.isStudent(role.getRoleName())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能将学生添加到班级中");
        }
        if (userClassMapper.exists(userId, classId) > 0) {
            throw new BusinessException(ErrorCode.ALREADY_EXISTS, "该学生已在此班级中");
        }
        UserClass uc = new UserClass();
        uc.setClassId(classId);
        uc.setUserId(userId);
        userClassMapper.insert(uc);
    }

    public void removeStudent(Integer classId, Integer userId) {
        if (userClassMapper.exists(userId, classId) == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "该学生不在此班级中");
        }
        userClassMapper.delete(userId, classId);
    }

    // ==================== 学生端 ====================

    public Class joinByInviteCode(Integer userId, String code) {
        Class c = classMapper.findByInviteCode(code);
        if (c == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "邀请码无效，班级不存在");
        }
        if (userClassMapper.exists(userId, c.getId()) > 0) {
            throw new BusinessException(ErrorCode.ALREADY_EXISTS, "你已加入该班级");
        }
        UserClass uc = new UserClass();
        uc.setClassId(c.getId());
        uc.setUserId(userId);
        userClassMapper.insert(uc);
        return classMapper.findByIdWithInfo(c.getId());
    }

    public List<UserClass> myClasses(Integer userId) {
        return userClassMapper.findByUserId(userId);
    }

    // ==================== 工具方法 ====================

    private String generateInviteCode() {
        String code;
        do {
            code = String.format("%06d", ThreadLocalRandom.current().nextInt(1000000));
        } while (classMapper.findByInviteCode(code) != null);
        return code;
    }
}
