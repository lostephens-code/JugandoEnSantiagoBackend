package cl.jugandoensantiago.identity.web;

import cl.jugandoensantiago.identity.domain.Account;
import cl.jugandoensantiago.identity.domain.AccountRepository;
import cl.jugandoensantiago.identity.dto.UserSummary;
import cl.jugandoensantiago.shared.errors.ApiException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Perfil del token actual y consulta administrativa para los otros servicios. */
@RestController
@RequestMapping("/api/users")
@Tag(name = "Perfiles")
public class UserController {
    private final AccountRepository accounts;

    public UserController(AccountRepository accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/me")
    @Operation(summary = "Consultar el perfil asociado al token")
    public UserSummary me(@AuthenticationPrincipal Jwt jwt) {
        return toSummary(find(jwt.getSubject()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CONTENT_CREATOR')")
    @Operation(summary = "Consultar un perfil para administración de contenidos")
    public UserSummary byId(@PathVariable Long id) {
        return toSummary(find(id.toString()));
    }

    private Account find(String rawId) {
        try {
            long id = Long.parseLong(rawId);
            return accounts.findById(id).orElseThrow(() -> ApiException.notFound("No se encontró el perfil."));
        } catch (NumberFormatException exception) {
            throw ApiException.notFound("No se encontró el perfil.");
        }
    }

    private UserSummary toSummary(Account account) {
        return new UserSummary(account.getId(), account.getName(), account.getEmail(),
                account.getRole(), account.getPhone(), account.getAddress());
    }
}
