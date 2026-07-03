package com.cupk.module.user;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cupk.MapperTest;
import com.cupk.module.user.entity.User;
import com.cupk.module.user.mapper.UserMapper;
import com.cupk.module.role.mapper.SysRoleMapper;
import com.cupk.module.role.mapper.UserRoleMapper;
import com.cupk.testsupport.DatabaseTestSupport;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * User 表 CRUD 测试
 * <p>
 * 每个测试方法前清空 user 表，确保测试间完全隔离。
 * 类级别 @Transactional 保证整体回滚，不污染数据库。
 */
@MapperTest
@DisplayName("User CRUD 测试")
class UserMapperTest {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private UserRoleMapper userRoleMapper;

    @Autowired
    private SysRoleMapper sysRoleMapper;

    /**
     * 按外键顺序清空关联表，避免 seed 数据或残留 user_role 导致清理失败。
     */
    @BeforeEach
    void cleanTable() {
        DatabaseTestSupport.cleanAll(userRoleMapper, userMapper, sysRoleMapper);
    }

    // ==================== Create ====================

    @Test
    @DisplayName("插入用户")
    void testInsert() {
        User user = buildUser("zhangsan@test.com", "张三");
        int rows = userMapper.insert(user);

        assertThat(rows).isEqualTo(1);
        assertThat(user.getId()).isNotNull();

        User dbUser = userMapper.selectById(user.getId());
        assertThat(dbUser).isNotNull();
        assertThat(dbUser.getUsername()).isEqualTo("zhangsan@test.com");
        assertThat(dbUser.getRealName()).isEqualTo("张三");
        assertThat(dbUser.getEmail()).isEqualTo("zhangsan@test.com");
    }

    @Test
    @DisplayName("批量插入用户")
    void testBatchInsert() {
        for (int i = 1; i <= 5; i++) {
            User user = buildUser("student" + i + "@test.com", "学生" + i);
            userMapper.insert(user);
        }

        List<User> users = userMapper.selectList(null);
        assertThat(users).hasSize(5);
    }

    // ==================== Read ====================

    @Test
    @DisplayName("按ID查询用户")
    void testSelectById() {
        User user = buildUser("lisi@test.com", "李四");
        userMapper.insert(user);

        User dbUser = userMapper.selectById(user.getId());

        assertThat(dbUser).isNotNull();
        assertThat(dbUser.getRealName()).isEqualTo("李四");
        assertThat(dbUser.getStatus()).isEqualTo(1);
    }

    @Test
    @DisplayName("按用户名查询（唯一）")
    void testSelectByUsername() {
        User user = buildUser("wangwu@test.com", "王五");
        userMapper.insert(user);

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, "wangwu@test.com");
        User dbUser = userMapper.selectOne(wrapper);

        assertThat(dbUser).isNotNull();
        assertThat(dbUser.getRealName()).isEqualTo("王五");
    }

    @Test
    @DisplayName("查询所有用户列表")
    void testSelectList() {
        userMapper.insert(buildUser("a@test.com", "A"));
        userMapper.insert(buildUser("b@test.com", "B"));
        userMapper.insert(buildUser("c@test.com", "C"));

        List<User> users = userMapper.selectList(null);

        assertThat(users).hasSize(3);
        assertThat(users).extracting(User::getRealName)
                .containsExactlyInAnyOrder("A", "B", "C");
    }

    @Test
    @DisplayName("按状态条件查询")
    void testSelectByStatus() {
        User activeUser = buildUser("active@test.com", "Active");
        activeUser.setStatus(1);
        userMapper.insert(activeUser);

        User disabledUser = buildUser("disabled@test.com", "Disabled");
        disabledUser.setStatus(0);
        userMapper.insert(disabledUser);

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getStatus, 1);
        List<User> activeUsers = userMapper.selectList(wrapper);

        assertThat(activeUsers).hasSize(1);
        assertThat(activeUsers.getFirst().getRealName()).isEqualTo("Active");
    }

    @Test
    @DisplayName("分页查询")
    void testPage() {
        for (int i = 1; i <= 12; i++) {
            userMapper.insert(buildUser("page" + i + "@test.com", "用户" + i));
        }

        IPage<User> page = new Page<>(2, 5); // 第2页，每页5条
        IPage<User> result = userMapper.selectPage(page, null);

        assertThat(result.getTotal()).isEqualTo(12);
        assertThat(result.getCurrent()).isEqualTo(2);
        assertThat(result.getSize()).isEqualTo(5);
        assertThat(result.getPages()).isEqualTo(3);
        assertThat(result.getRecords()).hasSize(5);
    }

    @Test
    @DisplayName("查询不存在的ID返回null")
    void testSelectByIdNotFound() {
        User dbUser = userMapper.selectById(99999);
        assertThat(dbUser).isNull();
    }

    // ==================== Update ====================

    @Test
    @DisplayName("更新用户信息")
    void testUpdate() {
        User user = buildUser("old@test.com", "旧名");
        userMapper.insert(user);

        user.setRealName("新名");
        user.setPhone("13800138000");
        user.setEmail("new@test.com");
        user.setUpdateTime(LocalDateTime.now());
        int rows = userMapper.updateById(user);

        assertThat(rows).isEqualTo(1);

        User updated = userMapper.selectById(user.getId());
        assertThat(updated.getRealName()).isEqualTo("新名");
        assertThat(updated.getPhone()).isEqualTo("13800138000");
        assertThat(updated.getEmail()).isEqualTo("new@test.com");
    }

    @Test
    @DisplayName("按条件更新（先查后改）")
    void testUpdateByCondition() {
        User user = buildUser("cond@test.com", "条件更新");
        user.setStatus(0);
        userMapper.insert(user);

        // 将 status=0 改为 status=1
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getStatus, 0);
        List<User> toUpdate = userMapper.selectList(wrapper);
        toUpdate.forEach(u -> {
            u.setStatus(1);
            userMapper.updateById(u);
        });

        User updated = userMapper.selectById(user.getId());
        assertThat(updated.getStatus()).isEqualTo(1);
    }

    // ==================== Delete ====================

    @Test
    @DisplayName("按ID删除用户")
    void testDeleteById() {
        User user = buildUser("delete@test.com", "待删除");
        userMapper.insert(user);
        Integer userId = user.getId();

        int rows = userMapper.deleteById(userId);

        assertThat(rows).isEqualTo(1);
        assertThat(userMapper.selectById(userId)).isNull();
    }

    @Test
    @DisplayName("按条件批量删除")
    void testBatchDelete() {
        userMapper.insert(buildUser("del1@test.com", "删1"));
        userMapper.insert(buildUser("del2@test.com", "删2"));
        userMapper.insert(buildUser("keep@test.com", "保留"));

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getEmail, "del1@test.com")
                .or()
                .eq(User::getEmail, "del2@test.com");
        userMapper.delete(wrapper);

        List<User> remaining = userMapper.selectList(null);
        assertThat(remaining).hasSize(1);
        assertThat(remaining.getFirst().getRealName()).isEqualTo("保留");
    }

    // ==================== Edge Cases ====================

    @Test
    @DisplayName("更新不存在的记录返回0")
    void testUpdateNonExistent() {
        User ghost = new User();
        ghost.setId(99999);
        ghost.setRealName("幽灵");
        int rows = userMapper.updateById(ghost);
        assertThat(rows).isEqualTo(0);
    }

    @Test
    @DisplayName("删除不存在的记录返回0")
    void testDeleteNonExistent() {
        int rows = userMapper.deleteById(99999);
        assertThat(rows).isEqualTo(0);
    }

    // ==================== helper ====================

    private static User buildUser(String username, String realName) {
        User user = new User();
        user.setUsername(username);
        user.setPassword("$2a$10$placeholder_hashed_password");
        user.setRealName(realName);
        user.setEmail(username);
        user.setPhone("13800000000");
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        return user;
    }
}
