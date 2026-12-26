package com.coffeechain.security;

import com.coffeechain.middleware.JwtAuthFilter;
import com.coffeechain.middleware.JwtService;
import com.coffeechain.models.enums.RoleName;
import com.coffeechain.module.user.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final String OWNER = RoleName.OWNER.name();
    private static final String MANAGER = RoleName.MANAGER.name();
    private static final String STAFF = RoleName.STAFF.name();

    // Các tài nguyên chỉ OWNER được tạo, sửa, xóa
    private static final String[] OWNER_WRITE_PATHS = {
            "/api/branches/**", "/api/products/**", "/api/categories/**", "/api/option-groups/**",
            "/api/membership-tiers/**"
    };

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, JwtService jwtService, UserRepository userRepository,
                                    SecurityErrorHandlers errorHandlers) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Thứ tự quan trọng: quy tắc khớp đầu tiên sẽ được áp dụng
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/error", "/actuator/health", "/uploads/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/zalo-login", "/api/auth/login").permitAll()

                        // Khách xem chi nhánh, thực đơn, danh mục không cần đăng nhập
                        .requestMatchers(HttpMethod.GET, "/api/branches/**", "/api/products/**",
                                "/api/categories/**", "/api/option-groups/**", "/api/membership-tiers/**").permitAll()

                        .requestMatchers(HttpMethod.POST, "/api/branches/search", "/api/products/search",
                                "/api/categories/search", "/api/option-groups/search").permitAll()
                        // Mở quyền swagger
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        // Sửa món trong thực đơn chi nhánh: nhân viên trở lên
                        // (controller kiểm tra thêm đúng chi nhánh của mình)
                        .requestMatchers(HttpMethod.PUT, "/api/branches/*/products/*")
                        .hasAnyRole(OWNER, MANAGER, STAFF)

                        // Hồ sơ cá nhân: mọi người đã đăng nhập
                        .requestMatchers("/api/users/me").authenticated()

                        // Quản lý người dùng và vai trò: OWNER và MANAGER
                        .requestMatchers("/api/users/**", "/api/roles/**").hasAnyRole(OWNER, MANAGER)

                        // Tạo, sửa, xóa chi nhánh, sản phẩm, danh mục, nhóm tùy chọn: chỉ OWNER
                        .requestMatchers(HttpMethod.POST, OWNER_WRITE_PATHS).hasRole(OWNER)
                        .requestMatchers(HttpMethod.PUT, OWNER_WRITE_PATHS).hasRole(OWNER)
                        .requestMatchers(HttpMethod.PATCH, OWNER_WRITE_PATHS).hasRole(OWNER)
                        .requestMatchers(HttpMethod.DELETE, OWNER_WRITE_PATHS).hasRole(OWNER)
                        .requestMatchers(HttpMethod.POST, "/api/payments/zalo/callback").permitAll()
                        .requestMatchers("/error", "/actuator/health", "/uploads/**").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(errorHandlers)
                        .accessDeniedHandler(errorHandlers))
                .addFilterBefore(new JwtAuthFilter(jwtService, userRepository),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:*}") List<String> origins) {
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOriginPatterns(origins);
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        c.setAllowedHeaders(List.of("*"));
        c.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", c);
        return source;
    }
}