package com.cupk;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.lang.annotation.*;

/**
 * Mapper 测试组合注解
 * <p>
 * 等价于同时标注：
 * <ul>
 *   <li>{@code @SpringBootTest} —— 加载完整 Spring 上下文</li>
 *   <li>{@code @ActiveProfiles("test")} —— 激活 test profile，自动禁用 Security</li>
 *   <li>{@code @Transactional} —— 测试结束后自动回滚，不污染数据库</li>
 * </ul>
 * <p>
 * 数据库连接等配置在 main/resources/application.yml 中统一管理，无需在此重复。
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest
@ActiveProfiles("test")
@Transactional
public @interface MapperTest {
}
