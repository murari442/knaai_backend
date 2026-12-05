package com.knaai.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**", "/h2-console/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/users").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/salons").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/salons", "/api/salons/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/salons/*/services").hasRole("SALON")
                .requestMatchers(HttpMethod.PUT, "/api/salons/*/services/*").hasRole("SALON")
                .requestMatchers(HttpMethod.PUT, "/api/salons/*/availability").hasRole("SALON")
                .requestMatchers(HttpMethod.PUT, "/api/salons/*/chairs").hasRole("SALON")
                .requestMatchers(HttpMethod.POST, "/api/bookings/*/complete").hasRole("SALON")
                .requestMatchers("/api/bookings/salons/**").hasRole("SALON")
                .requestMatchers("/api/bookings/**").hasRole("USER")
                .requestMatchers("/api/users/**").hasRole("USER")
                .anyRequest().authenticated())
            .headers(headers -> headers.frameOptions(frame -> frame.disable()))
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
