package com.selfproject.gateway.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.selfproject.gateway.interceptor.JwtInterceptor;
import com.selfproject.gateway.interceptor.RateLimitInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 统一配置类
 * 职责：RestTemplate Bean + 拦截器注册
 */
@Configuration
public class AppConfig implements WebMvcConfigurer {

    @Autowired
    private JwtInterceptor jwtInterceptor;

    @Autowired
    private RateLimitInterceptor rateLimitInterceptor;

    @Value("${python.rag.connect-timeout:5000}")
    private int connectTimeout;

    @Value("${python.rag.read-timeout:60000}")
    private int readTimeout;

    /**
     * RestTemplate — 用于调用 Python RAG 后端
     * 超时从 application.yml 读取，不再硬编码
     */
    @Bean
    public RestTemplate restTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        factory.setBufferRequestBody(false);
        return new RestTemplate(factory);
    }

    /**
     * ObjectMapper — Spring Boot 自动配置已有，显式声明便于注入
     */
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }

    /**
     * 注册拦截器
     * JwtInterceptor（order=1）先执行（设置 username）→ RateLimitInterceptor（order=2）读 username 做限流
     * /api/auth/** 放行（登录不需要 token）
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/api/search/**")
                .excludePathPatterns("/api/auth/**")
                .order(1);

        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns("/api/search/**")
                .order(2);
    }
}
