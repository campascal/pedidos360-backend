
package cl.duoc.pedidos360.backend;

import java.util.List;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {

    private static final String ISSUER =
        "https://sts.windows.net/8884e1d0-1e66-4d1e-b302-2531ab2fb9d2/";

    private static final String AUDIENCE =
        "api://555d2758-7b9d-4390-8e69-7853cbf17070";

    @Bean
    @Order(1)
    public SecurityFilterChain clienteSecurityFilterChain(
            HttpSecurity http,
            @Qualifier("clienteJwtDecoder") JwtDecoder clienteJwtDecoder)
            throws Exception {

        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName("rol");
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter authenticationConverter =
                new JwtAuthenticationConverter();

        authenticationConverter.setJwtGrantedAuthoritiesConverter(
                authoritiesConverter
        );

        http
            .securityMatcher("/api/cliente/**")
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authorizeHttpRequests(auth -> auth
                .anyRequest().hasAuthority("ROLE_USUARIO")
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt
                    .decoder(clienteJwtDecoder)
                    .jwtAuthenticationConverter(authenticationConverter)
                )
            );

        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/api/auth/registro",
                    "/api/auth/login"
                ).permitAll()
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/productos",
                    "/api/productos/**"
                ).permitAll()
                .requestMatchers(
                    "/api/productos",
                    "/api/productos/**"
                ).hasAuthority("SCOPE_access_as_user")
                .requestMatchers(
                    "/api/pedidos/**"
                ).hasAuthority("SCOPE_access_as_user")
                .requestMatchers(
                    "/api/admin/**"
                ).access((authentication, context) -> {

                    var usuarioAutenticado = authentication.get();

                    if (!(usuarioAutenticado.getPrincipal() instanceof Jwt jwt)) {
                        return new org.springframework.security.authorization.AuthorizationDecision(false);
                    }

                    String correo = jwt.getClaimAsString("email");

                    if (correo == null) {
                        correo = jwt.getClaimAsString("preferred_username");
                    }

                    if (correo == null) {
                        correo = jwt.getClaimAsString("unique_name");
                    }

                    if (correo == null) {
                        correo = jwt.getClaimAsString("upn");
                    }

                    boolean autorizado =
                        "cam.pascal@duocuc.cl".equalsIgnoreCase(correo)
                        && jwt.getClaimAsStringList("roles") != null
                        && jwt.getClaimAsStringList("roles").contains("ADMIN")
                        && usuarioAutenticado.getAuthorities().stream()
                            .anyMatch(authority ->
                                "SCOPE_access_as_user".equals(authority.getAuthority())
                            );

                    return new org.springframework.security.authorization.AuthorizationDecision(autorizado);
                })
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> {})
            );

        return http.build();
    }

    @Bean
    @org.springframework.context.annotation.Primary
    public JwtDecoder jwtDecoder() {

        NimbusJwtDecoder jwtDecoder =
                (NimbusJwtDecoder) JwtDecoders.fromIssuerLocation(ISSUER);

        OAuth2TokenValidator<Jwt> issuerValidator =
                JwtValidators.createDefaultWithIssuer(ISSUER);

        OAuth2TokenValidator<Jwt> audienceValidator =
                new JwtClaimValidator<List<String>>(
                    "aud",
                    audience -> audience != null
                        && audience.contains(AUDIENCE)
                );

        OAuth2TokenValidator<Jwt> validator =
                new DelegatingOAuth2TokenValidator<>(
                    issuerValidator,
                    audienceValidator
                );

        jwtDecoder.setJwtValidator(validator);

        return jwtDecoder;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(
            List.of(
                "http://localhost:4200",
                "https://main.d3bt5cmjg03poo.amplifyapp.com"
            )
        );

        configuration.setAllowedMethods(
            List.of(
                "GET",
                "POST",
                "PUT",
                "DELETE",
                "OPTIONS"
            )
        );

        configuration.setAllowedHeaders(
            List.of(
                "Authorization",
                "Content-Type"
            )
        );

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
