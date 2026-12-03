package cl.jugandoensantiago.exploration.web;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Minimal public liveness endpoint used by the Android startup gate. */
@RestController
public class HealthController {
    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("service", "exploration", "status", "UP");
    }
}
