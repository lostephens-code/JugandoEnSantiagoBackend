package cl.jugandoensantiago.identity.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import cl.jugandoensantiago.identity.domain.Account;
import cl.jugandoensantiago.identity.domain.AccountRepository;
import cl.jugandoensantiago.identity.dto.AuthResponse;
import cl.jugandoensantiago.identity.dto.LoginRequest;
import cl.jugandoensantiago.identity.dto.RegisterRequest;
import cl.jugandoensantiago.shared.errors.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

class AuthServiceTest {
    private AccountRepository accounts;
    private PasswordEncoder passwords;
    private JwtEncoder jwtEncoder;
    private AuthService service;

    @BeforeEach
    void setUp() {
        accounts = mock(AccountRepository.class);
        passwords = mock(PasswordEncoder.class);
        jwtEncoder = mock(JwtEncoder.class);
        service = new AuthService(accounts, passwords, jwtEncoder);
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(
                Jwt.withTokenValue("signed-token").header("alg", "HS256").subject("1").build());
    }

    @Test
    void registerNormalizesEmailAndStoresOnlyHash() {
        when(accounts.existsByEmailIgnoreCase("ana@example.cl")).thenReturn(false);
        when(passwords.encode("claveSegura123")).thenReturn("$2a$12$hash");
        when(accounts.save(any(Account.class))).thenAnswer(invocation -> {
            Account account = invocation.getArgument(0);
            var id = Account.class.getDeclaredField("id");
            id.setAccessible(true);
            id.set(account, 1L);
            return account;
        });

        AuthResponse response = service.register(new RegisterRequest(
                " Ana ", "ANA@EXAMPLE.CL ", "claveSegura123", "", " Santiago "));

        assertEquals("signed-token", response.accessToken());
        assertEquals("ana@example.cl", response.user().email());
        assertEquals("STUDENT", response.user().role());
        verify(passwords).encode("claveSegura123");
        verify(accounts).save(any(Account.class));
    }

    @Test
    void registrationRejectsExistingEmailBeforeHashing() {
        when(accounts.existsByEmailIgnoreCase("ana@example.cl")).thenReturn(true);

        assertThrows(ApiException.class, () -> service.register(new RegisterRequest(
                "Ana", "ANA@EXAMPLE.CL", "claveSegura123", null, null)));
        verifyNoInteractions(passwords);
        verify(accounts, never()).save(any());
    }

    @Test
    void loginAcceptsCorrectPassword() {
        Account account = accountWithId(2L, "STUDENT");
        when(accounts.findByEmailIgnoreCase("ana@example.cl")).thenReturn(java.util.Optional.of(account));
        when(passwords.matches("claveSegura123", "hash")).thenReturn(true);

        assertEquals(2L, service.login(new LoginRequest(" ana@example.cl ", "claveSegura123")).user().id());
    }

    @Test
    void loginHidesWhetherAccountOrPasswordWasWrong() {
        when(accounts.findByEmailIgnoreCase("unknown@example.cl")).thenReturn(java.util.Optional.empty());
        assertThrows(ApiException.class, () -> service.login(new LoginRequest("unknown@example.cl", "wrong")));

        Account account = accountWithId(3L, "STUDENT");
        when(accounts.findByEmailIgnoreCase("ana@example.cl")).thenReturn(java.util.Optional.of(account));
        when(passwords.matches("wrong", "hash")).thenReturn(false);
        assertThrows(ApiException.class, () -> service.login(new LoginRequest("ana@example.cl", "wrong")));
    }

    private Account accountWithId(Long id, String role) {
        Account account = new Account("Ana", "ana@example.cl", "hash", role, null, null);
        try {
            var field = Account.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(account, id);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
        return account;
    }
}