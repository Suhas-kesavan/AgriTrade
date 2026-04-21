package com.agritradeinsights.backend.config;

import com.agritradeinsights.backend.security.jwt.AuthEntryPointJwt;
import com.agritradeinsights.backend.security.jwt.AuthTokenFilter;
import com.agritradeinsights.backend.security.services.UserDetailsServiceImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity // Enables @PreAuthorize, @PostAuthorize, etc.
public class WebSecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(WebSecurityConfig.class); // Logger

    @Autowired
    UserDetailsServiceImpl userDetailsService;

    @Autowired
    private AuthEntryPointJwt unauthorizedHandler;

    @Autowired
    private AuthTokenFilter authTokenFilter; // Inject the filter bean

    @Value("${cors.allowed-origins}") // Read allowed origins from properties
    private String[] allowedOrigins;

    @Value("${security.csrf.enabled:true}")
    private boolean csrfEnabled;

    @Value("${security.cors.permissive.enabled:false}")
    private boolean permissiveCorsEnabled;


    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        // --- CORS Configuration ---
        if (permissiveCorsEnabled) {
            log.warn("!!! Permissive CORS configuration is ENABLED. Allowing all origins. DEVELOPMENT ONLY !!!");
            http.cors(cors -> cors.configurationSource(permissiveCorsConfigurationSource()));
        } else {
            log.info("Standard CORS configuration is enabled.");
            http.cors(cors -> cors.configurationSource(standardCorsConfigurationSource()));
        }


        // --- CSRF Configuration ---
        if (csrfEnabled) {
            log.info("CSRF protection is enabled.");
            http.csrf(csrf -> csrf
                    // Exclude token refresh AND password reset initiation
                    .ignoringRequestMatchers("/api/auth/token/refresh", "/api/auth/password/reset")
                    // Ensure /api/users/me/change-password (POST) and /api/users/me (PUT) ARE protected
                    .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                    .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
            );
        } else {
            log.warn("!!! CSRF protection is DISABLED. DEVELOPMENT ONLY !!!");
            http.csrf(AbstractHttpConfigurer::disable);
        }

        // --- Remaining Security Configuration (Stateless session, Exception Handling, Authorization) ---
        http.exceptionHandling(exception -> exception.authenticationEntryPoint(unauthorizedHandler));
        http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        http.authorizeHttpRequests(auth -> auth
                // Public auth/utility endpoints
                .requestMatchers(
                        "/api/auth/signup", "/api/auth/signin", "/api/auth/token/refresh",
                        "/api/auth/password/reset", "/api/auth/password/reset/confirm",
                        "/api/content/public", "/api/content/slug/*", // Example public content
                        "/api/market-data/latest", // Example public latest prices
                        "/api/markets/list", // Example public lists
                        "/api/crops/varieties/list" // Example public lists
                        // Add other explicitly public endpoints here
                ).permitAll()
                // Swagger/API Docs
                .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                // Admin specific paths
                .requestMatchers("/api/admin/**").hasRole("ADMIN") // Secure admin sections
                // Specific Admin endpoints outside /admin path
                .requestMatchers(HttpMethod.POST, "/api/crops", "/api/markets", "/api/units", "/api/settings", "/api/market-data").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/crops/*", "/api/markets/*", "/api/units/*", "/api/settings/*", "/api/market-data/*").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/crops/*", "/api/markets/*", "/api/units/*", "/api/settings/*", "/api/market-data/*").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/settings/*", "/api/market-data/*").hasRole("ADMIN") // Secure admin GET by ID
                // Authenticated user paths (like profile)
                .requestMatchers("/api/users/me/**").authenticated() // Secure /api/users/me and subpaths
                // Fallback: Secure everything else
                .anyRequest().authenticated()
        );

        http.authenticationProvider(authenticationProvider());
        http.addFilterBefore(authTokenFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // --- Standard CORS Config Bean ---
    @Bean
    CorsConfigurationSource standardCorsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        if (allowedOrigins == null || allowedOrigins.length == 0) {
            log.warn("No CORS allowed origins specified in configuration (cors.allowed-origins).");
            // Maybe default to allowing none or a specific known origin? Handle appropriately.
            // configuration.setAllowedOrigins(List.of("https://your-deployed-frontend.com")); // Example restrictive default
        } else {
            configuration.setAllowedOrigins(List.of(allowedOrigins));
        }
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("Authorization", "Cache-Control", "Content-Type", "X-CSRFToken", "X-XSRF-TOKEN"));
        configuration.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        log.info("Standard CORS configured for origins: {}", Arrays.toString(allowedOrigins));
        return source;
    }

    // --- Permissive CORS Config Bean (For Development Only) ---
    @Bean
    CorsConfigurationSource permissiveCorsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("*")); // Allow all origins
        configuration.setAllowedMethods(List.of("*")); // Allow all methods
        configuration.setAllowedHeaders(List.of("*")); // Allow all headers
        // configuration.setAllowCredentials(true); // Allow credentials if needed, even with '*' origin (sometimes browsers restrict this)
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }

}
