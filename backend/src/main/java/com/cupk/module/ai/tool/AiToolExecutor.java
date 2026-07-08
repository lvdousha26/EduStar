package com.cupk.module.ai.tool;

import com.cupk.module.ai.dto.ToolResult;
import com.cupk.module.announcement.service.AnnouncementService;
import com.cupk.module.banner.service.BannerService;
import com.cupk.module.classes.service.ClassService;
import com.cupk.module.course.service.CourseService;
import com.cupk.module.forum.service.ForumService;
import com.cupk.module.homework.service.HomeworkService;
import com.cupk.module.message.service.MessageService;
import com.cupk.module.oj.service.OjService;
import com.cupk.module.user.mapper.UserMapper;
import com.cupk.module.usercenter.service.UserCenterService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
public class AiToolExecutor {

    private final UserMapper userMapper;
    private final CourseService courseService;
    private final ClassService classService;
    private final BannerService bannerService;
    private final AnnouncementService announcementService;
    private final HomeworkService homeworkService;
    private final OjService ojService;
    private final ForumService forumService;
    private final MessageService messageService;
    private final UserCenterService userCenterService;
    private final JdbcTemplate jdbcTemplate;

    public AiToolExecutor(UserMapper userMapper,
                          CourseService courseService,
                          ClassService classService,
                          BannerService bannerService,
                          AnnouncementService announcementService,
                          HomeworkService homeworkService,
                          OjService ojService,
                          ForumService forumService,
                          MessageService messageService,
                          UserCenterService userCenterService,
                          JdbcTemplate jdbcTemplate) {
        this.userMapper = userMapper;
        this.courseService = courseService;
        this.classService = classService;
        this.bannerService = bannerService;
        this.announcementService = announcementService;
        this.homeworkService = homeworkService;
        this.ojService = ojService;
        this.forumService = forumService;
        this.messageService = messageService;
        this.userCenterService = userCenterService;
        this.jdbcTemplate = jdbcTemplate;
    }

    public ToolResult execute(String toolName, Map<String, Object> args,
                              Integer userId, String roleName) {
        return ToolResult.error(toolName, "工具 " + toolName + " 尚未实现");
    }
}
