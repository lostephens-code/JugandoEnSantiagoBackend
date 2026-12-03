package cl.jugandoensantiago.learning.client;
import cl.jugandoensantiago.learning.dto.UserProfileDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
/** Comprueba en Identidad que el estudiante exista antes de asignarle temas. */
@FeignClient(name="identity-service")
public interface IdentityClient {
 @GetMapping("/api/users/{id}")
 UserProfileDto getUser(@PathVariable("id") Long id,@RequestHeader("Authorization") String bearerToken);
}