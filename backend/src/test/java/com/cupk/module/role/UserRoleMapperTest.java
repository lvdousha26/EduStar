package com.cupk.module.role;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.MapperTest;
import com.cupk.module.role.entity.SysRole;
import com.cupk.module.role.entity.UserRole;
import com.cupk.module.role.mapper.SysRoleMapper;
import com.cupk.module.role.mapper.UserRoleMapper;
import com.cupk.module.user.entity.User;
import com.cupk.module.user.mapper.UserMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * UserRole 关联表 CRUD 测试
 * <p>
 * 每个测试方法前统一清空三张表并按需重建依赖数据，确保测试间完全隔离。
 * 类级别 @Transactional 保证整体回滚，不污染数据库。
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

    private Long userId;
    private Long studentRoleId;  // sys_role 表主键 id
    private Long adminRoleId;    // sys_role 表主键 id

    /**
     * 每个测试方法前：
     * 1. 按 FK 顺序清空三张表（user_role → user → sys_role）
     * 2. 创建 1 个测试用户 + 2 个测试角色
     */
    @BeforeEach
    void setUp() {
        // ===== 按 FK 依赖顺序清空（子表 → 父表）=====
        userRoleMapper.delete(new LambdaQueryWrapper<>());
        userMapper.delete(new LambdaQueryWrapper<>());
        sysRoleMapper.delete(new LambdaQueryWrapper<>());

        // ===== 创建测试用户 =====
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

        // ===== 创建学生角色 =====
        SysRole studentRole = new SysRole();
        studentRole.setRoleId(3L);
        studentRole.setRoleName("学生");
        sysRoleMapper.insert(studentRole);
        studentRoleId = studentRole.getId();

        // ===== 创建管理员角色 =====
        SysRole adminRole = new SysRole();
        adminRole.setRoleId(1L);
        adminRole.setRoleName("管理员");
        sysRoleMapper.insert(adminRole);
        adminRoleId = adminRole.getId();
    }

    // ==================== Create ====================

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
    @DisplayName("为用户分配多个角色")
    void testInsertMultipleRoles() {
        userRoleMapper.insert(buildUserRole(userId, studentRoleId));
        userRoleMapper.insert(buildUserRole(userId, adminRoleId));

        LambdaQueryWrapper<UserRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserRole::getUserId, userId);
        List<UserRole> userRoles = userRoleMapper.selectList(wrapper);

        assertThat(userRoles).hasSize(2);
        assertThat(userRoles).extracting(UserRole::getRoleId)
                .containsExactlyInAnyOrder(studentRoleId, adminRoleId);
    }

    // ==================== Read ====================

    @Test
    @DisplayName("按ID查询用户角色记录")
    void testSelectById() {
        UserRole userRole = buildUserRole(userId, studentRoleId);
        userRoleMapper.insert(userRole);

        UserRole dbRecord = userRoleMapper.selectById(userRole.getId());
        assertThat(dbRecord).isNotNull();
        assertThat(dbRecord.getUserId()).isEqualTo(userId);
    }

    @Test
    @DisplayName("按用户ID查询其所有角色")
    void testSelectByUserId() {
        userRoleMapper.insert(buildUserRole(userId, studentRoleId));
        userRoleMapper.insert(buildUserRole(userId, adminRoleId));

        LambdaQueryWrapper<UserRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserRole::getUserId, userId);
        List<UserRole> roles = userRoleMapper.selectList(wrapper);

        assertThat(roles).hasSize(2);
    }

    @Test
    @DisplayName("按角色ID查询拥有该角色的用户")
    void testSelectByRoleId() {
        userRoleMapper.insert(buildUserRole(userId, studentRoleId));

        // 创建第二个用户也分配学生角色
        User user2 = new User();
        user2.setUsername("user2@test.com");
        user2.setPassword("pass");
        user2.setRealName("用户二");
        user2.setEmail("user2@test.com");
        user2.setStatus(1);
        user2.setCreateTime(LocalDateTime.now());
        user2.setUpdateTime(LocalDateTime.now());
        userMapper.insert(user2);

        userRoleMapper.insert(buildUserRole(user2.getId(), studentRoleId));

        LambdaQueryWrapper<UserRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserRole::getRoleId, studentRoleId);
        List<UserRole> userRoles = userRoleMapper.selectList(wrapper);

        assertThat(userRoles).hasSize(2);
    }

    @Test
    @DisplayName("查询不存在的ID返回null")
    void testSelectByIdNotFound() {
        UserRole record = userRoleMapper.selectById(99999);
        assertThat(record).isNull();
    }

    // ==================== Update ====================

    @Test
    @DisplayName("变更用户角色")
    void testUpdate() {
        UserRole userRole = buildUserRole(userId, studentRoleId);
        userRoleMapper.insert(userRole);

        // 将学生角色改为管理员角色
        userRole.setRoleId(adminRoleId);
        int rows = userRoleMapper.updateById(userRole);

        assertThat(rows).isEqualTo(1);

        UserRole updated = userRoleMapper.selectById(userRole.getId());
        assertThat(updated.getRoleId()).isEqualTo(adminRoleId);
        assertThat(updated.getUserId()).isEqualTo(userId);
    }

    @Test
    @DisplayName("更新不存在的记录返回0")
    void testUpdateNonExistent() {
        UserRole ghost = new UserRole();
        ghost.setId(99999L);
        ghost.setUserId(userId);
        ghost.setRoleId(studentRoleId);
        int rows = userRoleMapper.updateById(ghost);
        assertThat(rows).isEqualTo(0);
    }

    // ==================== Delete ====================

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
    @DisplayName("删除用户的所有角色")
    void testDeleteByUserId() {
        userRoleMapper.insert(buildUserRole(userId, studentRoleId));
        userRoleMapper.insert(buildUserRole(userId, adminRoleId));

        LambdaQueryWrapper<UserRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserRole::getUserId, userId);
        int rows = userRoleMapper.delete(wrapper);

        assertThat(rows).isEqualTo(2);
        assertThat(userRoleMapper.selectList(
                new LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, userId)))
                .isEmpty();
    }

    @Test
    @DisplayName("删除不存在的记录返回0")
    void testDeleteNonExistent() {
        int rows = userRoleMapper.deleteById(99999);
        assertThat(rows).isEqualTo(0);
    }

    // ==================== helper ====================

    private static UserRole buildUserRole(Long userId, Long roleId) {
        UserRole ur = new UserRole();
        ur.setUserId(userId);
        ur.setRoleId(roleId);
        return ur;
    }
}
