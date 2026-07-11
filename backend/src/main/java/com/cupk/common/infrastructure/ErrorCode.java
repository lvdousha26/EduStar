package com.cupk.common.infrastructure;

import lombok.Getter;

/**
 * 统一错误码枚举
 * <p>
 * 涵盖计算机智慧教育平台所有业务模块的错误码定义，
 * 与接口文档 v1.0 第 1.7 节保持一致。
 */
@Getter
public enum ErrorCode {

    /** 成功 */
    SUCCESS(200, "操作成功"),

    /** 请求参数错误 */
    BAD_REQUEST(400, "请求参数错误"),

    /** 验证码发送过于频繁 */
    VERIFY_CODE_SEND_TOO_FREQUENT(400, "请稍后再试"),

    /** JWT缺失 */
    UNAUTHORIZED(401, "用户未登录"),

    /** JWT过期 */
    TOKEN_EXPIRED(401, "用户令牌已过期"),

    FORBIDDEN(403, "用户无权限访问"),

    NOT_FOUND(404, "访问资源不存在"),
    ALREADY_EXISTS(409, "数据已存在，不可重复操作"),

    /** 用户名或密码错误 */
    INVALID_CREDENTIALS(10001, "用户名或密码错误"),

    /** 账号已被禁用 */
    ACCOUNT_DISABLED(10002, "账号已被禁用"),

    /** 原密码错误 */
    WRONG_OLD_PASSWORD(10003, "原密码错误"),

    /** 用户不存在 */
    USER_NOT_FOUND(10004, "用户不存在"),

    /** 邮箱已注册 */
    EMAIL_ALREADY_REGISTERED(10006, "邮箱已注册"),

    /** 验证码错误或过期 */
    VERIFY_CODE_INVALID(10007, "验证码错误或过期"),
    /** 图形验证码错误 */
    CAPTCHA_INVALID(10010, "图形验证码错误或已过期"),

    /** 不允许操作本人账号状态 */
    CANNOT_OPERATE_SELF(10008, "不允许操作本人账号状态"),

    /** 学生账号无权限访问教师端 */
    STUDENT_NO_TEACHER_ACCESS(10009, "学生账号无权限访问教师端"),


    // ==================== 课程管理 (20001-20009) ====================
    COURSE_NOT_FOUND(20001, "课程不存在"),

    // ==================== Banner 管理 (30001-30009) ====================
    BANNER_NOT_FOUND(30001, "Banner不存在"),
    BANNER_IMAGE_UPLOAD_FAILED(30002, "Banner图片上传失败"),

    // ==================== 文件相关 (60001-60009) ====================
    FILE_TOO_LARGE(60001, "文件大小超出限制"),
    FILE_TYPE_NOT_ALLOWED(60002, "文件类型不允许"),
    FILE_UPLOAD_FAILED(60003, "文件上传失败"),

    // ==================== 闯关学习 (40001-40009) ====================
    CHAPTER_NOT_FOUND(40001, "章节不存在"),
    LEVEL_NOT_FOUND(40002, "关卡不存在"),
    LEVEL_LOCKED(40003, "关卡未解锁，请先完成前置关卡"),
    LEVEL_ALREADY_CLEARED(40004, "关卡已通关，不可重复挑战"),
    QUESTION_NOT_FOUND(40005, "习题不存在"),

    // ==================== AI 助手 (70001-70009) ====================
    AI_NOT_UNLOCKED(70001, "请先解锁AI功能"),
    AI_SERVICE_ERROR(70002, "AI服务暂时不可用"),
    AI_ALREADY_UNLOCKED(70003, "已解锁，无需重复购买"),
    SESSION_NOT_FOUND(70004, "会话不存在"),
    AI_ORDER_NOT_FOUND(70005, "AI订单不存在"),

    // ==================== 公告 (80001-80009) ====================
    ANNOUNCEMENT_NOT_FOUND(80001, "公告不存在"),
    ANNOUNCEMENT_NO_PERMISSION(80002, "无权限修改此公告"),

    // ==================== 私信 (90001-90004) ====================
    MESSAGE_CONTENT_EMPTY(90001, "消息内容不能为空"),
    MESSAGE_RECEIVER_NOT_FOUND(90002, "接收用户不存在"),

    // ==================== 论坛 (90005-90009) ====================
    FORUM_POST_NOT_FOUND(90005, "帖子不存在"),
    FORUM_COMMENT_NOT_FOUND(90006, "评论不存在"),
    FORUM_ALREADY_LIKED(90007, "已经点过赞了"),
    FORUM_NOT_LIKED(90008, "尚未点赞"),

    // ==================== 场景 JS 管理 (50001-50009) ====================
    SCENE_NOT_FOUND(50001, "场景文件不存在"),

    // ==================== AI 场景创作 (75001-75009) ====================
    AI_SCENE_SESSION_NOT_FOUND(75001, "场景创作会话不存在"),
    AI_SCENE_DRAFT_NOT_FOUND(75002, "场景草稿不存在"),
    AI_SCENE_ALREADY_PUBLISHED(75003, "场景已发布，无法继续编辑"),
    AI_SCENE_INVALID_DRAFT(75004, "场景草稿格式无效"),
    AI_SCENE_REFERENCE_NOT_FOUND(75005, "参考资料不存在"),

    // ==================== 作业管理 (21001-21009) ====================
    HOMEWORK_NOT_FOUND(21001, "作业不存在"),
    HOMEWORK_DEADLINE_PASSED(21002, "已超过截止时间，无法提交"),
    HOMEWORK_ALREADY_SUBMITTED(21003, "已提交过该作业"),
    SUBMISSION_NOT_FOUND(21004, "提交记录不存在"),

    // ==================== 在线评测 (22001-22009) ====================
    OJ_PROBLEM_NOT_FOUND(22001, "题目不存在"),
    OJ_TEST_CASE_EMPTY(22002, "测试用例不能为空"),
    OJ_COMPILE_ERROR(22003, "编译错误"),
    OJ_JUDGE_ERROR(22004, "判题服务异常"),
    OJ_PROBLEM_HAS_SUBMISSIONS(22005, "该题目已有提交记录，不可删除"),

    /** 服务器内部错误 */
    SERVER_INTERNAL_ERROR(501, "服务器内部出错");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
