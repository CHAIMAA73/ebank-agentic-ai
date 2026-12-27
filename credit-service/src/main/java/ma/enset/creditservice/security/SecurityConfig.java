package ma.enset.creditservice.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.List;
import java.util.Map;

// Securite de credit-service : roles CLIENT et CONSEILLER venant de Keycloak
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(h -> h.frameOptions(f -> f.sameOrigin()))
                .authorizeHttpRequests(auth -> auth
                        // Documentation, console H2, supervision et serveur MCP (appele par le chatbot)
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**",
                                "/h2-console/**", "/actuator/**", "/mcp/**").permitAll()
                        // CLIENT : deposer une demande et consulter les siennes
                        .requestMatchers(HttpMethod.POST, "/api/credits").hasRole("CLIENT")
                        .requestMatchers(HttpMethod.GET, "/api/credits/mine").hasRole("CLIENT")
                        // CLIENT : liaison de son compte Telegram
                        .requestMatchers("/api/telegram/**").hasRole("CLIENT")
                        // CONSEILLER : toutes les demandes, decision et tableau de bord
                        .requestMatchers(HttpMethod.GET, "/api/credits", "/api/credits/dashboard").hasRole("CONSEILLER")
                        .requestMatchers(HttpMethod.PUT, "/api/credits/*/accept", "/api/credits/*/reject").hasRole("CONSEILLER")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    // Lit le nom d'utilisateur (preferred_username) et les roles du realm dans le token Keycloak
    @SuppressWarnings("unchecked")
    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setPrincipalClaimName("preferred_username");
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
            if (realmAccess == null || realmAccess.get("roles") == null) {
                return List.of();
            }
            Collection<String> roles = (Collection<String>) realmAccess.get("roles");
            return roles.stream()
                    .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();
        });
        return converter;
    }
}