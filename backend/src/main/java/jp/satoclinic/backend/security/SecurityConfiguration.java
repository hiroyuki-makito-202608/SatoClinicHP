package jp.satoclinic.backend.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfiguration {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.GET, "/api/news").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/contact").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/appointments/slots").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/appointments", "/api/appointments/manage/**").permitAll()
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                .csrf(csrf -> csrf.ignoringRequestMatchers("/api/admin/**", "/api/contact", "/api/appointments/**"))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .cors(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration publicApi = new CorsConfiguration();
        publicApi.setAllowedOrigins(java.util.List.of("*"));
        publicApi.setAllowedMethods(java.util.List.of("GET"));
        publicApi.setAllowedHeaders(java.util.List.of("Accept", "Content-Type"));

        CorsConfiguration contactApi = new CorsConfiguration();
        contactApi.setAllowedOrigins(java.util.List.of("*"));
        contactApi.setAllowedMethods(java.util.List.of("POST", "OPTIONS"));
        contactApi.setAllowedHeaders(java.util.List.of("Accept", "Content-Type"));

        CorsConfiguration appointmentApi = new CorsConfiguration();
        appointmentApi.setAllowedOrigins(java.util.List.of("*"));
        appointmentApi.setAllowedMethods(java.util.List.of("GET", "POST", "OPTIONS"));
        appointmentApi.setAllowedHeaders(java.util.List.of("Accept", "Content-Type"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/news", publicApi);
        source.registerCorsConfiguration("/api/contact", contactApi);
        source.registerCorsConfiguration("/api/appointments/**", appointmentApi);
        return source;
    }
}

