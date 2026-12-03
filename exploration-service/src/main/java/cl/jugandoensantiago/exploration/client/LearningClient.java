package cl.jugandoensantiago.exploration.client;
import java.util.List;
import cl.jugandoensantiago.exploration.dto.CapsuleDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
/** Solicita cápsulas a Aprendizaje usando el nombre lógico registrado en Eureka. */
@FeignClient(name="learning-service")
public interface LearningClient {
 @GetMapping("/api/learning/capsules/location/{locationId}")
 List<CapsuleDto> capsulesAt(@PathVariable("locationId") String locationId,
  @RequestHeader("Authorization") String bearerToken);
}