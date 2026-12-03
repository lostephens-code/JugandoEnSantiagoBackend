package cl.jugandoensantiago.identity.config;

import cl.jugandoensantiago.identity.domain.Account;
import cl.jugandoensantiago.identity.domain.AccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Crea cuentas de prueba una vez; desactívalas con DEMO_USERS_ENABLED=false fuera de desarrollo. */
@Configuration
public class DemoAccounts {
    @Bean
    ApplicationRunner seedDemoAccounts(
            AccountRepository accounts,
            PasswordEncoder encoder,
            @Value("${app.demo.enabled:true}") boolean enabled,
            @Value("${app.demo.admin.email:admin@jugandoensantiago.cl}") String adminEmail,
            @Value("${app.demo.admin.password:Admin1234!}") String adminPassword,
            @Value("${app.demo.creator.email:gencont@jugandoensantiago.cl}") String creatorEmail,
            @Value("${app.demo.creator.password:GenCont123!}") String creatorPassword) {
        return args -> {
            if (!enabled) {
                return;
            }
            addIfMissing(accounts, encoder, "Admin", adminEmail, adminPassword, "ADMIN");
            addIfMissing(accounts, encoder, "GenCont", creatorEmail, creatorPassword, "CONTENT_CREATOR");
        };
    }

    private void addIfMissing(AccountRepository accounts, PasswordEncoder encoder,
                              String name, String email, String password, String role) {
        if (!accounts.existsByEmailIgnoreCase(email)) {
            accounts.save(new Account(name, email.toLowerCase(), encoder.encode(password), role, null, null));
        }
    }
}
