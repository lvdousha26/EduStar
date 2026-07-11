package com.cupk.module.banner.mapper;

import com.cupk.module.banner.entity.Banner;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface BannerMapper {

    @Select("SELECT COUNT(*) FROM banner")
    long countAll();

    @Select("SELECT * FROM banner WHERE is_active = 1 ORDER BY sort_order ASC")
    List<Banner> findActive();

    @Select("SELECT * FROM banner ORDER BY sort_order ASC, id DESC")
    List<Banner> findAll();

    @Select("SELECT * FROM banner WHERE id = #{id}")
    Banner findById(@Param("id") Integer id);

    @Select("<script>" +
            "SELECT * FROM banner WHERE 1=1" +
            "<if test='title != null and title != \"\"'> AND title LIKE CONCAT('%', #{title}, '%')</if>" +
            "<if test='isActive != null'> AND is_active = #{isActive}</if>" +
            "ORDER BY sort_order ASC, id DESC" +
            "</script>")
    List<Banner> findByCondition(@Param("title") String title, @Param("isActive") Boolean isActive);

    @Insert("INSERT INTO banner (image_url, title, subtitle, button_text, button_link, bg_color, sort_order, is_active, create_time, update_time) " +
            "VALUES (#{imageUrl}, #{title}, #{subtitle}, #{buttonText}, #{buttonLink}, #{bgColor}, #{sortOrder}, #{isActive}, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Banner banner);

    @Update("UPDATE banner SET image_url=#{imageUrl}, title=#{title}, subtitle=#{subtitle}, " +
            "button_text=#{buttonText}, button_link=#{buttonLink}, bg_color=#{bgColor}, " +
            "sort_order=#{sortOrder}, is_active=#{isActive}, update_time=NOW() WHERE id=#{id}")
    int update(Banner banner);

    @Delete("DELETE FROM banner WHERE id = #{id}")
    int deleteById(@Param("id") Integer id);

    @Update("UPDATE banner SET is_active = #{isActive}, update_time = NOW() WHERE id = #{id}")
    int toggleStatus(@Param("id") Integer id, @Param("isActive") Boolean isActive);

    @Update("UPDATE banner SET sort_order = #{sortOrder}, update_time = NOW() WHERE id = #{id}")
    int updateSortOrder(@Param("id") Integer id, @Param("sortOrder") Integer sortOrder);
}

