package pe.flotasegura.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Configuración de Spring Security: API sin estado (stateless) protegida con JWT.
 * Rutas públicas: login, recuperación de contraseña y documentación Swagger.
 * Solo el rol Administrador puede crear, modificar o eliminar usuarios y roles.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    static final String ROL_ADMINISTRADOR = "Administrador";
    static final String ROL_JEFE_FLOTA = "Jefe de Flota";

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Permite que el frontend Angular (puerto 4200) consuma la API. */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:4200", "http://127.0.0.1:4200"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/v1/auth/login", "/api/v1/auth/recuperar",
                                "/api/v1/auth/restablecer").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        // HU02: la gestión de usuarios (incluida su consulta) es solo del Administrador.
                        .requestMatchers("/api/v1/usuarios", "/api/v1/usuarios/**")
                        .hasAuthority(ROL_ADMINISTRADOR)
                        .requestMatchers(HttpMethod.POST, "/api/v1/roles/**")
                        .hasAuthority(ROL_ADMINISTRADOR)
                        .requestMatchers(HttpMethod.PUT, "/api/v1/roles/**")
                        .hasAuthority(ROL_ADMINISTRADOR)
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/roles/**")
                        .hasAuthority(ROL_ADMINISTRADOR)
                        .requestMatchers(HttpMethod.GET, "/api/v1/vehiculos/conductores")
                        .hasAnyAuthority(ROL_ADMINISTRADOR, ROL_JEFE_FLOTA)
                        .requestMatchers(HttpMethod.POST, "/api/v1/vehiculos")
                        .hasAnyAuthority(ROL_ADMINISTRADOR, ROL_JEFE_FLOTA)
                        .requestMatchers(HttpMethod.PUT, "/api/v1/vehiculos/*")
                        .hasAnyAuthority(ROL_ADMINISTRADOR, ROL_JEFE_FLOTA)
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/vehiculos/*")
                        .hasAnyAuthority(ROL_ADMINISTRADOR, ROL_JEFE_FLOTA)
                        .requestMatchers(HttpMethod.GET, "/api/v1/vehiculos/mis-vehiculos")
                        .hasAuthority("Conductor")
                        .requestMatchers(HttpMethod.POST, "/api/v1/vehiculos/*/kilometraje")
                        .hasAnyAuthority(ROL_ADMINISTRADOR, "Conductor")
                        .requestMatchers(HttpMethod.GET, "/api/v1/vehiculos/*/kilometraje")
                        .hasAnyAuthority(ROL_ADMINISTRADOR, ROL_JEFE_FLOTA, "Conductor")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/vehiculos/*/asignar-ruta")
                        .hasAnyAuthority(ROL_ADMINISTRADOR, ROL_JEFE_FLOTA)
                        .requestMatchers(
                                "/api/v1/vehiculos/*/documentos",
                                "/api/v1/vehiculos/*/documentos/**")
                        .hasAnyAuthority(ROL_ADMINISTRADOR, ROL_JEFE_FLOTA)
                        .requestMatchers(HttpMethod.POST, "/api/v1/alertas/generar")
                        .hasAnyAuthority(ROL_ADMINISTRADOR, ROL_JEFE_FLOTA)
                        .requestMatchers("/api/v1/alertas", "/api/v1/alertas/**")
                        .hasAnyAuthority(ROL_ADMINISTRADOR, ROL_JEFE_FLOTA, "Mecánico")
                        .requestMatchers(HttpMethod.GET, "/api/v1/repuestos")
                        .hasAnyAuthority(ROL_ADMINISTRADOR, ROL_JEFE_FLOTA, "Mecánico")
                        .requestMatchers("/api/v1/repuestos", "/api/v1/repuestos/**")
                        .hasAnyAuthority(ROL_ADMINISTRADOR, ROL_JEFE_FLOTA)
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, e) ->
                                escribirError(response, HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized",
                                        "Debe iniciar sesión para acceder a este recurso."))
                        .accessDeniedHandler((request, response, e) ->
                                escribirError(response, HttpServletResponse.SC_FORBIDDEN, "Forbidden",
                                        "No tiene permisos para realizar esta acción.")))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /** Responde con el mismo formato JSON que GlobalExceptionHandler (ErrorResponse). */
    static void escribirError(HttpServletResponse response, int estado, String error, String mensaje)
            throws IOException {
        response.setStatus(estado);
        response.setContentType("application/json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"fechaHora\":\"" + LocalDateTime.now() + "\",\"estado\":" + estado
                + ",\"error\":\"" + error + "\",\"mensaje\":\"" + mensaje + "\"}");
    }
}
