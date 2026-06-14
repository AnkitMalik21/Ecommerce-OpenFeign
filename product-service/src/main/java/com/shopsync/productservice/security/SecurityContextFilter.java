package com.shopsync.productservice.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

@Component
public class SecurityContextFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String username = request.getHeader("X-User-Name");
        String userRole = request.getHeader("X-User-Roles");

        System.out.println("🔍 Product Service Filter: URI=" + request.getRequestURI() + ", Method=" + request.getMethod() + ", User=" + username + ", Role=" + userRole);

        if (username != null && userRole != null) {
            String formattedRole = userRole.toUpperCase();
            if (!formattedRole.startsWith("ROLE_")) {
                formattedRole = "ROLE_" + formattedRole;
            }

            SimpleGrantedAuthority authority = new SimpleGrantedAuthority(formattedRole);
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    username,
                    null,
                    Collections.singletonList(authority)
            );

            SecurityContextHolder.getContext().setAuthentication(authentication);
            System.out.println("✅ SecurityContext populated: User=" + username + ", Role=" + formattedRole);
        }

        filterChain.doFilter(request, response);
    }
}
