package com.cupk.security;

import com.cupk.common.ErrorCode;
import com.cupk.common.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Configuration
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenService jwtTokenService;
    private final ObjectMapper objectMapper;

    public JwtAuthenticationFilter(JwtTokenService jwtTokenService, ObjectMapper objectMapper) {
        this.jwtTokenService = jwtTokenService;
        this.objectMapper = objectMapper;
    }

    //对请求进行筛选
    @Override
    protected void doFilterInternal(
            //带信息的请求
            @NonNull HttpServletRequest request,
            //空的响应（作为参数传入即可在本方法内更改响应内容）
            @NonNull HttpServletResponse response,
            //职责链（请求需要经过多个检查环节，此处是其中一环）
            @NonNull FilterChain filterChain)
            throws ServletException, IOException {
        try {
            //从请求头找到JWT Token
            String token = resolveToken(request);
            //如果JWT存在，就试着解析JWT，并且给当前请求授权
            if (token != null) {
                //解析并转成可读的用户认证信息
                CurrentUserInfo currentUserInfo = jwtTokenService.toCurrentUserInfo(jwtTokenService.parse(token));
                //存到当前线程
                CurrentUserInfoHolder.set(currentUserInfo);
                //组装授权信息
                //ROLE_前缀拼接可以让SecurityConfig识别到身份信息，如ROLE_ADMIN
                //即此处的ROLE_ADMIN对应SecurityConfig的hasRole("ADMIN")
                String roleName = currentUserInfo.getRoleName();
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        currentUserInfo,
                        null,
                        roleName == null
                                ? List.of()
                                : List.of(new SimpleGrantedAuthority("ROLE_" + roleName))
                );
                //上交授权信息
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
            // TODO: 测试用，上线前删除 —— 为 /api/ai/** 注入测试用户
            if (token == null && request.getRequestURI().startsWith("/api/ai/")) {
                CurrentUserInfo mockUser = new CurrentUserInfo(1, "test", "测试学生", 1, "STUDENT");
                CurrentUserInfoHolder.set(mockUser);
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(mockUser, null,
                                List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))));
            }
            //放行
            //此处会进入下一个检查环节（SpringBoot内部），最终到达Controller
            filterChain.doFilter(request, response);
        } catch (
                //JWT Token解析失败（身份不合法）
                JwtException |
                //参数不合规
                IllegalArgumentException ex) {
            //设置请求状态为JWT不合法
            ErrorCode errorCode = ErrorCode.UNAUTHORIZED;
            //如果只是JWT过期了
            if (ex instanceof ExpiredJwtException) {
                errorCode = ErrorCode.TOKEN_EXPIRED;
            }
            //设置响应数据
            //响应头
            response.setStatus(errorCode.getCode());
            //内容和编码
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            //错误信息
            response.getWriter().write(objectMapper.writeValueAsString(Result.error(errorCode)));
        } finally {
            CurrentUserInfoHolder.clear();
            SecurityContextHolder.clearContext();
        }
    }

    private String resolveToken(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            return authorization.substring(7);
        }
        return null;
    }
}
