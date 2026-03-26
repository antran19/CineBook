package com.cinebook.config;

import com.cinebook.service.CustomOAuth2UserService;
import com.cinebook.service.impl.CustomUserDetailsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final CustomOAuth2UserService oAuth2UserService;

    public SecurityConfig(CustomUserDetailsService userDetailsService,
                          CustomOAuth2UserService oAuth2UserService) {
        this.userDetailsService = userDetailsService;
        this.oAuth2UserService = oAuth2UserService;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/", "/home", "/movies/**", "/auth/**", "/cinemas/**",
                    "/css/**", "/js/**", "/images/**", "/uploads/**",
                    "/ws/**", "/api-docs/**", "/swagger-ui/**", "/error",
                    "/oauth2/**", "/login/oauth2/**",  // Google OAuth2 endpoints
                    "/chat/**"                          // Chat support
                ).permitAll()
                .requestMatchers("/admin/**").hasAuthority("ADMIN")
                .requestMatchers("/manager/**").hasAnyAuthority("ADMIN", "MANAGER")
                .requestMatchers("/staff/**").hasAnyAuthority("ADMIN", "MANAGER", "STAFF")
                .requestMatchers("/api/**").authenticated()
                .anyRequest().authenticated()
            )

            // Form Login thường
            .formLogin(form -> form
                .loginPage("/auth/login")
                .loginProcessingUrl("/auth/login")
                .successHandler((request, response, authentication) -> {
                    String role = authentication.getAuthorities().iterator().next().getAuthority();
                    switch (role) {
                        case "ADMIN": response.sendRedirect("/admin/dashboard"); break;
                        case "MANAGER": response.sendRedirect("/manager/dashboard"); break;
                        case "STAFF": response.sendRedirect("/staff/dashboard"); break;
                        default: response.sendRedirect("/"); break;
                    }
                })
                .failureUrl("/auth/login?error=true")
                .permitAll()
            )

            // Google OAuth2 Login
            .oauth2Login(oauth2 -> oauth2
                .loginPage("/auth/login")
                .userInfoEndpoint(userInfo -> userInfo
                    .userService(oAuth2UserService)
                )
                .successHandler((request, response, authentication) -> {
                    response.sendRedirect("/");
                })
                .failureUrl("/auth/login?error=true")
            )

            .logout(logout -> logout
                .logoutUrl("/auth/logout")
                .logoutSuccessUrl("/auth/login?logout=true")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )

            .rememberMe(remember -> remember
                .key("cinebook-remember-me-secret")
                .tokenValiditySeconds(7 * 24 * 3600)
            )

            .authenticationProvider(authenticationProvider());

        return http.build();
    }
}
