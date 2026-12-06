package com.mybudget.server.config;

import com.mybudget.server.filter.RelateLimitFilter;
import com.mybudget.server.services.admin.UserWriteQuota;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import com.mybudget.server.filter.IdempotencyFilter;
import com.mybudget.server.filter.UserWriteLimitFilter;
import com.mybudget.server.services.IdempotencyStore;
import com.mybudget.server.filter.JwtAuthenticationFilter;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final UserWriteQuota userWriteQuota;
    private final IdempotencyStore idempotencyStore;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter, UserWriteQuota userWriteQuota,
                          IdempotencyStore idempotencyStore) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.userWriteQuota = userWriteQuota;
        this.idempotencyStore = idempotencyStore;
    }
    // add jwt filter before standard filter
    // create AuthenticationManager which is the "boss" of the authentication process
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    // main config for security filter and rules
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/mongo/**").hasRole("ADMIN")
                        .requestMatchers("/api/user/**").hasRole("USER")
                        .requestMatchers("/api/auth/**", "/api/healthy/**").permitAll()
                        .anyRequest().authenticated()
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                // after the JWT filter, so the signed-in user is known
                .addFilterBefore(new RelateLimitFilter(), UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                // after the JWT filter, so the signed-in user is known
                .addFilterAfter(new UserWriteLimitFilter(userWriteQuota::perDay), UsernamePasswordAuthenticationFilter.class)
                // after the write limits: a request sent again from the offline queue is answered once
                .addFilterAfter(new IdempotencyFilter(idempotencyStore), UserWriteLimitFilter.class);
        return http.build();
    }

@Value("${app.frontend.url:http://192.168.0.*:5173}")
private String frontendUrl;
    // cors config
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // only allow request from our future react client
        configuration.setAllowedOriginPatterns(List.of(
                frontendUrl
        ));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);
        configuration.setExposedHeaders(List.of("Set-Cookie"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}