package com.cupk.module.auth.service;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.common.infrastructure.UserStatus;
import com.cupk.common.module.EmailClient;
import com.cupk.common.module.EmailVerifyCodeManager;
import com.cupk.module.auth.captcha.CaptchaManager;
import com.cupk.module.auth.dto.TeacherLoginRequest;
import com.cupk.module.auth.dto.CurrentUserResponse;
import com.cupk.module.auth.dto.EmailRequest;
import com.cupk.module.auth.dto.EmailResponse;
import com.cupk.module.auth.dto.LoginResponse;
import com.cupk.module.auth.dto.LoginUserInfoDTO;
import com.cupk.module.auth.dto.PermissionsResponse;
import com.cupk.module.auth.dto.RoleInfoDTO;
import com.cupk.module.auth.dto.StudentLoginRequest;
import com.cupk.module.auth.dto.StudentRegisterRequest;
import com.cupk.module.auth.dto.StudentRegisterResponse;
import com.cupk.module.auth.dto.TeacherRegisterRequest;
import com.cupk.module.auth.dto.TeacherRegisterResponse;
import com.cupk.module.auth.dto.TokenRefreshResponse;
import com.cupk.module.auth.enums.EmailVerifyPurpose;
import com.cupk.module.role.entity.SysRole;
import com.cupk.module.role.service.RoleService;
import com.cupk.module.user.entity.User;
import com.cupk.module.user.service.UserService;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.CurrentUserInfoHolder;
import com.cupk.security.JwtTokenService;
import io.jsonwebtoken.JwtException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class AuthService {

    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final EmailClient emailClient;
    private final EmailVerifyCodeManager emailVerifyCodeManager;
    private final CaptchaManager captchaManager;
    private final UserService userService;
    private final RoleService roleService;
    private final JwtTokenService jwtTokenService;
    private final PasswordEncoder passwordEncoder;
    private final AuthPermissionProvider authPermissionProvider;

    public AuthService(EmailClient emailClient,
                       EmailVerifyCodeManager emailVerifyCodeManager,
                       CaptchaManager captchaManager,
                       UserService userService,
                       RoleService roleService,
                       JwtTokenService jwtTokenService,
                       PasswordEncoder passwordEncoder,
                       AuthPermissionProvider authPermissionProvider) {
        this.emailClient = emailClient;
        this.emailVerifyCodeManager = emailVerifyCodeManager;
        this.captchaManager = captchaManager;
        this.userService = userService;
        this.roleService = roleService;
        this.jwtTokenService = jwtTokenService;
        this.passwordEncoder = passwordEncoder;
        this.authPermissionProvider = authPermissionProvider;
    }

    public EmailResponse generateAndStoreCode(EmailRequest emailRequest) {
        if (isRegistrationPurpose(emailRequest.getPurpose())
                && userService.existsByEmail(emailRequest.getEmail())) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_REGISTERED);
        }
        String code = emailVerifyCodeManager.createCode(emailRequest.getEmail(), emailRequest.getPurpose());
        emailClient.sendEmail(code, emailRequest);
        EmailResponse emailResponse = new EmailResponse();
        emailResponse.setEmail(emailRequest.getEmail());
        emailResponse.setExpireMinutes(emailVerifyCodeManager.getExpireMinutes());
        emailResponse.setRetryAfterSeconds(emailVerifyCodeManager.getRetryAfterSeconds());
        return emailResponse;
    }

    @Transactional
    public StudentRegisterResponse registerStudent(StudentRegisterRequest request) {
        String email = request.getEmail();
        if (userService.existsByEmail(email)) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_REGISTERED);
        }
        emailVerifyCodeManager.verifyAndRemove(email, EmailVerifyPurpose.REGISTER, request.getVerifyCode());

        User user = new User();
        user.setUsername(email);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setMajor(request.getMajor());
        user.setStatus(UserStatus.ENABLED.getCode());
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userService.save(user);
        roleService.assignRole(user.getId(), RoleService.ROLE_STUDENT_ID);

        return new StudentRegisterResponse(user.getId(), user.getUsername(), user.getRealName());
    }

    @Transactional
    public TeacherRegisterResponse registerTeacher(TeacherRegisterRequest request) {
        String email = request.getEmail();
        if (userService.existsByEmail(email)) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_REGISTERED);
        }
        emailVerifyCodeManager.verifyAndRemove(email, EmailVerifyPurpose.TEACHER_REGISTER, request.getVerifyCode());

        User user = new User();
        user.setUsername(email);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setSubject(request.getSubject());
        user.setStatus(UserStatus.ENABLED.getCode());
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userService.save(user);
        roleService.assignRole(user.getId(), RoleService.ROLE_TEACHER_ID);

        return new TeacherRegisterResponse(user.getId(), user.getUsername(), user.getRealName());
    }

    public LoginResponse studentLogin(StudentLoginRequest request) {
        validateCaptcha(request.getCaptchaKey(), request.getCaptchaCode());
        User user = userService.findByAccount(request.getAccount());
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        SysRole role = roleService.getRoleByUserId(user.getId());
        if (role == null || !RoleService.isStudent(role.getRoleName())) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return buildLoginResponse(user, role);
    }

    public LoginResponse teacherLogin(TeacherLoginRequest request) {
        validateCaptcha(request.getCaptchaKey(), request.getCaptchaCode());
        User user = userService.findByAccount(request.getAccount());
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        SysRole role = roleService.getRoleByUserId(user.getId());
        if (role == null || !RoleService.isTeacher(role.getRoleName())) {
            throw new BusinessException(ErrorCode.STUDENT_NO_TEACHER_ACCESS);
        }
        return buildLoginResponse(user, role);
    }

    public CurrentUserResponse getCurrentUser() {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        User user = userService.getById(currentUser.getUserId());
        ensureAccountEnabledForSession(user);

        SysRole role = roleService.getRoleByUserId(user.getId());
        RoleInfoDTO roleInfo = role == null
                ? null
                : new RoleInfoDTO(role.getRoleName(), RoleService.getRoleDisplayName(role.getRoleName()));

        CurrentUserResponse response = new CurrentUserResponse();
        response.setUserId(user.getId());
        response.setUsername(user.getUsername());
        response.setRealName(user.getRealName());
        response.setEmail(user.getEmail());
        response.setPhone(user.getPhone());
        response.setMajor(user.getMajor());
        response.setSubject(user.getSubject());
        response.setAvatarUrl(user.getAvatarUrl());
        response.setStatus(user.getStatus());
        response.setStatusName(UserStatus.labelOf(user.getStatus()));
        response.setRoles(roleInfo == null ? null : java.util.List.of(roleInfo));
        response.setClassInfo(null);
        response.setLastLoginTime(formatDateTime(user.getLastLoginTime()));
        return response;
    }

    public void logout() {
        // JWT 无状态认证，服务端不维护 Token 黑名单
    }

    public TokenRefreshResponse refreshToken(String refreshToken) {
        try {
            CurrentUserInfo tokenUser = jwtTokenService.parseRefreshToken(refreshToken);
            User user = userService.getById(tokenUser.getUserId());
            ensureAccountEnabledForSession(user);

            SysRole role = roleService.getRoleByUserId(user.getId());
            if (role == null) {
                throw new BusinessException(ErrorCode.UNAUTHORIZED);
            }
            CurrentUserInfo currentUserInfo = toCurrentUserInfo(user, role);
            return new TokenRefreshResponse(
                    jwtTokenService.createAccessToken(currentUserInfo),
                    jwtTokenService.createRefreshToken(currentUserInfo),
                    "Bearer",
                    jwtTokenService.getAccessTokenExpiresInSeconds()
            );
        } catch (JwtException ex) {
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED);
        }
    }

    public PermissionsResponse getPermissions() {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        User user = userService.getById(currentUser.getUserId());
        ensureAccountEnabledForSession(user);

        SysRole role = roleService.getRoleByUserId(user.getId());
        if (role == null) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return authPermissionProvider.buildPermissions(user.getId(), role.getRoleName());
    }

    private LoginResponse buildLoginResponse(User user, SysRole role) {
        ensureAccountEnabled(user);
        userService.updateLastLoginTime(user.getId());

        CurrentUserInfo currentUserInfo = toCurrentUserInfo(user, role);
        RoleInfoDTO roleInfo = new RoleInfoDTO(role.getRoleName(), RoleService.getRoleDisplayName(role.getRoleName()));
        LoginUserInfoDTO userInfo = new LoginUserInfoDTO(
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                user.getAvatarUrl(),
                java.util.List.of(roleInfo),
                null,
                null
        );
        return new LoginResponse(
                jwtTokenService.createAccessToken(currentUserInfo),
                jwtTokenService.createRefreshToken(currentUserInfo),
                "Bearer",
                jwtTokenService.getAccessTokenExpiresInSeconds(),
                userInfo
        );
    }

    private CurrentUserInfo toCurrentUserInfo(User user, SysRole role) {
        return new CurrentUserInfo(user.getId(), user.getUsername(), user.getRealName(), role.getId(), role.getRoleName());
    }

    private void ensureAccountEnabled(User user) {
        if (user.getStatus() == null || user.getStatus() != UserStatus.ENABLED.getCode()) {
            throw new BusinessException(ErrorCode.ACCOUNT_DISABLED);
        }
    }

    private void ensureAccountEnabledForSession(User user) {
        if (user.getStatus() == null || user.getStatus() != UserStatus.ENABLED.getCode()) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
    }

    private String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.format(DATETIME_FORMATTER);
    }

    private void validateCaptcha(String key, String code) {
        if (!captchaManager.verify(key, code)) {
            throw new BusinessException(ErrorCode.CAPTCHA_INVALID);
        }
    }

    private static boolean isRegistrationPurpose(EmailVerifyPurpose purpose) {
        return purpose == EmailVerifyPurpose.REGISTER || purpose == EmailVerifyPurpose.TEACHER_REGISTER;
    }
}
