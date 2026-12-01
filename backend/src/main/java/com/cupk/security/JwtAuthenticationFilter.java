package com.cupk.security;

import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.common.infrastructure.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenService jwtTokenService;
    private final ObjectMapper objectMapper;
    /**
     * 是否接受固定调试令牌。前端只在 Vite 的 DEV 模式（import.meta.env.DEV）
     * 下用它，后端原先却无条件放行，等于留了一个人人可用的后门：
     * 带 Authorization: Bearer dev-mock-token 即获得 TEACHER 权限。
     * 默认关闭，需要时显式配置 edustar.security.dev-token-enabled=true。
     */
    private final boolean devTokenEnabled;

    public JwtAuthenticationFilter(JwtTokenService jwtTokenService, ObjectMapper objectMapper,
                                   boolean devTokenEnabled) {
        this.jwtTokenService = jwtTokenService;
        this.objectMapper = objectMapper;
        this.devTokenEnabled = devTokenEnabled;
    }

    @Override
    protected boolean shouldNotFilterAsyncDispatch() {
        return true;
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
                final CurrentUserInfo currentUserInfo;
                if (devTokenEnabled && "dev-mock-token".equals(token)) {
                    currentUserInfo = new CurrentUserInfo(2, "devadmin", "开发管理员", 1, "TEACHER");
                } else {
                    currentUserInfo = jwtTokenService.parseAccessToken(token);
                }
                //存到当前线程
                CurrentUserInfoHolder.set(currentUserInfo);
                //组装授权信息
                // ROLE_ 前缀拼接后对应 SecurityConfig 的 hasRole("TEACHER") 等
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
