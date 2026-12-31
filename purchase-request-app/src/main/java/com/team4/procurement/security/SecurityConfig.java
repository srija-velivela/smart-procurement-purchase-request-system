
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

        http.csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth

                .requestMatchers(HttpMethod.POST,
                        "/api/auth/signup",
                        "/api/auth/supplier-signup").permitAll()

                .requestMatchers(HttpMethod.GET,
                        "/api/users/me").authenticated()

                .requestMatchers("/api/supplier-portal/**").hasRole("SUPPLIER")

                .requestMatchers("/api/users/**").hasRole("ADMIN")

                .requestMatchers(HttpMethod.GET,
                        "/api/suppliers/applications").hasRole("ADMIN")

                .requestMatchers(HttpMethod.PATCH,
                        "/api/suppliers/*/verification").hasRole("ADMIN")

                .requestMatchers(HttpMethod.POST,
                        "/api/requests/*/supplier-assignments/**")
                        .hasRole("PROCUREMENT_MANAGER")

                .requestMatchers(HttpMethod.GET,
                        "/api/requests/*/supplier-assignments/**")
                        .authenticated()

                .requestMatchers(HttpMethod.POST,
                        "/api/purchase-orders/*/payment/initiate")
                        .hasRole("PROCUREMENT_MANAGER")

                .requestMatchers(HttpMethod.POST,
                        "/api/purchase-orders/*/payment/confirm")
                        .hasRole("SUPPLIER")

                .requestMatchers(HttpMethod.POST,
                        "/api/purchase-orders/**")
                        .hasRole("PROCUREMENT_MANAGER")

                .requestMatchers(HttpMethod.PATCH,
                        "/api/purchase-orders/**").authenticated()

                .requestMatchers(HttpMethod.GET,
                        "/api/purchase-orders/**").authenticated()

                .requestMatchers(HttpMethod.POST,
                        "/api/requests/**")
                        .hasAnyRole("EMPLOYEE", "DEPARTMENT_MANAGER")

                .requestMatchers(HttpMethod.GET,
                        "/api/requests/**").authenticated()

                .requestMatchers(HttpMethod.PUT,
                        "/api/requests/**")
                        .hasAnyRole("EMPLOYEE", "DEPARTMENT_MANAGER")

                .requestMatchers(HttpMethod.PATCH,
                        "/api/requests/**")
                        .hasAnyRole("DEPARTMENT_MANAGER", "PROCUREMENT_MANAGER")

                .requestMatchers(HttpMethod.GET,
                        "/api/suppliers/**")
                        .hasAnyRole("PROCUREMENT_MANAGER", "ADMIN")

                .requestMatchers("/api/suppliers/**").hasRole("ADMIN")

                .requestMatchers(HttpMethod.GET,
                        "/api/approvals/**").authenticated()

                .requestMatchers(HttpMethod.POST,
                        "/api/approvals/**")
                        .hasAnyRole("DEPARTMENT_MANAGER", "PROCUREMENT_MANAGER")

                .requestMatchers(HttpMethod.GET,
                        "/api/support-queries/**").authenticated()

                .requestMatchers(HttpMethod.POST,
                        "/api/support-queries/**").authenticated()

                .requestMatchers(HttpMethod.PUT,
                        "/api/support-queries/**").hasRole("ADMIN")

                .requestMatchers("/api/analytics/**")
                        .hasAnyRole("ADMIN", "PROCUREMENT_MANAGER", "DEPARTMENT_MANAGER")

                .requestMatchers(HttpMethod.GET, "/api/supplier-reviews/performance", "/api/supplier-reviews")
                        .hasAnyRole("ADMIN", "PROCUREMENT_MANAGER")
                .requestMatchers("/api/supplier-reviews/**").authenticated()

                .requestMatchers(HttpMethod.GET, "/api/budget").hasAnyRole("ADMIN", "PROCUREMENT_MANAGER")
                .requestMatchers(HttpMethod.PUT, "/api/budget").hasRole("ADMIN")

                .requestMatchers("/api/notifications/**").authenticated()

                .anyRequest().authenticated()
            )
            .httpBasic(httpBasic -> httpBasic.authenticationEntryPoint(
                (request, response, ex) ->
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED)
            ));

        return http.build();
    }
}
