package br.com.trilhaia.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.userdetails.MapReactiveUserDetailsService;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Value("${app.security.admin.password:admin123}")
    private String adminPassword;

    @Value("${app.security.agente.password:agente123}")
    private String agentePassword;

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        return http
            .csrf(ServerHttpSecurity.CsrfSpec::disable)
            .authorizeExchange(exchanges -> exchanges
                // Treinamento/retreino administrativo do modelo restrito a ADMIN
                .pathMatchers(HttpMethod.POST, "/ml/train/**").hasRole("ADMIN")
                // Dados pessoais de colaboradores, cursos e solicitações exigem AGENTE ou ADMIN
                .pathMatchers("/core/**", "/training/**", "/ml/**").hasAnyRole("AGENTE", "ADMIN")
                // Demais rotas (ex.: frontend estático) liberadas
                .anyExchange().permitAll()
            )
            .httpBasic(Customizer.withDefaults())
            .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public MapReactiveUserDetailsService userDetailsService(PasswordEncoder encoder) {
        var admin = User.builder()
            .username("admin")
            .password(encoder.encode(adminPassword))
            .roles("ADMIN")
            .build();

        var agente = User.builder()
            .username("agente")
            .password(encoder.encode(agentePassword))
            .roles("AGENTE")
            .build();

        return new MapReactiveUserDetailsService(admin, agente);
    }
}
