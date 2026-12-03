package cl.jugandoensantiago.exploration.client;
import cl.jugandoensantiago.exploration.dto.StudentProfileDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
/** Verifica la identidad y obtiene el ID real del jugador antes de guardar progreso. */
@FeignClient(name="identity-service")
public interface IdentityClient {
 @GetMapping("/api/users/me")
 StudentProfileDto currentUser(@RequestHeader("Authorization") String bearerToken);
}