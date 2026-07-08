package com.cupk.module.course.mapper;

import com.cupk.module.course.entity.Course;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface CourseMapper {

    @Select("SELECT c.*, u.real_name FROM course c " +
            "LEFT JOIN user u ON c.teacher_id = u.id " +
            "WHERE c.status = 1 ORDER BY c.id ASC")
    List<Course> findActiveWithTeacher();

    @Select("SELECT c.*, u.real_name FROM course c " +
            "LEFT JOIN user u ON c.teacher_id = u.id " +
            "WHERE c.status = 1 ORDER BY c.student_count DESC LIMIT #{pageSize}")
    List<Course> findActiveOrderByStudentCount(@Param("pageSize") int pageSize);

    @Select("SELECT c.*, u.real_name FROM course c " +
            "LEFT JOIN user u ON c.teacher_id = u.id " +
            "WHERE c.status = 1 ORDER BY c.rating DESC LIMIT #{pageSize}")
    List<Course> findActiveOrderByRating(@Param("pageSize") int pageSize);

    @Select("SELECT c.*, u.real_name FROM course c " +
            "LEFT JOIN user u ON c.teacher_id = u.id " +
            "WHERE c.status = 1 ORDER BY c.create_time DESC LIMIT #{pageSize}")
    List<Course> findActiveOrderByCreateTime(@Param("pageSize") int pageSize);

    // Tag filtering
    @Select("SELECT c.*, u.real_name FROM course c " +
            "LEFT JOIN user u ON c.teacher_id = u.id " +
            "WHERE c.status = 1 AND c.tags LIKE CONCAT('%', #{tag}, '%') ORDER BY c.id ASC")
    List<Course> findByTag(@Param("tag") String tag);

    @Select("SELECT c.*, u.real_name FROM course c " +
            "LEFT JOIN user u ON c.teacher_id = u.id " +
            "WHERE c.status = 1 AND c.tags LIKE CONCAT('%', #{tag}, '%') ORDER BY c.student_count DESC LIMIT #{pageSize}")
    List<Course> findByTagOrderByStudentCount(@Param("tag") String tag, @Param("pageSize") int pageSize);

    @Select("SELECT c.*, u.real_name FROM course c " +
            "LEFT JOIN user u ON c.teacher_id = u.id " +
            "WHERE c.status = 1 AND c.tags LIKE CONCAT('%', #{tag}, '%') ORDER BY c.rating DESC LIMIT #{pageSize}")
    List<Course> findByTagOrderByRating(@Param("tag") String tag, @Param("pageSize") int pageSize);

    @Select("SELECT c.*, u.real_name FROM course c " +
            "LEFT JOIN user u ON c.teacher_id = u.id " +
            "WHERE c.status = 1 AND c.tags LIKE CONCAT('%', #{tag}, '%') ORDER BY c.create_time DESC LIMIT #{pageSize}")
    List<Course> findByTagOrderByCreateTime(@Param("tag") String tag, @Param("pageSize") int pageSize);

    @Select("SELECT c.*, u.real_name FROM course c " +
            "LEFT JOIN user u ON c.teacher_id = u.id ORDER BY c.id ASC")
    List<Course> findAll();

    @Select("SELECT c.*, u.real_name FROM course c " +
            "LEFT JOIN user u ON c.teacher_id = u.id " +
            "WHERE c.id = #{id}")
    Course findById(@Param("id") Integer id);

    @Select("<script>" +
            "SELECT c.*, u.real_name FROM course c " +
            "LEFT JOIN user u ON c.teacher_id = u.id WHERE 1=1" +
            "<if test='name != null and name != \"\"'> AND c.name LIKE CONCAT('%', #{name}, '%')</if>" +
            "<if test='teacherId != null'> AND c.teacher_id = #{teacherId}</if>" +
            "<if test='status != null'> AND c.status = #{status}</if>" +
            "ORDER BY c.id ASC" +
            "</script>")
    List<Course> findByCondition(@Param("name") String name,
                                 @Param("teacherId") Integer teacherId,
                                 @Param("status") Integer status);

    @Insert("INSERT INTO course (name, teacher_id, description, credits, hours, " +
            "tags, cover_image, status, create_time, update_time) " +
            "VALUES (#{name}, #{teacherId}, #{description}, #{credits}, #{hours}, " +
            "#{tags}, #{coverImage}, #{status}, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Course course);

    @Update("UPDATE course SET name=#{name}, teacher_id=#{teacherId}, " +
            "description=#{description}, credits=#{credits}, hours=#{hours}, " +
            "tags=#{tags}, cover_image=#{coverImage}, status=#{status}, update_time=NOW() " +
            "WHERE id=#{id}")
    int update(Course course);

    @Delete("DELETE FROM course WHERE id = #{id}")
    int deleteById(@Param("id") Integer id);

    @Update("UPDATE course SET status = #{status}, update_time = NOW() WHERE id = #{id}")
    int toggleStatus(@Param("id") Integer id, @Param("status") Integer status);

    // 学生端：搜索课程（按名称、教师、标签）
    @Select("<script>" +
            "SELECT c.*, u.real_name FROM course c " +
            "LEFT JOIN user u ON c.teacher_id = u.id " +
            "WHERE c.status = 1" +
            "<if test='keyword != null and keyword != \"\"'> " +
            "AND (c.name LIKE CONCAT('%', #{keyword}, '%') " +
            "OR c.tags LIKE CONCAT('%', #{keyword}, '%') " +
            "OR u.real_name LIKE CONCAT('%', #{keyword}, '%'))" +
            "</if>" +
            "ORDER BY c.create_time DESC" +
            "</script>")
    List<Course> searchCourses(@Param("keyword") String keyword);
}
