package id.bolphis.sipp.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Konfigurasi keamanan terpusat SIPP Bolphis (Security Layer).
 * ASR-003 (Security): BCryptPasswordEncoder (cost 10), RBAC via @EnableMethodSecurity,
 * serta sesi stateless untuk kesiapan horizontal scaling (ASR-004).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                .requestMatchers("/api/**").authenticated()
                .anyRequest().authenticated()
            )
            .httpBasic(Customizer.withDefaults())
            .build();
    }

    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder encoder) {
        UserDetails kasir = User.builder()
            .username("kasir_cabang1")
            .password(encoder.encode("KasirBolphis#2026"))
            .roles("KASIR")
            .build();
        UserDetails kepalaProduksi = User.builder()
            .username("kepala_produksi")
            .password(encoder.encode("ProduksiBolphis#2026"))
            .roles("KEPALA_PRODUKSI")
            .build();
        UserDetails purchasing = User.builder()
            .username("purchasing_gudang")
            .password(encoder.encode("PurchasingBolphis#2026"))
            .roles("PURCHASING")
            .build();
        return new InMemoryUserDetailsManager(kasir, kepalaProduksi, purchasing);
    }
}
