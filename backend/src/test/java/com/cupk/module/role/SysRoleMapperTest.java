package com.cupk.module.role;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.MapperTest;
import com.cupk.module.role.entity.SysRole;
import com.cupk.module.role.mapper.SysRoleMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * SysRole 表 CRUD 测试
 * <p>
 * 每个测试方法前清空 sys_role 表，确保测试间完全隔离。
 * 类级别 @Transactional 保证整体回滚，不污染数据库。
 */
@MapperTest
@DisplayName("SysRole CRUD 测试")
class SysRoleMapperTest {

    @Autowired
    private SysRoleMapper sysRoleMapper;

    /**
     * 每个测试方法执行前清空 sys_role 表，保证测试独立。
     */
    @BeforeEach
    void cleanTable() {
        sysRoleMapper.delete(new LambdaQueryWrapper<>());
    }

    // ==================== Create ====================

    @Test
    @DisplayName("插入角色")
    void testInsert() {
        SysRole role = buildRole(1L, "管理员");
        int rows = sysRoleMapper.insert(role);

        assertThat(rows).isEqualTo(1);
        assertThat(role.getId()).isNotNull();

        SysRole dbRole = sysRoleMapper.selectById(role.getId());
        assertThat(dbRole).isNotNull();
        assertThat(dbRole.getRoleId()).isEqualTo(1);
        assertThat(dbRole.getRoleName()).isEqualTo("管理员");
    }

    @Test
    @DisplayName("批量插入三种角色")
    void testInsertThreeRoles() {
        sysRoleMapper.insert(buildRole(1L, "管理员"));
        sysRoleMapper.insert(buildRole(2L, "教师"));
        sysRoleMapper.insert(buildRole(3L, "学生"));

        List<SysRole> roles = sysRoleMapper.selectList(null);
        assertThat(roles).hasSize(3);
        assertThat(roles).extracting(SysRole::getRoleName)
                .containsExactlyInAnyOrder("管理员", "教师", "学生");
    }

    // ==================== Read ====================

    @Test
    @DisplayName("按ID查询角色")
    void testSelectById() {
        SysRole role = buildRole(2L, "教师");
        sysRoleMapper.insert(role);

        SysRole dbRole = sysRoleMapper.selectById(role.getId());
        assertThat(dbRole).isNotNull();
        assertThat(dbRole.getRoleName()).isEqualTo("教师");
    }

    @Test
    @DisplayName("按角色编码(roleId)查询")
    void testSelectByRoleId() {
        sysRoleMapper.insert(buildRole(1L, "管理员"));
        sysRoleMapper.insert(buildRole(3L, "学生"));

        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysRole::getRoleId, 3);
        SysRole studentRole = sysRoleMapper.selectOne(wrapper);

        assertThat(studentRole).isNotNull();
        assertThat(studentRole.getRoleName()).isEqualTo("学生");
    }

    @Test
    @DisplayName("查询所有角色列表")
    void testSelectList() {
        sysRoleMapper.insert(buildRole(1L, "管理员"));
        sysRoleMapper.insert(buildRole(2L, "教师"));

        List<SysRole> roles = sysRoleMapper.selectList(null);
        assertThat(roles).hasSize(2);
    }

    @Test
    @DisplayName("查询不存在的ID返回null")
    void testSelectByIdNotFound() {
        SysRole role = sysRoleMapper.selectById(99999);
        assertThat(role).isNull();
    }

    // ==================== Update ====================

    @Test
    @DisplayName("更新角色名称")
    void testUpdate() {
        SysRole role = buildRole(2L, "教师");
        sysRoleMapper.insert(role);

        role.setRoleName("讲师");
        int rows = sysRoleMapper.updateById(role);

        assertThat(rows).isEqualTo(1);

        SysRole updated = sysRoleMapper.selectById(role.getId());
        assertThat(updated.getRoleName()).isEqualTo("讲师");
        // roleId 不应被修改
        assertThat(updated.getRoleId()).isEqualTo(2);
    }

    @Test
    @DisplayName("更新不存在的角色返回0")
    void testUpdateNonExistent() {
        SysRole ghost = new SysRole();
        ghost.setId(99999L);
        ghost.setRoleName("幽灵角色");
        int rows = sysRoleMapper.updateById(ghost);
        assertThat(rows).isEqualTo(0);
    }

    // ==================== Delete ====================

    @Test
    @DisplayName("按ID删除角色")
    void testDeleteById() {
        SysRole role = buildRole(1L, "管理员");
        sysRoleMapper.insert(role);

        int rows = sysRoleMapper.deleteById(role.getId());
        assertThat(rows).isEqualTo(1);
        assertThat(sysRoleMapper.selectById(role.getId())).isNull();
    }

    @Test
    @DisplayName("按角色编码(roleId)条件删除")
    void testDeleteByRoleId() {
        sysRoleMapper.insert(buildRole(2L, "教师"));

        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysRole::getRoleId, 2);
        int rows = sysRoleMapper.delete(wrapper);

        assertThat(rows).isEqualTo(1);
        assertThat(sysRoleMapper.selectList(null)).isEmpty();
    }

    @Test
    @DisplayName("删除不存在的角色返回0")
    void testDeleteNonExistent() {
        int rows = sysRoleMapper.deleteById(99999);
        assertThat(rows).isEqualTo(0);
    }

    // ==================== helper ====================

    private static SysRole buildRole(Long roleId, String roleName) {
        SysRole role = new SysRole();
        role.setRoleId(roleId);
        role.setRoleName(roleName);
        return role;
    }
}
