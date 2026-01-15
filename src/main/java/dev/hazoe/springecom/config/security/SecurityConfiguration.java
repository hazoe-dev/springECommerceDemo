package dev.hazoe.springecom.config.security;

import dev.hazoe.springecom.model.Role;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfiguration {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12); //2^12 rounds
    }

    @Bean
    public AuthenticationProvider authenticationManagerBean(
            UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder
    ) {
        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);// update later

        return provider;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session
                        -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // 🌍 PUBLIC endpoints
                        .requestMatchers(HttpMethod.POST,
                                "/api/register").permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/api/products",
                                "/api/products/search",
                                "/api/product/*",
                                "/api/product/*/image").permitAll()

                        // 🔐 USER login required
                        .requestMatchers("/api/orders/**").authenticated()

                        // 🔐 ADMIN only
                        .requestMatchers(HttpMethod.POST,"/api/products/**").hasRole(Role.ADMIN.asRole())
                        .requestMatchers(HttpMethod.PUT,"/api/products/**").hasRole(Role.ADMIN.asRole())
                        .requestMatchers(HttpMethod.DELETE,"/api/products/**").hasRole(Role.ADMIN.asRole())

                        // CORS
                        .requestMatchers(HttpMethod.OPTIONS, "/api/**").permitAll()

                        // ❗ everything else
                        .anyRequest().authenticated()
                )
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}
