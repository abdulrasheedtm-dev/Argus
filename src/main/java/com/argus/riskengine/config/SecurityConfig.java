package com.argus.riskengine.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String ADMIN = "ADMIN";
    private static final String RULE_MANAGER = "RULE_MANAGER";
    private static final String ANALYST = "ANALYST";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationFilter jwtAuthenticationFilter, ArgusAuthenticationEntryPoint argusAuthenticationEntryPoint, ArgusAccessDeniedHandler argusAccessDeniedHandler, CorsConfigurationSource corsConfigurationSource) {
        http.cors(cors -> cors.configurationSource(corsConfigurationSource))
            .csrf(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth.requestMatchers("/api/auth/v1/login")
                                               .permitAll()
                                               .requestMatchers("/api/auth/v1/refresh")
                                               .permitAll()
                                               .requestMatchers("/api/auth/v1/logout")
                                               .permitAll()
                                               .requestMatchers("/ws")
                                               .permitAll()
                                               .requestMatchers("/api/users/v1/**")
                                               .hasRole(ADMIN)
                                               .requestMatchers(HttpMethod.POST, "/api/rules/v1")
                                               .hasAnyRole(RULE_MANAGER, ADMIN)
                                               .requestMatchers(HttpMethod.PUT, "/api/rules/v1/**")
                                               .hasAnyRole(RULE_MANAGER, ADMIN)
                                               .requestMatchers(HttpMethod.PATCH, "/api/rules/v1/**")
                                               .hasAnyRole(RULE_MANAGER, ADMIN)
                                               .requestMatchers(HttpMethod.PATCH, "/api/alerts/v1/*/status")
                                               .hasAnyRole(ADMIN, ANALYST)
                                               .requestMatchers(HttpMethod.GET, "/api/alerts/v1/**")
                                               .hasAnyRole(ADMIN, ANALYST, RULE_MANAGER)
                                               .requestMatchers(HttpMethod.GET, "/api/rules/v1/**")
                                               .authenticated()
                                               .requestMatchers(HttpMethod.GET, "/api/cases/v1/**")
                                               .hasAnyRole(ADMIN, ANALYST, RULE_MANAGER)
                                               .requestMatchers("/api/cases/v1/**")
                                               .hasAnyRole(ADMIN, ANALYST)
                                               .requestMatchers(HttpMethod.GET, "/api/ground-truth/v1/**")
                                               .hasAnyRole(ADMIN, ANALYST, RULE_MANAGER)
                                               .requestMatchers(HttpMethod.POST, "/api/ground-truth/v1/**")
                                               .hasAnyRole(ADMIN, ANALYST)
                                               .requestMatchers(HttpMethod.POST, "/api/evaluation-runs/v1")
                                               .hasAnyRole(ADMIN, ANALYST)
                                               .requestMatchers(HttpMethod.GET, "/api/evaluation-runs/v1/**")
                                               .hasAnyRole(ADMIN, ANALYST, RULE_MANAGER)
                                               .requestMatchers("/api/simulator/v1/**")
                                               .hasAnyRole(ADMIN, ANALYST)
                                               .anyRequest()
                                               .authenticated())
            .exceptionHandling(exception -> exception.authenticationEntryPoint(argusAuthenticationEntryPoint)
                                                     .accessDeniedHandler(argusAccessDeniedHandler))
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter> disablingAuto(JwtAuthenticationFilter jwtFilter) {
        FilterRegistrationBean<JwtAuthenticationFilter> newBean = new FilterRegistrationBean<>(jwtFilter);
        newBean.setEnabled(false);
        return newBean;
    }
}
