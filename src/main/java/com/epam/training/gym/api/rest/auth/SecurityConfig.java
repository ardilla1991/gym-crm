package com.epam.training.gym.api.rest.auth;

import com.epam.training.gym.api.rest.ApiPaths;
import com.epam.training.gym.api.rest.logging.TransactionIdFilter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.logout.LogoutFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.util.List;

/**
 * Two filter chains: Login takes the username and password (HTTP Basic) and returns a token,
 * the other /api/v1 calls except registration and the health check need that token (Bearer).
 */
@Configuration
public class SecurityConfig {

    private static final List<String> CORS_ALLOWED_METHODS = List.of("GET", "POST", "PUT", "PATCH", "DELETE");
    private static final List<String> CORS_ALLOWED_HEADERS =
            List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE, TransactionIdFilter.HEADER);
    /** Response headers the page may read: the browser hides the others. */
    private static final List<String> CORS_EXPOSED_HEADERS = List.of(TransactionIdFilter.HEADER);

    private final RestAuthenticationEntryPoint basicEntryPoint;
    private final RestAuthenticationEntryPoint bearerEntryPoint;

    public SecurityConfig(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) {
        this.basicEntryPoint = new RestAuthenticationEntryPoint(exceptionResolver, "Basic realm=\"Gym CRM\"");
        this.bearerEntryPoint = new RestAuthenticationEntryPoint(exceptionResolver, "Bearer");
    }

    /** Only /api/v1/login itself: the password change under it needs a token like the other calls. */
    @Bean
    @Order(1)
    public SecurityFilterChain loginFilterChain(HttpSecurity http) throws Exception {
        stateless(http)
                .securityMatcher(ApiPaths.LOGIN)
                .authorizeHttpRequests(requests -> requests.anyRequest().authenticated())
                .httpBasic(basic -> basic.authenticationEntryPoint(basicEntryPoint))
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(basicEntryPoint));
        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain apiFilterChain(HttpSecurity http, TokenRevokingLogoutHandler logoutHandler)
            throws Exception {
        // After AuthorizationFilter: a Logout without a valid token is rejected with 401 like any other call
        LogoutFilter logoutFilter = new LogoutFilter(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT),
                logoutHandler);
        logoutFilter.setLogoutRequestMatcher(PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, ApiPaths.LOGOUT));
        stateless(http)
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.POST, ApiPaths.TRAINEES, ApiPaths.TRAINERS).permitAll()
                        .requestMatchers(ApiPaths.HEALTH).permitAll()
                        .requestMatchers(ApiPaths.API_V1 + "/**").authenticated()
                        .anyRequest().permitAll())
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(Customizer.withDefaults())
                        .authenticationEntryPoint(bearerEntryPoint))
                .logout(AbstractHttpConfigurer::disable)
                .addFilterAfter(logoutFilter, AuthorizationFilter.class)
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(bearerEntryPoint));
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${gym.cors.allowed-origins}") List<String> allowedOrigins) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(allowedOrigins);
        cors.setAllowedMethods(CORS_ALLOWED_METHODS);
        cors.setAllowedHeaders(CORS_ALLOWED_HEADERS);
        cors.setExposedHeaders(CORS_EXPOSED_HEADERS);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration(ApiPaths.API_V1 + "/**", cors);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private static HttpSecurity stateless(HttpSecurity http) throws Exception {
        return http
                .cors(Customizer.withDefaults())
                // Sign-in comes in the Authorization header, not in a cookie, so CSRF does not apply
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
    }
}
