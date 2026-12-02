
package com.team4.procurement.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import jakarta.servlet.http.HttpServletResponse;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            .csrf(csrf -> csrf.disable())

            .authorizeHttpRequests(auth -> auth

                // Public signup
                .requestMatchers(HttpMethod.POST, "/api/auth/signup")
                    .permitAll()

                // Logged-in user profile
                .requestMatchers(HttpMethod.GET, "/api/users/me")
                    .authenticated()

                // User management: Admin only
                .requestMatchers("/api/users/**")
                    .hasRole("ADMIN")

                // Create purchase requests
                .requestMatchers(HttpMethod.POST, "/api/requests/**")
                    .hasAnyRole("EMPLOYEE", "DEPARTMENT_MANAGER")

                // View purchase requests
                .requestMatchers(HttpMethod.GET, "/api/requests/**")
                    .authenticated()

                // Update purchase requests
                .requestMatchers(HttpMethod.PUT, "/api/requests/**")
                    .hasAnyRole("EMPLOYEE", "DEPARTMENT_MANAGER", "ADMIN")

                // Request status updates
                .requestMatchers(HttpMethod.PATCH, "/api/requests/**")
                    .hasAnyRole(
                        "DEPARTMENT_MANAGER",
                        "PROCUREMENT_MANAGER",
                        "ADMIN"
                    )

                // View suppliers
                .requestMatchers(HttpMethod.GET, "/api/suppliers/**")
                    .hasAnyRole("PROCUREMENT_MANAGER", "ADMIN")

                // Manage suppliers
                .requestMatchers("/api/suppliers/**")
                    .hasAnyRole("PROCUREMENT_MANAGER", "ADMIN")

                // View approval history
                .requestMatchers(HttpMethod.GET, "/api/approvals/**")
                    .authenticated()

                // Submit approval decisions
                .requestMatchers(HttpMethod.POST, "/api/approvals/**")
                    .hasAnyRole(
                        "DEPARTMENT_MANAGER",
                        "PROCUREMENT_MANAGER"
                    )

                .anyRequest().authenticated()
            )

            .httpBasic(httpBasic -> httpBasic
                .authenticationEntryPoint((request, response, authException) ->
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED)
                )
            );

        return http.build();
    }
}
