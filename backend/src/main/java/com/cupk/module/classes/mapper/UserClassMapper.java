package com.cupk.module.classes.mapper;

import com.cupk.module.classes.entity.UserClass;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface UserClassMapper {

    @Select("SELECT uc.*, u.real_name AS student_name, u.email AS student_email, u.major AS student_major " +
            "FROM user_class uc " +
            "LEFT JOIN user u ON uc.user_id = u.id " +
            "WHERE uc.class_id = #{classId} " +
            "ORDER BY uc.join_time ASC")
    List<UserClass> findByClassId(@Param("classId") Integer classId);

    @Select("SELECT uc.*, c.class_name, co.name AS course_name " +
            "FROM user_class uc " +
            "LEFT JOIN class c ON uc.class_id = c.id " +
            "LEFT JOIN course co ON c.course_id = co.id " +
            "WHERE uc.user_id = #{userId}")
    List<UserClass> findByUserId(@Param("userId") Integer userId);

    @Select("SELECT COUNT(*) FROM user_class WHERE user_id = #{userId} AND class_id = #{classId}")
    int exists(@Param("userId") Integer userId, @Param("classId") Integer classId);

    @Insert("INSERT INTO user_class (user_id, class_id) VALUES (#{userId}, #{classId})")
    int insert(UserClass uc);

    @Delete("DELETE FROM user_class WHERE user_id = #{userId} AND class_id = #{classId}")
    int delete(@Param("userId") Integer userId, @Param("classId") Integer classId);

    @Delete("DELETE FROM user_class WHERE class_id = #{classId}")
    int deleteByClassId(@Param("classId") Integer classId);
}
