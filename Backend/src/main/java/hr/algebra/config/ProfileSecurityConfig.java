package hr.algebra.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

// Separate filter chain for profile endpoints, so SecurityConfig stays untouched.
// Open for now, like rooms, until token authentication exists.
@Configuration
public class ProfileSecurityConfig {

    @Bean
    @Order(1)
    public SecurityFilterChain profileSecurityFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/api/subjects/**", "/api/users/**")
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }
}
