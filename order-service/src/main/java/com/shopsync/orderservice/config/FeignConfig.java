package com.shopsync.orderservice.config;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Configuration
public class FeignConfig {

    @Bean
    public RequestInterceptor requestInterceptor() {
        return new RequestInterceptor() {
            @Override
            public void apply(RequestTemplate template) {
                ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
                if (attributes != null) {
                    HttpServletRequest request = attributes.getRequest();
                    String username = request.getHeader("X-User-Name");
                    String roles = request.getHeader("X-User-Roles");

                    if (username != null) {
                        template.header("X-User-Name", username);
                    }
                    if (roles != null) {
                        template.header("X-User-Roles", roles);
                    }
                    System.out.println("🔄 Feign Interceptor: Forwarded headers downstream: User=" + username + ", Roles=" + roles);
                }
            }
        };
    }
}
