package com.pawledger.security;

import com.pawledger.common.text.CsvValues;
import com.pawledger.config.ApiPaths;
import com.pawledger.config.AppProperties;
import com.pawledger.user.UserRepository;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.List;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Stateless bearer-token security.
 *
 * <p>CSRF protection is disabled because the API does not use a session cookie. Clients send an
 * Authorization header that another site cannot attach on a cross-origin request without CORS
 * permission.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    /**
     * Creates the configuration.
     */
    public SecurityConfig() {
    }

    /**
     * Returns the filter chain.
     *
     * @param http HTTP security builder
     * @param jwtFilter access-token filter
     * @param entryPoint unauthenticated handler
     * @param deniedHandler forbidden handler
     * @param corsConfigurationSource CORS source
     * @return filter chain
     * @throws Exception when the builder fails
     */
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtFilter,
            RestAuthenticationEntryPoint entryPoint,
            RestAccessDeniedHandler deniedHandler,
            CorsConfigurationSource corsConfigurationSource
    ) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .exceptionHandling(handler -> handler
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(deniedHandler))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, ApiPaths.REGISTER, ApiPaths.LOGIN, ApiPaths.REFRESH, ApiPaths.LOGOUT)
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, ApiPaths.HEALTH)
                        .permitAll()
                        .anyRequest()
                        .authenticated())
                .addFilterBefore(jwtFilter, jwtFilter.before())
                .build();
    }

    /**
     * Returns the password encoder.
     *
     * @param properties application properties
     * @return bcrypt encoder
     */
    @Bean
    public PasswordEncoder passwordEncoder(AppProperties properties) {
        return new BCryptPasswordEncoder(properties.security().bcryptStrength());
    }

    /**
     * Returns the access-token service.
     *
     * @param properties application properties
     * @param clock UTC clock
     * @return JWT service
     */
    @Bean
    public JwtService jwtService(AppProperties properties, Clock clock) {
        return new JwtService(properties, clock);
    }

    /**
     * Returns the refresh-token hasher.
     *
     * @param properties application properties
     * @return hasher
     */
    @Bean
    public TokenHasher tokenHasher(AppProperties properties) {
        return new TokenHasher(properties.security().tokenHashAlgorithm());
    }

    /**
     * Returns the refresh-token generator.
     *
     * @param properties application properties
     * @return generator
     */
    @Bean
    public TokenGenerator tokenGenerator(AppProperties properties) {
        return new TokenGenerator(new SecureRandom(), properties.security().refreshTokenBytes());
    }

    /**
     * Returns the bearer filter.
     *
     * @param jwtService token service
     * @param userRepository user loader
     * @param writer error writer
     * @param properties application properties
     * @return filter
     */
    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter(
            JwtService jwtService,
            UserRepository userRepository,
            SecurityErrorWriter writer,
            AppProperties properties
    ) {
        return new JwtAuthenticationFilter(jwtService, userRepository, writer, properties);
    }

    /**
     * Keeps the bearer filter inside the security chain only.
     *
     * <p>Spring Boot would otherwise register the same filter a second time on the servlet container.
     *
     * @param filter bearer filter
     * @return disabled servlet registration
     */
    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter> jwtFilterRegistration(JwtAuthenticationFilter filter) {
        FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    /**
     * Returns CORS settings from configuration.
     *
     * @param properties application properties
     * @param csvValues CSV splitter
     * @return CORS source
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(AppProperties properties, CsvValues csvValues) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(csvValues.split(properties.cors().allowedOrigins()));
        configuration.setAllowedMethods(csvValues.split(properties.cors().allowedMethods()));
        configuration.setAllowedHeaders(csvValues.split(properties.cors().allowedHeaders()));
        configuration.setExposedHeaders(List.of(properties.http().requestIdHeader()));
        configuration.setMaxAge(properties.cors().maxAgeSeconds());
        configuration.setAllowCredentials(false);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
