package com.example.teamdining.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;

/**
 * Web 配置类
 * 用于配置静态资源处理和前端路由回退
 * 
 * 当前端部署到 Spring Boot 时，需要将所有非 API 请求回退到 index.html
 * 以支持 React Router 等前端路由
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    
    /**
     * 配置静态资源处理器
     * 支持前端单页应用（SPA）的路由回退
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        Resource requestedResource = location.createRelative(resourcePath);
                        
                        // 如果请求的是 API 路径，不处理（由 Controller 处理）
                        if (resourcePath.startsWith("api/")) {
                            return null;
                        }
                        
                        // 如果资源存在且可读，返回资源
                        if (requestedResource.exists() && requestedResource.isReadable()) {
                            return requestedResource;
                        }
                        
                        // 否则返回 index.html（支持前端路由）
                        return new ClassPathResource("/static/index.html");
                    }
                });
    }
}

