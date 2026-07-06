package com.cupk.module.forum.controller;

import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.common.infrastructure.Result;
import com.cupk.module.forum.dto.*;
import com.cupk.module.forum.entity.ForumPost;
import com.cupk.module.forum.service.ForumService;
import com.cupk.security.CurrentUserInfoHolder;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ForumController {

    private final ForumService forumService;

    // ==================== 学生端接口 ====================

    @GetMapping("/forum/posts")
    public Result<Map<String, Object>> listPosts(PostListQuery query) {
        Map<String, Object> page = forumService.getPostList(query);
        return Result.success(page);
    }

    @GetMapping("/forum/posts/{id}")
    public Result<PostDetailVO> getPostDetail(@PathVariable Long id) {
        PostDetailVO detail = forumService.getPostDetail(id);
        return Result.success(detail);
    }

    @PostMapping("/forum/posts")
    public Result<ForumPost> createPost(@Valid @RequestBody PostCreateRequest request) {
        ForumPost post = forumService.createPost(request);
        return Result.success("帖子发布成功", post);
    }

    @PutMapping("/forum/posts/{id}")
    public Result<ForumPost> updatePost(@PathVariable Long id, @Valid @RequestBody PostCreateRequest request) {
        ForumPost post = forumService.updatePost(id, request);
        return Result.success("帖子更新成功", post);
    }

    @DeleteMapping("/forum/posts/{id}")
    public Result<Void> deletePost(@PathVariable Long id) {
        forumService.deletePost(id);
        return Result.success("帖子删除成功");
    }

    @PostMapping("/forum/posts/{id}/view")
    public Result<Void> incrementView(@PathVariable Long id) {
        forumService.incrementViewCount(id);
        return Result.success();
    }

    @PostMapping("/forum/posts/{id}/comments")
    public Result<CommentVO> createComment(@PathVariable Long id, @Valid @RequestBody CommentCreateRequest request) {
        CommentVO comment = forumService.createComment(id, request);
        return Result.success("评论发表成功", comment);
    }

    @DeleteMapping("/forum/comments/{id}")
    public Result<Void> deleteComment(@PathVariable Long id) {
        forumService.deleteComment(id);
        return Result.success("评论删除成功");
    }

    @PostMapping("/forum/like")
    public Result<Boolean> toggleLike(@RequestBody Map<String, Object> body) {
        Object typeObj = body.get("targetType");
        Object idObj = body.get("targetId");
        if (typeObj == null || idObj == null) {
            return Result.error(ErrorCode.BAD_REQUEST, "参数不完整");
        }
        String targetType = typeObj.toString();
        Long targetId = idObj instanceof Number ? ((Number) idObj).longValue() : Long.parseLong(idObj.toString());
        boolean liked = forumService.toggleLike(targetType, targetId);
        return Result.success(liked ? "点赞成功" : "已取消点赞", liked);
    }

    // ==================== 管理端接口 ====================

    @GetMapping("/admin/forum/posts")
    public Result<Map<String, Object>> adminListPosts(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String authorName,
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "10") int pageSize) {
        Map<String, Object> page = forumService.getAdminPostList(title, authorName, pageNo, pageSize);
        return Result.success(page);
    }

    @PutMapping("/admin/forum/posts/{id}/pin")
    public Result<ForumPost> togglePin(@PathVariable Long id) {
        ForumPost post = forumService.togglePin(id);
        String message = Boolean.TRUE.equals(post.getIsPinned()) ? "帖子已置顶" : "已取消置顶";
        return Result.success(message, post);
    }

    @DeleteMapping("/admin/forum/posts/{id}")
    public Result<Void> adminDeletePost(@PathVariable Long id) {
        log.info("管理端删除帖子, id={}, operator={}", id, CurrentUserInfoHolder.get().getUserId());
        forumService.deletePost(id);
        return Result.success("帖子删除成功");
    }
}
