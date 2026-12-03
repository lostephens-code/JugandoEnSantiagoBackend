package cl.jugandoensantiago.identity.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import cl.jugandoensantiago.identity.domain.Account;
import cl.jugandoensantiago.identity.domain.AccountRepository;
import cl.jugandoensantiago.identity.dto.AuthResponse;
import cl.jugandoensantiago.identity.dto.LoginRequest;
import cl.jugandoensantiago.identity.dto.RegisterRequest;
import cl.jugandoensantiago.identity.dto.UserSummary;
import cl.jugandoensantiago.shared.errors.ApiException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reglas de registro e inicio de sesión. Nunca guarda contraseñas en texto plano. */
@Service
public class AuthService {
    private static final long TOKEN_LIFETIME_MINUTES = 120;
    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwtEncoder;

    public AuthService(AccountRepository accounts, PasswordEncoder passwords, JwtEncoder jwtEncoder) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.jwtEncoder = jwtEncoder;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (accounts.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("Ya existe una cuenta con ese correo.");
        }

        Account account = accounts.save(new Account(
                request.name().trim(), email, passwords.encode(request.password()),
                "STUDENT", emptyToNull(request.phone()), emptyToNull(request.address())));
        return createSession(account);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String identifier = request.identifier().trim();
        Account account = accounts.findByEmailIgnoreCase(identifier)
                .or(() -> accounts.findByNameIgnoreCase(identifier))
                .orElse(null);
        if (account == null || !passwords.matches(request.password(), account.getPasswordHash())) {
            // El mismo texto evita revelar si una cuenta existe.
            throw ApiException.notFound("Alias o contraseña incorrectos.");
        }
        return createSession(account);
    }

    private AuthResponse createSession(Account account) {
        Instant issued = Instant.now();
        Instant expires = issued.plus(TOKEN_LIFETIME_MINUTES, ChronoUnit.MINUTES);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("aprendo-ia-jugando")
                .issuedAt(issued)
                .expiresAt(expires)
                .subject(account.getId().toString())
                .claim("roles", List.of(account.getRole()))
                .claim("email", account.getEmail())
                .claim("name", account.getName())
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).type("JWT").build(), claims)).getTokenValue();

        UserSummary user = new UserSummary(account.getId(), account.getName(), account.getEmail(),
                account.getRole(), account.getPhone(), account.getAddress());
        return new AuthResponse(token, "Bearer", TOKEN_LIFETIME_MINUTES * 60, user);
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}