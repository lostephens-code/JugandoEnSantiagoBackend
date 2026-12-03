package cl.jugandoensantiago.learning.web;

import java.util.List;
import cl.jugandoensantiago.learning.dto.AssignTopicsRequest;
import cl.jugandoensantiago.learning.dto.AssignmentDto;
import cl.jugandoensantiago.learning.dto.CapsuleDto;
import cl.jugandoensantiago.learning.dto.CapsuleRequest;
import cl.jugandoensantiago.learning.dto.TopicDto;
import cl.jugandoensantiago.learning.service.LearningService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/** Contrato REST del servicio de temas y cápsulas. */
@RestController
@RequestMapping("/api/learning")
@Tag(name = "Aprendizaje")
public class LearningController {
    private final LearningService learning;

    public LearningController(LearningService learning) {
        this.learning = learning;
    }

    @GetMapping("/topics")
    @Operation(summary = "Listar los temas disponibles")
    public List<TopicDto> topics() {
        return learning.listTopics();
    }

    @GetMapping("/assignments/me")
    @Operation(summary = "Consultar los temas del estudiante autenticado")
    public List<AssignmentDto> myAssignments(@AuthenticationPrincipal Jwt jwt) {
        return learning.assignmentsFor(Long.parseLong(jwt.getSubject()));
    }

    @PutMapping("/assignments/{studentId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CONTENT_CREATOR')")
    @Operation(summary = "Asignar exactamente dos temas distintos a un estudiante")
    public List<AssignmentDto> assign(
            @PathVariable Long studentId,
            @Valid @RequestBody AssignTopicsRequest request,
            @RequestHeader("Authorization") String authorization) {
        return learning.assignTopics(studentId, request, authorization);
    }

    @GetMapping("/capsules")
    @Operation(summary = "Consultar cápsulas disponibles para el estudiante")
    public List<CapsuleDto> capsules(
            @RequestParam(required = false) String locationId,
            @AuthenticationPrincipal Jwt jwt) {
        return learning.listCapsules(Long.parseLong(jwt.getSubject()), locationId);
    }

    @GetMapping("/capsules/location/{locationId}")
    @Operation(summary = "Consulta interna usada por Exploración al resolver un QR")
    public List<CapsuleDto> capsulesForLocation(
            @PathVariable String locationId,
            @AuthenticationPrincipal Jwt jwt) {
        return learning.listCapsules(Long.parseLong(jwt.getSubject()), locationId);
    }

    @PostMapping("/capsules")
    @PreAuthorize("hasAnyRole('ADMIN', 'CONTENT_CREATOR')")
    @Operation(summary = "Publicar una cápsula educativa")
    public CapsuleDto createCapsule(@Valid @RequestBody CapsuleRequest request) {
        return learning.publishCapsule(request);
    }
}
