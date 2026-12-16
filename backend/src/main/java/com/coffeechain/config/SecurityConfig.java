package com.coffeechain.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

import java.nio.charset.StandardCharsets;

/**
 * CAU HINH TAM cho giai doan dev: cho phep moi request, de test API bang Postman.
 * Phai thay bang xac thuc JWT + phan quyen theo vai tro (NF08, NF09) khi lam F01.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http,
                                    @Qualifier("messageSource") MessageSource messages) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)          // API stateless, khong dung cookie phien
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, exception) -> {
                            response.setStatus(HttpStatus.UNAUTHORIZED.value());
                            response.setContentType("application/json");
                            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                            writeError(response, HttpStatus.UNAUTHORIZED,
                                    messages.getMessage("error.unauthorized", null,
                                            "Bạn chưa được xác thực hoặc phiên đăng nhập đã hết hạn",
                                            LocaleContextHolder.getLocale()));
                        })
                        .accessDeniedHandler((request, response, exception) -> {
                            response.setStatus(HttpStatus.FORBIDDEN.value());
                            response.setContentType("application/json");
                            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                            writeError(response, HttpStatus.FORBIDDEN,
                                    messages.getMessage("error.forbidden", null,
                                            "Bạn không có quyền thực hiện thao tác này",
                                            LocaleContextHolder.getLocale()));
                        }));
        return http.build();
    }

    private void writeError(HttpServletResponse response, HttpStatus status, String message)
            throws java.io.IOException {
        String escaped = message.replace("\\", "\\\\").replace("\"", "\\\"");
        response.getWriter().write("{\"status\":" + status.value()
                + ",\"success\":false,\"message\":\"" + escaped
                + "\",\"data\":null,\"errors\":null}");
    }
}
