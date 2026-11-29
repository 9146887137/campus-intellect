package com.smartcampus.campusIntellect.campus.config;

import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Security for the {@code /campus/**} endpoints.
 *
 * <p>These do not use this service's own JWT. Campus-core is the identity authority for the
 * platform: it owns the users, it issues no tokens of its own but trusts Keycloak, and it is
 * what decides which institute a person works in. So the token presented here is the Keycloak
 * token core issued, and it is validated against Keycloak's published signing keys - the same
 * check core makes, against the same keys.
 *
 * <p>Two services both minting and both trusting their own credentials is how a system ends up
 * with two answers to "who is this". One authority, checked in both places, is the point.
 *
 * <p>{@code @EnableWebSecurity} lives here now. It was on the configuration that has been
 * withdrawn, and it is what supplies the {@code HttpSecurity} builder these chains are handed -
 * without it the application does not start at all.
 *
 * <p>This is now the whole of the service's security. The endpoints that accepted a token this
 * service minted itself have been withdrawn along with the code that issued them, so there is
 * one authority and one chain rather than two of each.
 *
 * <p>Validation here establishes that the token is genuine and unexpired. It does not establish
 * which institute the caller works in - that is core's to answer, and
 * {@code CoreUserIntegrationService} asks it on every request.
 */
@Configuration
@EnableWebSecurity
public class CampusSecurityConfig {

    /** Comma-separated origin patterns the interface is served from. */
    @Value("${campus.security.allowed-origins:http://localhost:4200,http://localhost:4300}")
    private String allowedOrigins;

    private static final String CAMPUS_PATTERN = "/campus/**";

    /** Paths that answer without a token: the generated documentation and the health probe. */
    private static final String[] OPEN_PATHS = {
        "/actuator/health", "/actuator/health/**", "/actuator/info",
        "/swagger-ui/**", "/swagger-ui.html",
        // Both spellings: springdoc serves the document at /v3/api-docs by
        // default and at /api-docs where that has been configured, and the
        // documentation page is useless without whichever one it fetches.
        "/v3/api-docs/**", "/api-docs/**",
    };

    /**
     * The chain for the campus endpoints.
     *
     * @param http       the builder Spring hands in
     * @param jwtDecoder the decoder that checks Keycloak's signature
     * @return the chain
     * @throws Exception if the chain cannot be built
     */
    @Bean
    @Order(1)
    public SecurityFilterChain campusFilterChain(HttpSecurity http, JwtDecoder jwtDecoder)
            throws Exception {
        return http
                .securityMatcher(CAMPUS_PATTERN)
                // No browser form posts and no cookie session: every call carries
                // a bearer token, so there is no cross-site request to forge.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.OPTIONS, CAMPUS_PATTERN).permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.decoder(jwtDecoder)))
                .build();
    }

    /**
     * The chain for everything else.
     *
     * <p>Without it, Spring Boot supplies a default that guards every path with HTTP basic and a
     * password printed at start-up - which would put the health probe and the generated
     * documentation behind a password nobody has. This states the intent instead: those are open,
     * and anything else that is not a campus endpoint is refused rather than quietly reachable.
     *
     * @param http the builder Spring hands in
     * @return the chain
     * @throws Exception if the chain cannot be built
     */
    @Bean
    @Order(2)
    public SecurityFilterChain platformFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(OPEN_PATHS).permitAll()
                        .anyRequest().denyAll())
                .build();
    }

    /**
     * Which origins the browser may call this service from.
     *
     * <p>The interface is served from a different port in development and a different host in
     * every environment after it, so the list is configuration rather than code. Credentials are
     * not allowed: the caller sends a bearer token, and allowing cookies as well would widen what
     * a hostile page could do with a signed-in browser.
     *
     * @return the CORS configuration both chains use
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(Arrays.asList(allowedOrigins.split(",")));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(false);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    /**
     * Checks a token against Keycloak's published keys.
     *
     * <p>Built from the realm's JWKS endpoint rather than from a key copied into configuration,
     * so a key rotation in Keycloak is picked up without redeploying anything.
     *
     * @param jwkSetUri where Keycloak publishes the realm's signing keys
     * @return the decoder
     */
    @Bean
    public JwtDecoder campusJwtDecoder(
            @Value("${campus.security.jwk-set-uri:"
                 + "http://localhost:8180/realms/campus-local/protocol/openid-connect/certs}")
            String jwkSetUri) {
        return NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
    }
}
