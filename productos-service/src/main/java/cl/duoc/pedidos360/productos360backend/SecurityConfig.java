
package cl.duoc.pedidos360.productos360backend;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;

@Configuration
public class SecurityConfig {

    private static final String ISSUER =
        "https://sts.windows.net/8884e1d0-1e66-4d1e-b302-2531ab2fb9d2/";

    private static final String AUDIENCE =
        "api://555d2758-7b9d-4390-8e69-7853cbf17070";

    @Value("${app.admin.oid:}")
    private String adminOid;

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/productos", "/api/productos/**").permitAll()
                .requestMatchers("/api/productos", "/api/productos/**")
                    .access((authentication, context) -> {
                        var authn = authentication.get();
                        if (!(authn.getPrincipal() instanceof Jwt jwt)) {
                            return new AuthorizationDecision(false);
                        }

                        boolean permitido = !adminOid.isBlank()
                            && adminOid.equals(jwt.getClaimAsString("oid"))
                            && authn.getAuthorities().stream().anyMatch(
                                a -> a.getAuthority().equals("SCOPE_access_as_user")
                            );

                        return new AuthorizationDecision(permitido);
                    })
                .anyRequest().denyAll()
            )
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> {}));

        return http.build();
    }

    @Bean
    JwtDecoder jwtDecoder() {
        NimbusJwtDecoder decoder =
            (NimbusJwtDecoder) JwtDecoders.fromIssuerLocation(ISSUER);

        OAuth2TokenValidator<Jwt> validator =
            new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(ISSUER),
                new JwtAudienceValidator(AUDIENCE)
            );

        decoder.setJwtValidator(validator);
        return decoder;
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        config.setAllowedOrigins(List.of(
            "https://main.d3bt5cmjg03poo.amplifyapp.com",
            "https://master.d3bt5cmjg03poo.amplifyapp.com",
            "http://localhost:4200"
        ));

        config.setAllowedMethods(
            List.of("GET", "POST", "PUT", "DELETE", "OPTIONS")
        );

        config.setAllowedHeaders(
            List.of("Authorization", "Content-Type")
        );

        UrlBasedCorsConfigurationSource source =
            new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
