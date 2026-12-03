package cl.jugandoensantiago.exploration.web;

import java.util.List;
import cl.jugandoensantiago.exploration.dto.GameEventDto;
import cl.jugandoensantiago.exploration.dto.ProgressDto;
import cl.jugandoensantiago.exploration.dto.RewardResponse;
import cl.jugandoensantiago.exploration.dto.ScanRequest;
import cl.jugandoensantiago.exploration.dto.ScanResponse;
import cl.jugandoensantiago.exploration.dto.SelfieRequest;
import cl.jugandoensantiago.exploration.service.AdventureService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/** Eventos del juego enviados por el usuario autenticado. */
@RestController
@RequestMapping("/api/adventures")
@Tag(name = "Progreso y recompensas")
public class AdventureController {
    private final AdventureService adventures;

    public AdventureController(AdventureService adventures) {
        this.adventures = adventures;
    }

    @PostMapping("/scans")
    @Operation(summary = "Resolver QR, guardar primer descubrimiento y recuperar cápsulas")
    public ScanResponse scan(
            @Valid @RequestBody ScanRequest request,
            @RequestHeader("Authorization") String authorization) {
        return adventures.scanQr(request.qrCode(), authorization);
    }

    @PostMapping("/selfies")
    @Operation(summary = "Registrar selfie turística y premiar una sola vez")
    public RewardResponse selfie(
            @Valid @RequestBody SelfieRequest request,
            @RequestHeader("Authorization") String authorization) {
        return adventures.captureSelfie(request.locationId(), authorization);
    }

    @PostMapping("/videos/{locationId}")
    @Operation(summary = "Agregar una cápsula vista al historial")
    public RewardResponse video(
            @PathVariable String locationId,
            @RequestHeader("Authorization") String authorization) {
        return adventures.recordVideo(locationId, authorization);
    }

    @GetMapping("/progress/me")
    @Operation(summary = "Consultar puntaje y progreso del jugador autenticado")
    public ProgressDto progress(@AuthenticationPrincipal Jwt jwt) {
        return adventures.progress(Long.parseLong(jwt.getSubject()));
    }

    @GetMapping("/history/me")
    @Operation(summary = "Consultar historial ordenado del jugador autenticado")
    public List<GameEventDto> history(@AuthenticationPrincipal Jwt jwt) {
        return adventures.history(Long.parseLong(jwt.getSubject()));
    }
}
