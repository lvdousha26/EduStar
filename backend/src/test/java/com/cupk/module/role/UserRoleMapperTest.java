package com.cupk.module.role;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.MapperTest;
import com.cupk.module.role.entity.SysRole;
import com.cupk.module.role.entity.UserRole;
import com.cupk.module.role.mapper.SysRoleMapper;
import com.cupk.module.role.mapper.UserRoleMapper;
import com.cupk.module.user.entity.User;
import com.cupk.module.user.mapper.UserMapper;
import com.cupk.testsupport.DatabaseTestSupport;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * UserRole CRUD 与数据库约束测试（单角色模型：user_id UNIQUE）
 */
@MapperTest
@DisplayName("UserRole CRUD 测试")
class UserRoleMapperTest {

    @Autowired
    private UserRoleMapper userRoleMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private SysRoleMapper sysRoleMapper;

    private Integer userId;
    private Integer studentRoleId;
    private Integer adminRoleId;

    @BeforeEach
    void setUp() {
        DatabaseTestSupport.cleanAll(userRoleMapper, userMapper, sysRoleMapper);

        User user = new User();
        user.setUsername("test_user@test.com");
        user.setPassword("pass");
        user.setRealName("测试用户");
        user.setEmail("test_user@test.com");
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.insert(user);
        userId = user.getId();

        SysRole studentRole = new SysRole();
        studentRole.setRoleName("STUDENT");
        sysRoleMapper.insert(studentRole);
        studentRoleId = studentRole.getId();

        SysRole adminRole = new SysRole();
        adminRole.setRoleName("ADMIN");
        sysRoleMapper.insert(adminRole);
        adminRoleId = adminRole.getId();
    }

    @Test
    @DisplayName("为用户分配角色")
    void testInsert() {
        UserRole userRole = buildUserRole(userId, studentRoleId);
        int rows = userRoleMapper.insert(userRole);

        assertThat(rows).isEqualTo(1);
        assertThat(userRole.getId()).isNotNull();

        UserRole dbRecord = userRoleMapper.selectById(userRole.getId());
        assertThat(dbRecord).isNotNull();
        assertThat(dbRecord.getUserId()).isEqualTo(userId);
        assertThat(dbRecord.getRoleId()).isEqualTo(studentRoleId);
    }

    @Test
    @DisplayName("按用户ID查询角色")
    void testSelectByUserId() {
        userRoleMapper.insert(buildUserRole(userId, studentRoleId));

        UserRole dbRecord = selectByUserId(userId);
        assertThat(dbRecord).isNotNull();
        assertThat(dbRecord.getRoleId()).isEqualTo(studentRoleId);
    }

    @Test
    @DisplayName("按角色ID查询用户")
    void testSelectByRoleId() {
        userRoleMapper.insert(buildUserRole(userId, studentRoleId));

        User user2 = buildUser("user2@test.com", "用户二");
        userMapper.insert(user2);
        userRoleMapper.insert(buildUserRole(user2.getId(), studentRoleId));

        LambdaQueryWrapper<UserRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserRole::getRoleId, studentRoleId);
        List<UserRole> userRoles = userRoleMapper.selectList(wrapper);

        assertThat(userRoles).hasSize(2);
    }

    @Test
    @DisplayName("变更用户角色")
    void testUpdateRole() {
        UserRole userRole = buildUserRole(userId, studentRoleId);
        userRoleMapper.insert(userRole);

        userRole.setRoleId(adminRoleId);
        int rows = userRoleMapper.updateById(userRole);

        assertThat(rows).isEqualTo(1);

        UserRole updated = userRoleMapper.selectById(userRole.getId());
        assertThat(updated.getRoleId()).isEqualTo(adminRoleId);
        assertThat(updated.getUserId()).isEqualTo(userId);
    }

    @Test
    @DisplayName("按ID删除用户角色记录")
    void testDeleteById() {
        UserRole userRole = buildUserRole(userId, studentRoleId);
        userRoleMapper.insert(userRole);

        int rows = userRoleMapper.deleteById(userRole.getId());
        assertThat(rows).isEqualTo(1);
        assertThat(userRoleMapper.selectById(userRole.getId())).isNull();
    }

    @Test
    @DisplayName("查询不存在的ID返回null")
    void testSelectByIdNotFound() {
        assertThat(userRoleMapper.selectById(99999)).isNull();
    }

    @Test
    @DisplayName("更新不存在的记录返回0")
    void testUpdateNonExistent() {
        UserRole ghost = new UserRole();
        ghost.setId(99999);
        ghost.setUserId(userId);
        ghost.setRoleId(studentRoleId);
        assertThat(userRoleMapper.updateById(ghost)).isEqualTo(0);
    }

    @Test
    @DisplayName("删除不存在的记录返回0")
    void testDeleteNonExistent() {
        assertThat(userRoleMapper.deleteById(99999)).isEqualTo(0);
    }

    // ==================== 数据库约束 ====================

    @Test
    @DisplayName("同一用户重复分配角色应失败")
    void testDuplicateUserRoleShouldFail() {
        userRoleMapper.insert(buildUserRole(userId, studentRoleId));

        assertThatThrownBy(() -> userRoleMapper.insert(buildUserRole(userId, adminRoleId)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("引用不存在的用户应失败")
    void testInsertWithInvalidUserIdShouldFail() {
        assertThatThrownBy(() -> userRoleMapper.insert(buildUserRole(99999, studentRoleId)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("引用不存在的角色应失败")
    void testInsertWithInvalidRoleIdShouldFail() {
        assertThatThrownBy(() -> userRoleMapper.insert(buildUserRole(userId, 99999)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("删除仍有关联角色的用户应失败")
    void testDeleteUserWithRoleShouldFail() {
        userRoleMapper.insert(buildUserRole(userId, studentRoleId));

        assertThatThrownBy(() -> userMapper.deleteById(userId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("删除仍被引用的角色应失败")
    void testDeleteRoleWithAssignmentShouldFail() {
        userRoleMapper.insert(buildUserRole(userId, studentRoleId));

        assertThatThrownBy(() -> sysRoleMapper.deleteById(studentRoleId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private static UserRole buildUserRole(Integer userId, Integer roleId) {
        UserRole ur = new UserRole();
        ur.setUserId(userId);
        ur.setRoleId(roleId);
        return ur;
    }

    private UserRole selectByUserId(Integer userId) {
        LambdaQueryWrapper<UserRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserRole::getUserId, userId);
        return userRoleMapper.selectOne(wrapper);
    }

    private static User buildUser(String username, String realName) {
        User user = new User();
        user.setUsername(username);
        user.setPassword("pass");
        user.setRealName(realName);
        user.setEmail(username);
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        return user;
    }
}
