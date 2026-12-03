package com.example.backend_enrollment.config;
import com.example.backend_enrollment.repository.UsuarioRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
@Configuration
public class SegurancaConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
    @Bean UserDetailsService usuarios(UsuarioRepository repository) {
        return login -> repository.findByLogin(login).map(u -> User.withUsername(u.login)
            .password(u.senha).roles(u.perfil.name()).build())
            .orElseThrow(() -> new UsernameNotFoundException("Usuário ou senha inválidos."));
    }
    @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(a -> a
            .requestMatchers("/api/auth/csrf", "/api/auth/login", "/error").permitAll()
            .requestMatchers("/api/secretaria/**").hasRole("SECRETARIA")
            .requestMatchers("/api/aluno/**").hasRole("ALUNO")
            .requestMatchers("/api/professor/**").hasRole("PROFESSOR")
            .anyRequest().authenticated())
            .formLogin(f -> f.loginProcessingUrl("/api/auth/login")
                .successHandler((req,res,auth) -> { res.setStatus(204); })
                .failureHandler((req,res,ex) -> erro(res,401,"Usuário ou senha inválidos.")))
            .logout(l -> l.logoutUrl("/api/auth/logout").logoutSuccessHandler((req,res,auth) -> res.setStatus(204)))
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req,res,ex) -> erro(res,401,"Entre no portal para continuar."))
                .accessDeniedHandler((req,res,ex) -> erro(res,403,"Acesso negado ou sessão expirada. Atualize a página.")))
            .build();
    }
    private static void erro(jakarta.servlet.http.HttpServletResponse res, int status, String mensagem) throws java.io.IOException {
        res.setStatus(status); res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"message\":\"" + mensagem + "\"}");
    }
}
