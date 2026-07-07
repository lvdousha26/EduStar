package com.cupk.module.forum.mapper;

import com.cupk.module.forum.entity.ForumComment;
import com.cupk.module.forum.entity.ForumPost;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface ForumMapper {

    // ==================== 帖子查询 ====================

    @Select("<script>" +
            "SELECT p.*, u.real_name AS authorName, u.avatar_url AS authorAvatarUrl " +
            "FROM forum_post p LEFT JOIN user u ON p.author_id = u.id " +
            "WHERE p.is_deleted = 0 " +
            "<if test='category != null and category != \"\"'> AND p.category = #{category}</if>" +
            "<if test='keyword != null and keyword != \"\"'> AND p.title LIKE CONCAT('%', #{keyword}, '%')</if>" +
            "<choose>" +
            "  <when test='sort == \"hot\"'> ORDER BY p.like_count DESC, p.create_time DESC</when>" +
            "  <otherwise> ORDER BY p.is_pinned DESC, p.create_time DESC</otherwise>" +
            "</choose>" +
            "LIMIT #{offset}, #{limit}" +
            "</script>")
    List<ForumPost> findPosts(@Param("category") String category,
                              @Param("keyword") String keyword,
                              @Param("sort") String sort,
                              @Param("offset") int offset,
                              @Param("limit") int limit);

    @Select("<script>" +
            "SELECT COUNT(*) FROM forum_post WHERE is_deleted = 0 " +
            "<if test='category != null and category != \"\"'> AND category = #{category}</if>" +
            "<if test='keyword != null and keyword != \"\"'> AND title LIKE CONCAT('%', #{keyword}, '%')</if>" +
            "</script>")
    long countPosts(@Param("category") String category, @Param("keyword") String keyword);

    @Select("SELECT p.*, u.real_name AS authorName, u.avatar_url AS authorAvatarUrl " +
            "FROM forum_post p LEFT JOIN user u ON p.author_id = u.id " +
            "WHERE p.id = #{id}")
    ForumPost findById(@Param("id") Long id);

    @Select("<script>" +
            "SELECT c.*, u.real_name AS authorName, u.avatar_url AS authorAvatarUrl, " +
            "ru.real_name AS replyToUserName " +
            "FROM forum_comment c " +
            "LEFT JOIN user u ON c.author_id = u.id " +
            "LEFT JOIN user ru ON c.reply_to_user_id = ru.id " +
            "WHERE c.post_id = #{postId} " +
            "ORDER BY " +
            "  COALESCE(c.parent_id, c.id), " +
            "  c.parent_id IS NOT NULL, " +
            "  c.create_time ASC " +
            "LIMIT 200" +
            "</script>")
    List<ForumComment> findCommentsByPostId(@Param("postId") Long postId);

    @Select("<script>" +
            "SELECT c.id FROM forum_comment c " +
            "INNER JOIN user_like_record lr ON lr.target_id = c.id " +
            "AND lr.target_type = 'comment' AND lr.user_id = #{userId} " +
            "WHERE c.post_id = #{postId}" +
            "</script>")
    List<Long> findLikedCommentIds(@Param("userId") Integer userId, @Param("postId") Long postId);

    // ==================== 帖子管理列表（含筛选） ====================

    @Select("<script>" +
            "SELECT p.*, u.real_name AS authorName, u.avatar_url AS authorAvatarUrl " +
            "FROM forum_post p LEFT JOIN user u ON p.author_id = u.id " +
            "WHERE 1=1 " +
            "<if test='title != null and title != \"\"'> AND p.title LIKE CONCAT('%', #{title}, '%')</if>" +
            "<if test='authorName != null and authorName != \"\"'> AND u.real_name LIKE CONCAT('%', #{authorName}, '%')</if>" +
            "ORDER BY p.is_pinned DESC, p.create_time DESC " +
            "LIMIT #{offset}, #{limit}" +
            "</script>")
    List<ForumPost> findPostsForAdmin(@Param("title") String title,
                                      @Param("authorName") String authorName,
                                      @Param("offset") int offset,
                                      @Param("limit") int limit);

    @Select("<script>" +
            "SELECT COUNT(*) FROM forum_post p LEFT JOIN user u ON p.author_id = u.id WHERE 1=1 " +
            "<if test='title != null and title != \"\"'> AND p.title LIKE CONCAT('%', #{title}, '%')</if>" +
            "<if test='authorName != null and authorName != \"\"'> AND u.real_name LIKE CONCAT('%', #{authorName}, '%')</if>" +
            "</script>")
    long countPostsForAdmin(@Param("title") String title, @Param("authorName") String authorName);

    // ==================== 帖子写入 ====================

    @Insert("INSERT INTO forum_post (title, content, author_id, category, is_pinned, is_deleted, like_count, comment_count, view_count, create_time, update_time) " +
            "VALUES (#{title}, #{content}, #{authorId}, #{category}, 0, 0, 0, 0, 0, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertPost(ForumPost post);

    @Update("UPDATE forum_post SET title=#{title}, content=#{content}, category=#{category}, update_time=NOW() WHERE id=#{id}")
    int updatePost(ForumPost post);

    @Update("UPDATE forum_post SET is_deleted = 1, update_time = NOW() WHERE id = #{id}")
    int softDeletePost(@Param("id") Long id);

    @Update("UPDATE forum_post SET is_pinned = #{isPinned}, update_time = NOW() WHERE id = #{id}")
    int togglePin(@Param("id") Long id, @Param("isPinned") boolean isPinned);

    @Update("UPDATE forum_post SET view_count = view_count + 1 WHERE id = #{id}")
    int incrementViewCount(@Param("id") Long id);

    @Update("UPDATE forum_post SET comment_count = comment_count + 1 WHERE id = #{id}")
    int incrementCommentCount(@Param("id") Long id);

    @Update("UPDATE forum_post SET comment_count = comment_count - 1 WHERE id = #{id} AND comment_count > 0")
    int decrementCommentCount(@Param("id") Long id);

    @Update("UPDATE forum_post SET like_count = like_count + 1 WHERE id = #{id}")
    int incrementLike(@Param("id") Long id);

    @Update("UPDATE forum_post SET like_count = like_count - 1 WHERE id = #{id} AND like_count > 0")
    int decrementLike(@Param("id") Long id);

    // ==================== 评论写入 ====================

    @Insert("INSERT INTO forum_comment (post_id, parent_id, reply_to_user_id, author_id, content, is_deleted, like_count, create_time) " +
            "VALUES (#{postId}, #{parentId}, #{replyToUserId}, #{authorId}, #{content}, 0, 0, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertComment(ForumComment comment);

    @Select("SELECT * FROM forum_comment WHERE id = #{id}")
    ForumComment findCommentById(@Param("id") Long id);

    @Update("UPDATE forum_comment SET is_deleted = 1 WHERE id = #{id}")
    int softDeleteComment(@Param("id") Long id);

    @Update("UPDATE forum_comment SET like_count = like_count + 1 WHERE id = #{id}")
    int incrementCommentLike(@Param("id") Long id);

    @Update("UPDATE forum_comment SET like_count = like_count - 1 WHERE id = #{id} AND like_count > 0")
    int decrementCommentLike(@Param("id") Long id);

    // ==================== 点赞记录 ====================

    @Insert("INSERT INTO user_like_record (user_id, target_type, target_id, create_time) VALUES (#{userId}, #{targetType}, #{targetId}, NOW())")
    int insertLikeRecord(@Param("userId") Integer userId,
                         @Param("targetType") String targetType,
                         @Param("targetId") Long targetId);

    @Delete("DELETE FROM user_like_record WHERE user_id = #{userId} AND target_type = #{targetType} AND target_id = #{targetId}")
    int deleteLikeRecord(@Param("userId") Integer userId,
                         @Param("targetType") String targetType,
                         @Param("targetId") Long targetId);

    @Select("SELECT COUNT(*) FROM user_like_record WHERE user_id = #{userId} AND target_type = #{targetType} AND target_id = #{targetId}")
    int checkLiked(@Param("userId") Integer userId,
                   @Param("targetType") String targetType,
                   @Param("targetId") Long targetId);

    @Select("SELECT COUNT(*) FROM forum_post WHERE create_time >= #{since} AND is_deleted = 0")
    long countPostsSince(@Param("since") java.time.LocalDateTime since);
}
