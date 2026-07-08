package com.cupk.module.course.service;

import com.cupk.module.course.entity.Course;
import com.cupk.module.course.mapper.CourseMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CourseService {

    private final CourseMapper courseMapper;

    // ============ 学生端 ============

    public List<Course> findByTag(String tag, String sort, int pageSize) {
        switch (sort) {
            case "popular":
                return courseMapper.findByTagOrderByStudentCount(tag, pageSize);
            case "rating":
                return courseMapper.findByTagOrderByRating(tag, pageSize);
            case "newest":
                return courseMapper.findByTagOrderByCreateTime(tag, pageSize);
            default:
                return courseMapper.findByTag(tag);
        }
    }

    public List<Course> findActive(String sort, int pageSize) {
        switch (sort) {
            case "popular":
                return courseMapper.findActiveOrderByStudentCount(pageSize);
            case "rating":
                return courseMapper.findActiveOrderByRating(pageSize);
            case "newest":
                return courseMapper.findActiveOrderByCreateTime(pageSize);
            default:
                return courseMapper.findActiveWithTeacher();
        }
    }

    public List<Course> searchCourses(String keyword) {
        return courseMapper.searchCourses(keyword);
    }

    public Course getCourseDetail(Integer id) {
        Course course = courseMapper.findById(id);
        if (course == null) {
            throw new IllegalArgumentException("课程不存在");
        }
        return course;
    }

    // ============ 管理端 ============

    public List<Course> findAll() {
        return courseMapper.findAll();
    }

    public List<Course> findByCondition(String name, Integer teacherId, Integer status) {
        return courseMapper.findByCondition(name, teacherId, status);
    }

    public Course findById(Integer id) {
        Course course = courseMapper.findById(id);
        if (course == null) {
            throw new IllegalArgumentException("课程不存在");
        }
        return course;
    }

    public Course create(Course course) {
        if (course.getStatus() == null) {
            course.setStatus(1);
        }
        if (course.getCredits() == null) {
            course.setCredits(0);
        }
        if (course.getHours() == null) {
            course.setHours(0);
        }
        courseMapper.insert(course);
        return course;
    }

    public Course update(Integer id, Course course) {
        findById(id);
        course.setId(id);
        courseMapper.update(course);
        return courseMapper.findById(id);
    }

    public void delete(Integer id) {
        findById(id);
        courseMapper.deleteById(id);
    }

    public Course toggleStatus(Integer id) {
        Course course = findById(id);
        int newStatus = course.getStatus() == 1 ? 0 : 1;
        courseMapper.toggleStatus(id, newStatus);
        course.setStatus(newStatus);
        return course;
    }
}
