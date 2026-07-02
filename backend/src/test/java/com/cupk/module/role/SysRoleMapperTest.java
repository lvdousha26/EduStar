package com.cupk.module.role;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.MapperTest;
import com.cupk.module.role.entity.SysRole;
import com.cupk.module.role.mapper.SysRoleMapper;
import com.cupk.module.role.mapper.UserRoleMapper;
import com.cupk.module.user.mapper.UserMapper;
import com.cupk.testsupport.DatabaseTestSupport;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * SysRole 表 CRUD 测试
 */
@MapperTest
@DisplayName("SysRole CRUD 测试")
class SysRoleMapperTest {

    @Autowired
    private SysRoleMapper sysRoleMapper;

    @Autowired
    private UserRoleMapper userRoleMapper;

    @Autowired
    private UserMapper userMapper;

    @BeforeEach
    void cleanTable() {
        DatabaseTestSupport.cleanAll(userRoleMapper, userMapper, sysRoleMapper);
    }

    @Test
    @DisplayName("插入角色")
    void testInsert() {
        SysRole role = buildRole("ADMIN");
        int rows = sysRoleMapper.insert(role);

        assertThat(rows).isEqualTo(1);
        assertThat(role.getId()).isNotNull();

        SysRole dbRole = sysRoleMapper.selectById(role.getId());
        assertThat(dbRole).isNotNull();
        assertThat(dbRole.getRoleName()).isEqualTo("ADMIN");
    }

    @Test
    @DisplayName("批量插入三种角色")
    void testInsertThreeRoles() {
        sysRoleMapper.insert(buildRole("ADMIN"));
        sysRoleMapper.insert(buildRole("TEACHER"));
        sysRoleMapper.insert(buildRole("STUDENT"));

        List<SysRole> roles = sysRoleMapper.selectList(null);
        assertThat(roles).hasSize(3);
        assertThat(roles).extracting(SysRole::getRoleName)
                .containsExactlyInAnyOrder("ADMIN", "TEACHER", "STUDENT");
    }

    @Test
    @DisplayName("按ID查询角色")
    void testSelectById() {
        SysRole role = buildRole("TEACHER");
        sysRoleMapper.insert(role);

        SysRole dbRole = sysRoleMapper.selectById(role.getId());
        assertThat(dbRole).isNotNull();
        assertThat(dbRole.getRoleName()).isEqualTo("TEACHER");
    }

    @Test
    @DisplayName("按角色名称查询")
    void testSelectByRoleName() {
        sysRoleMapper.insert(buildRole("ADMIN"));
        sysRoleMapper.insert(buildRole("STUDENT"));

        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysRole::getRoleName, "STUDENT");
        SysRole studentRole = sysRoleMapper.selectOne(wrapper);

        assertThat(studentRole).isNotNull();
        assertThat(studentRole.getRoleName()).isEqualTo("STUDENT");
    }

    @Test
    @DisplayName("查询所有角色列表")
    void testSelectList() {
        sysRoleMapper.insert(buildRole("ADMIN"));
        sysRoleMapper.insert(buildRole("TEACHER"));

        List<SysRole> roles = sysRoleMapper.selectList(null);
        assertThat(roles).hasSize(2);
    }

    @Test
    @DisplayName("查询不存在的ID返回null")
    void testSelectByIdNotFound() {
        SysRole role = sysRoleMapper.selectById(99999);
        assertThat(role).isNull();
    }

    @Test
    @DisplayName("更新角色名称")
    void testUpdate() {
        SysRole role = buildRole("TEACHER");
        sysRoleMapper.insert(role);

        role.setRoleName("TEACHER_V2");
        int rows = sysRoleMapper.updateById(role);

        assertThat(rows).isEqualTo(1);

        SysRole updated = sysRoleMapper.selectById(role.getId());
        assertThat(updated.getRoleName()).isEqualTo("TEACHER_V2");
    }

    @Test
    @DisplayName("更新不存在的角色返回0")
    void testUpdateNonExistent() {
        SysRole ghost = new SysRole();
        ghost.setId(99999);
        ghost.setRoleName("GHOST");
        int rows = sysRoleMapper.updateById(ghost);
        assertThat(rows).isEqualTo(0);
    }

    @Test
    @DisplayName("按ID删除角色")
    void testDeleteById() {
        SysRole role = buildRole("ADMIN");
        sysRoleMapper.insert(role);

        int rows = sysRoleMapper.deleteById(role.getId());
        assertThat(rows).isEqualTo(1);
        assertThat(sysRoleMapper.selectById(role.getId())).isNull();
    }

    @Test
    @DisplayName("按角色名称条件删除")
    void testDeleteByRoleName() {
        sysRoleMapper.insert(buildRole("TEACHER"));

        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysRole::getRoleName, "TEACHER");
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

    private static SysRole buildRole(String roleName) {
        SysRole role = new SysRole();
        role.setRoleName(roleName);
        return role;
    }
}
