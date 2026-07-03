package com.cupk.module.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.common.BusinessException;
import com.cupk.common.ErrorCode;
import com.cupk.module.auth.dto.LoginDTO;
import com.cupk.module.auth.dto.TokenDTO;
import com.cupk.module.role.entity.SysRole;
import com.cupk.module.role.entity.UserRole;
import com.cupk.module.role.mapper.SysRoleMapper;
import com.cupk.module.role.mapper.UserRoleMapper;
import com.cupk.module.user.entity.User;
import com.cupk.module.user.mapper.UserMapper;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.JwtTokenService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 认证业务服务
 *
 * @author edu-star
 * @since 1.0
 */
@Service
public class AuthService {

    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final SysRoleMapper sysRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public AuthService(UserMapper userMapper,
                       UserRoleMapper userRoleMapper,
                       SysRoleMapper sysRoleMapper,
                       PasswordEncoder passwordEncoder,
                       JwtTokenService jwtTokenService) {
        this.userMapper = userMapper;
        this.userRoleMapper = userRoleMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    /**
     * 用户登录：校验凭证并颁发 Token
     */
    public TokenDTO login(LoginDTO dto) {
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>()
                        .eq(User::getUsername, dto.getUsername()));
        if (user == null) {
            throw new BusinessException(ErrorCode.BAD_CREDENTIALS);
        }

        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(ErrorCode.ACCOUNT_DISABLED);
        }

        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.BAD_CREDENTIALS);
        }

        CurrentUserInfo currentUserInfo = buildCurrentUserInfo(user);
        String accessToken = jwtTokenService.createToken(currentUserInfo);
        String refreshToken = jwtTokenService.createRefreshToken(currentUserInfo);

        return new TokenDTO(accessToken, refreshToken);
    }

    /**
     * 刷新 Token
     */
    public TokenDTO refresh(String refreshToken) {
        try {
            CurrentUserInfo currentUserInfo = jwtTokenService.parseRefreshToken(refreshToken);
            String accessToken = jwtTokenService.createToken(currentUserInfo);
            String newRefreshToken = jwtTokenService.createRefreshToken(currentUserInfo);
            return new TokenDTO(accessToken, newRefreshToken);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED, "刷新令牌无效或已过期");
        }
    }

    /**
     * 根据用户构建 CurrentUserInfo（含角色信息）
     */
    private CurrentUserInfo buildCurrentUserInfo(User user) {
        UserRole userRole = userRoleMapper.selectOne(
                new LambdaQueryWrapper<UserRole>()
                        .eq(UserRole::getUserId, user.getId()));
        SysRole role = null;
        String roleName = null;
        if (userRole != null) {
            role = sysRoleMapper.selectById(userRole.getRoleId());
            roleName = role != null ? role.getRoleName() : null;
        }
        return new CurrentUserInfo(
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                role != null ? role.getId() : null,
                roleName
        );
    }
}
