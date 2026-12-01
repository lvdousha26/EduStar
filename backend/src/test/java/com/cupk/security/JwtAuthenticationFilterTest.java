package com.cupk.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 调试令牌必须受配置控制：前端只在 Vite DEV 模式下用它，后端若无条件放行，
 * 任何人带 Authorization: Bearer dev-mock-token 就是 TEACHER。
 */
class JwtAuthenticationFilterTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private MockHttpServletResponse run(boolean devTokenEnabled) throws Exception {
        JwtTokenService tokenService = mock(JwtTokenService.class);
        // 一个真实的 JWT 解析器不会接受这个字符串
        when(tokenService.parseAccessToken("dev-mock-token")).thenThrow(new JwtException("invalid token"));

        JwtAuthenticationFilter filter =
                new JwtAuthenticationFilter(tokenService, objectMapper, devTokenEnabled);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer dev-mock-token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }

    @Test
    @DisplayName("调试令牌默认被拒绝")
    void devTokenRejectedByDefault() throws Exception {
        MockHttpServletResponse response = run(false);
        assertEquals(401, response.getStatus());
        // 身份不会残留到后续请求
        assertNull(CurrentUserInfoHolder.optional().orElse(null));
    }

    @Test
    @DisplayName("显式开启后调试令牌才会被接受")
    void devTokenAcceptedWhenEnabled() throws Exception {
        MockHttpServletResponse response = run(true);
        assertEquals(200, response.getStatus());
    }
}
