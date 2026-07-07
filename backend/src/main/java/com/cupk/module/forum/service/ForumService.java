package com.cupk.module.forum.service;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.module.forum.dto.*;
import com.cupk.module.forum.entity.ForumComment;
import com.cupk.module.forum.entity.ForumPost;
import com.cupk.module.forum.mapper.ForumMapper;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.CurrentUserInfoHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class ForumService {

    private final ForumMapper forumMapper;

    // ==================== 帖子 ====================

    public Map<String, Object> getPostList(PostListQuery query) {
        int pageNo = query.getPageNo() != null ? query.getPageNo() : 1;
        int pageSize = query.getPageSize() != null ? query.getPageSize() : 10;
        int offset = (pageNo - 1) * pageSize;

        List<ForumPost> posts = forumMapper.findPosts(
                query.getCategory(), query.getKeyword(), query.getSort(), offset, pageSize);
        long total = forumMapper.countPosts(query.getCategory(), query.getKeyword());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("records", posts);
        result.put("total", total);
        result.put("pageNo", pageNo);
        result.put("pageSize", pageSize);
        result.put("pages", (int) Math.ceil((double) total / pageSize));
        return result;
    }

    public PostDetailVO getPostDetail(Long id) {
        ForumPost post = forumMapper.findById(id);
        if (post == null || Boolean.TRUE.equals(post.getIsDeleted())) {
            throw new BusinessException(ErrorCode.FORUM_POST_NOT_FOUND);
        }

        PostDetailVO vo = new PostDetailVO();
        vo.setId(post.getId());
        vo.setTitle(post.getTitle());
        vo.setContent(post.getContent());
        vo.setAuthorId(post.getAuthorId());
        vo.setAuthorName(post.getAuthorName());
        vo.setAuthorAvatarUrl(post.getAuthorAvatarUrl());
        vo.setCategory(post.getCategory());
        vo.setIsPinned(post.getIsPinned());
        vo.setLikeCount(post.getLikeCount());
        vo.setCommentCount(post.getCommentCount());
        vo.setViewCount(post.getViewCount());
        vo.setCreateTime(post.getCreateTime());
        vo.setUpdateTime(post.getUpdateTime());

        // 评论树：扁平列表 + depth 字段
        List<ForumComment> comments = forumMapper.findCommentsByPostId(id);
        Map<Long, Integer> depthMap = new HashMap<>();
        List<CommentVO> commentVOs = new ArrayList<>();

        CurrentUserInfo currentUser = CurrentUserInfoHolder.optional().orElse(null);

        // 批量查询当前用户已点赞的评论ID（避免 N+1）
        Set<Long> likedCommentIds = currentUser != null
                ? new HashSet<>(forumMapper.findLikedCommentIds(currentUser.getUserId(), id))
                : Collections.emptySet();

        for (ForumComment c : comments) {
            CommentVO cvo = new CommentVO();
            cvo.setId(c.getId());
            cvo.setPostId(c.getPostId());
            cvo.setParentId(c.getParentId());
            cvo.setReplyToUserId(c.getReplyToUserId());
            cvo.setReplyToUserName(c.getReplyToUserName());
            cvo.setAuthorId(c.getAuthorId());
            cvo.setAuthorName(c.getAuthorName());
            cvo.setAuthorAvatarUrl(c.getAuthorAvatarUrl());

            if (Boolean.TRUE.equals(c.getIsDeleted())) {
                cvo.setContent("[该评论已被删除]");
                cvo.setIsDeleted(true);
            } else {
                cvo.setContent(c.getContent());
                cvo.setIsDeleted(false);
            }

            cvo.setLikeCount(c.getLikeCount());
            cvo.setCreateTime(c.getCreateTime());

            // 计算深度
            int depth = 0;
            if (c.getParentId() != null) {
                Integer parentDepth = depthMap.get(c.getParentId());
                depth = parentDepth != null ? parentDepth + 1 : 0;
            }
            depthMap.put(c.getId(), depth);
            cvo.setDepth(depth);

            cvo.setLiked(likedCommentIds.contains(c.getId()));

            commentVOs.add(cvo);
        }

        vo.setComments(commentVOs);

        // 当前用户是否已点赞帖子
        if (currentUser != null) {
            vo.setLiked(forumMapper.checkLiked(currentUser.getUserId(), "post", id) > 0);
        } else {
            vo.setLiked(false);
        }

        return vo;
    }

    public ForumPost createPost(PostCreateRequest request) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();

        ForumPost post = new ForumPost();
        post.setTitle(request.getTitle());
        post.setContent(request.getContent());
        post.setCategory(request.getCategory() != null ? request.getCategory() : "general");
        post.setAuthorId(currentUser.getUserId());

        forumMapper.insertPost(post);
        return post;
    }

    public ForumPost updatePost(Long id, PostCreateRequest request) {
        ForumPost post = forumMapper.findById(id);
        if (post == null || Boolean.TRUE.equals(post.getIsDeleted())) {
            throw new BusinessException(ErrorCode.FORUM_POST_NOT_FOUND);
        }
        checkPostOwnership(post);

        post.setTitle(request.getTitle());
        post.setContent(request.getContent());
        if (request.getCategory() != null) {
            post.setCategory(request.getCategory());
        }

        forumMapper.updatePost(post);
        return post;
    }

    public void deletePost(Long id) {
        ForumPost post = forumMapper.findById(id);
        if (post == null || Boolean.TRUE.equals(post.getIsDeleted())) {
            throw new BusinessException(ErrorCode.FORUM_POST_NOT_FOUND);
        }
        checkPostDeletePermission(post);
        forumMapper.softDeletePost(id);
    }

    public void incrementViewCount(Long id) {
        forumMapper.incrementViewCount(id);
    }

    // ==================== 评论 ====================

    @Transactional
    public CommentVO createComment(Long postId, CommentCreateRequest request) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();

        ForumPost post = forumMapper.findById(postId);
        if (post == null || Boolean.TRUE.equals(post.getIsDeleted())) {
            throw new BusinessException(ErrorCode.FORUM_POST_NOT_FOUND);
        }

        // 验证父评论存在
        if (request.getParentId() != null) {
            ForumComment parent = forumMapper.findCommentById(request.getParentId());
            if (parent == null || Boolean.TRUE.equals(parent.getIsDeleted())) {
                throw new BusinessException(ErrorCode.FORUM_COMMENT_NOT_FOUND);
            }
        }

        ForumComment comment = new ForumComment();
        comment.setPostId(postId);
        comment.setParentId(request.getParentId());
        comment.setReplyToUserId(request.getReplyToUserId());
        comment.setAuthorId(currentUser.getUserId());
        comment.setContent(request.getContent());

        forumMapper.insertComment(comment);
        forumMapper.incrementCommentCount(postId);

        CommentVO vo = new CommentVO();
        vo.setId(comment.getId());
        vo.setPostId(postId);
        vo.setParentId(request.getParentId());
        vo.setReplyToUserId(request.getReplyToUserId());
        vo.setAuthorId(currentUser.getUserId());
        vo.setAuthorName(currentUser.getRealName());
        vo.setContent(request.getContent());
        vo.setIsDeleted(false);
        vo.setLikeCount(0);
        vo.setLiked(false);
        vo.setDepth(0);
        return vo;
    }

    @Transactional
    public void deleteComment(Long id) {
        ForumComment comment = forumMapper.findCommentById(id);
        if (comment == null || Boolean.TRUE.equals(comment.getIsDeleted())) {
            throw new BusinessException(ErrorCode.FORUM_COMMENT_NOT_FOUND);
        }
        checkCommentDeletePermission(comment);
        forumMapper.softDeleteComment(id);
        forumMapper.decrementCommentCount(comment.getPostId());
    }

    // ==================== 点赞 ====================

    @Transactional
    public boolean toggleLike(String targetType, Long targetId) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        int liked = forumMapper.checkLiked(currentUser.getUserId(), targetType, targetId);

        if (liked > 0) {
            forumMapper.deleteLikeRecord(currentUser.getUserId(), targetType, targetId);
            if ("post".equals(targetType)) {
                forumMapper.decrementLike(targetId);
            } else {
                forumMapper.decrementCommentLike(targetId);
            }
            return false;
        } else {
            try {
                forumMapper.insertLikeRecord(currentUser.getUserId(), targetType, targetId);
            } catch (DuplicateKeyException e) {
                throw new BusinessException(ErrorCode.FORUM_ALREADY_LIKED);
            }
            if ("post".equals(targetType)) {
                forumMapper.incrementLike(targetId);
            } else {
                forumMapper.incrementCommentLike(targetId);
            }
            return true;
        }
    }

    // ==================== 置顶 ====================

    public ForumPost togglePin(Long id) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        if (!currentUser.hasRole("TEACHER")) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "仅教师可执行置顶操作");
        }

        ForumPost post = forumMapper.findById(id);
        if (post == null || Boolean.TRUE.equals(post.getIsDeleted())) {
            throw new BusinessException(ErrorCode.FORUM_POST_NOT_FOUND);
        }

        boolean newPinned = !Boolean.TRUE.equals(post.getIsPinned());
        forumMapper.togglePin(id, newPinned);
        post.setIsPinned(newPinned);
        return post;
    }

    // ==================== 管理端 ====================

    public Map<String, Object> getAdminPostList(String title, String authorName, int pageNo, int pageSize) {
        int offset = (pageNo - 1) * pageSize;
        List<ForumPost> posts = forumMapper.findPostsForAdmin(title, authorName, offset, pageSize);
        long total = forumMapper.countPostsForAdmin(title, authorName);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("records", posts);
        result.put("total", total);
        result.put("pageNo", pageNo);
        result.put("pageSize", pageSize);
        result.put("pages", (int) Math.ceil((double) total / pageSize));
        return result;
    }

    // ==================== 权限校验 ====================

    private void checkPostOwnership(ForumPost post) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        if (!post.getAuthorId().equals(currentUser.getUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "仅作者本人可编辑帖子");
        }
    }

    private void checkPostDeletePermission(ForumPost post) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        if (!post.getAuthorId().equals(currentUser.getUserId()) && !currentUser.hasRole("TEACHER")) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "仅作者本人或教师可删除帖子");
        }
    }

    private void checkCommentDeletePermission(ForumComment comment) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        if (!comment.getAuthorId().equals(currentUser.getUserId()) && !currentUser.hasRole("TEACHER")) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "仅作者本人或教师可删除评论");
        }
    }
}
