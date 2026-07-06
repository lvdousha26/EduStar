package com.cupk.module.classes.mapper;

import com.cupk.module.classes.entity.Class;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface ClassMapper {

    @Select("SELECT c.*, co.name AS course_name, u.real_name AS teacher_name, " +
            "(SELECT COUNT(*) FROM user_class uc WHERE uc.class_id = c.id) AS student_count " +
            "FROM class c " +
            "LEFT JOIN course co ON c.course_id = co.id " +
            "LEFT JOIN user u ON c.teacher_id = u.id " +
            "ORDER BY c.id ASC")
    List<Class> findAllWithInfo();

    @Select("SELECT c.*, co.name AS course_name, u.real_name AS teacher_name, " +
            "(SELECT COUNT(*) FROM user_class uc WHERE uc.class_id = c.id) AS student_count " +
            "FROM class c " +
            "LEFT JOIN course co ON c.course_id = co.id " +
            "LEFT JOIN user u ON c.teacher_id = u.id " +
            "WHERE c.id = #{id}")
    Class findByIdWithInfo(@Param("id") Integer id);

    @Select("SELECT * FROM class WHERE invite_code = #{code}")
    Class findByInviteCode(@Param("code") String code);

    @Insert("INSERT INTO class (course_id, teacher_id, class_name, invite_code) " +
            "VALUES (#{courseId}, #{teacherId}, #{className}, #{inviteCode})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Class c);

    @Update("UPDATE class SET class_name = #{className}, course_id = #{courseId} WHERE id = #{id}")
    int update(Class c);

    @Delete("DELETE FROM class WHERE id = #{id}")
    int deleteById(@Param("id") Integer id);
}
