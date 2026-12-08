package fr.cnd.auxclavierscitoyens.config;

import fr.cnd.auxclavierscitoyens.common.ApiErrorResponse;
import fr.cnd.auxclavierscitoyens.features.utilisateur.model.RoleUtilisateur;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Configuration Spring Security : accès public sur les routes GET métier, authentification par session
 * pour les mutations et la gestion des comptes, et politique CORS.
 * <p>
 * Rôles : {@code ADMIN} (accès complet) et {@code JURY} (équipes des tournois attribués). Une session
 * dont le compte n'a pas encore configuré la double authentification obligatoire ne porte que
 * l'autorité {@code ROLE_ENROLEMENT_TOTP} et n'accède qu'au profil courant et à l'activation du TOTP.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String ADMIN = RoleUtilisateur.ADMIN.name();
    private static final String JURY = RoleUtilisateur.JURY.name();

    private final List<String> allowedOrigins;
    private final ObjectMapper objectMapper;

    /**
     * Initialise la configuration de sécurité.
     *
     * @param allowedOriginsCsv origines CORS autorisées séparées par des virgules
     * @param objectMapper      sérialiseur JSON
     */
    public SecurityConfig(
            @Value("${app.cors.allowed-origins:http://localhost:3000,http://localhost:3001}") String allowedOriginsCsv,
            ObjectMapper objectMapper) {
        this.allowedOrigins = Arrays.stream(allowedOriginsCsv.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();
        this.objectMapper = objectMapper;
    }

    /**
     * Configure la chaîne de filtres HTTP.
     *
     * @param http                      constructeur de sécurité
     * @param securityContextRepository dépôt de contexte en session
     * @return chaîne de filtres configurée
     * @throws Exception en cas d'erreur de configuration
     */
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityContextRepository securityContextRepository) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(AbstractHttpConfigurer::disable)
                .securityContext(ctx -> ctx.securityContextRepository(securityContextRepository))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.ALWAYS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, authEx) -> {
                            res.setStatus(HttpStatus.UNAUTHORIZED.value());
                            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            res.setCharacterEncoding("UTF-8");
                            objectMapper.writeValue(res.getWriter(), new ApiErrorResponse(
                                    Instant.now(),
                                    HttpStatus.UNAUTHORIZED.value(),
                                    "Unauthorized",
                                    "Authentification requise.",
                                    req.getRequestURI(),
                                    List.of()));
                        })
                        .accessDeniedHandler((req, res, deniedEx) -> {
                            res.setStatus(HttpStatus.FORBIDDEN.value());
                            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            res.setCharacterEncoding("UTF-8");
                            objectMapper.writeValue(res.getWriter(), new ApiErrorResponse(
                                    Instant.now(),
                                    HttpStatus.FORBIDDEN.value(),
                                    "Forbidden",
                                    "Accès refusé.",
                                    req.getRequestURI(),
                                    List.of()));
                        }))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/actuator/health/**")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST,
                                "/api/auth/login", "/api/auth/login/totp", "/api/auth/register", "/api/auth/logout")
                        .permitAll()
                        // Session en attente d'enrôlement TOTP : profil courant et activation uniquement
                        .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/auth/totp/initialisation", "/api/auth/totp/activation")
                        .authenticated()
                        .requestMatchers(HttpMethod.GET,
                                "/api/tournois/**",
                                "/api/jeux/**",
                                "/api/evenements/**",
                                "/api/joueurs/**",
                                "/api/rounds/**",
                                "/api/avatars/**")
                        .permitAll()
                        // Compte personnel (profil, mot de passe, double authentification)
                        .requestMatchers("/api/auth/totp/**", "/api/utilisateurs/**").hasAnyRole(ADMIN, JURY)
                        // Points de classement : administrateurs uniquement
                        .requestMatchers("/api/tournois/*/equipes/*/evenements/**").hasRole(ADMIN)
                        // Équipes et joueurs des équipes : administrateurs, et jurys des tournois attribués
                        // (l'attribution du tournoi est vérifiée par JuryService)
                        .requestMatchers("/api/tournois/*/equipes", "/api/tournois/*/equipes/**")
                        .hasAnyRole(ADMIN, JURY)
                        .anyRequest().hasRole(ADMIN));

        return http.build();
    }

    /**
     * Dépôt stockant l'authentification dans la session HTTP.
     *
     * @return instance de {@link HttpSessionSecurityContextRepository}
     */
    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /**
     * Encodeur de mots de passe : Argon2id par défaut (recommandation ANSSI), BCrypt conservé
     * pour vérifier les empreintes existantes, qui sont converties en Argon2id à la connexion.
     *
     * @return encodeur délégant ({@code {argon2}} par défaut)
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();
        DelegatingPasswordEncoder encoder = new DelegatingPasswordEncoder("argon2", Map.of(
                "argon2", Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8(),
                "bcrypt", bcrypt));
        // Anciennes empreintes BCrypt enregistrées sans préfixe {bcrypt}
        encoder.setDefaultPasswordEncoderForMatches(bcrypt);
        return encoder;
    }

    /**
     * Expose le gestionnaire d'authentification Spring.
     *
     * @param config configuration d'authentification
     * @return instance {@link AuthenticationManager}
     * @throws Exception si l'initialisation échoue
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /**
     * Définit la politique CORS de l'API.
     *
     * @return source CORS
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "Origin", "X-Requested-With"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
