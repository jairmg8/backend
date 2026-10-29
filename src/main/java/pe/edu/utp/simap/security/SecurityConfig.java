package pe.edu.utp.simap.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import pe.edu.utp.simap.config.SimapProperties;
import pe.edu.utp.simap.logging.EventosSeguridad;
import pe.edu.utp.simap.logging.RegistroPeticionesFilter;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final SimapProperties props;
    private final RateLimiter rateLimiter;

    public SecurityConfig(SimapProperties props, RateLimiter rateLimiter) {
        this.props = props;
        this.rateLimiter = rateLimiter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        AuthenticationEntryPoint sinSesion = registrar401(new BearerTokenAuthenticationEntryPoint());
        AccessDeniedHandler sinPermiso = registrar403(new BearerTokenAccessDeniedHandler());
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(c -> c.configurationSource(corsConfigurationSource()))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/auth/login").permitAll()
                        .requestMatchers("/api/public/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint(sinSesion)
                        .accessDeniedHandler(sinPermiso))
                .exceptionHandling(e -> e.authenticationEntryPoint(sinSesion).accessDeniedHandler(sinPermiso))
                // Log de acceso y requestId: primero de la cadena, para registrar tambien los 401/403/429
                .addFilterAfter(new RegistroPeticionesFilter(props.seguridad().confiarProxy()), SecurityContextHolderFilter.class)
                // Cabeceras seguras y rate limiting ANTES de procesar el token
                .addFilterBefore(new CabecerasSeguridadFilter(), BearerTokenAuthenticationFilter.class)
                .addFilterBefore(new RateLimitFilter(rateLimiter, props), BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    /** Registra en el log de seguridad los 401 (sin token, token vencido o alterado) y responde como siempre. */
    private static AuthenticationEntryPoint registrar401(AuthenticationEntryPoint delegado) {
        return (request, response, ex) -> {
            EventosSeguridad.accesoDenegado(401, request.getMethod(), request.getRequestURI(), ex.getClass().getSimpleName());
            delegado.commence(request, response, ex);
        };
    }

    /** Registra en el log de seguridad los 403 detectados por la cadena de filtros. */
    private static AccessDeniedHandler registrar403(AccessDeniedHandler delegado) {
        return (request, response, ex) -> {
            EventosSeguridad.accesoDenegado(403, request.getMethod(), request.getRequestURI(), ex.getClass().getSimpleName());
            delegado.handle(request, response, ex);
        };
    }

    private SecretKey secretKey() {
        byte[] bytes = props.jwt().secret().getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("simap.jwt.secret debe tener al menos 32 caracteres");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder() {
        return new NimbusJwtEncoder(new ImmutableSecret<>(secretKey()));
    }

    @Bean
    public JwtDecoder jwtDecoder() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(secretKey())
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(JwtService.ISSUER));
        return decoder;
    }

    /** Convierte el claim "rol" en la autoridad ROLE_<ROL>. */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            String rol = jwt.getClaimAsString(JwtService.CLAIM_ROL);
            Collection<GrantedAuthority> auths = rol == null ? List.of()
                    : List.of(new SimpleGrantedAuthority("ROLE_" + Roles.normalizar(rol)));
            return auths;
        });
        return converter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOriginPatterns(props.cors().origenes());
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "X-Requested-With"));
        cfg.setExposedHeaders(List.of("Content-Disposition", "Retry-After", "X-RateLimit-Limit", "X-RateLimit-Remaining",
                RegistroPeticionesFilter.CABECERA));
        cfg.setAllowCredentials(false);
        cfg.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cfg);
        return source;
    }
}
