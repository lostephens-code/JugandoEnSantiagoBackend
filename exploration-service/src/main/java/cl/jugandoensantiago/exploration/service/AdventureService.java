package cl.jugandoensantiago.exploration.service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import cl.jugandoensantiago.exploration.client.IdentityClient;
import cl.jugandoensantiago.exploration.client.LearningClient;
import cl.jugandoensantiago.exploration.domain.GameEvent;
import cl.jugandoensantiago.exploration.domain.GameEventRepository;
import cl.jugandoensantiago.exploration.domain.Location;
import cl.jugandoensantiago.exploration.domain.LocationRepository;
import cl.jugandoensantiago.exploration.dto.CapsuleDto;
import cl.jugandoensantiago.exploration.dto.CreateLocationRequest;
import cl.jugandoensantiago.exploration.dto.GameEventDto;
import cl.jugandoensantiago.exploration.dto.LocationDto;
import cl.jugandoensantiago.exploration.dto.ProgressDto;
import cl.jugandoensantiago.exploration.dto.RewardResponse;
import cl.jugandoensantiago.exploration.dto.ScanResponse;
import cl.jugandoensantiago.exploration.dto.StudentProfileDto;
import cl.jugandoensantiago.shared.errors.ApiException;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reglas del recorrido: puntos únicos, premios idempotentes e historial por jugador. */
@Service
public class AdventureService {
    private static final Logger log = LoggerFactory.getLogger(AdventureService.class);
    private static final int QR_REWARD = 10;
    private static final int TOURIST_SELFIE_REWARD = 100;

    private final LocationRepository locations;
    private final GameEventRepository events;
    private final IdentityClient identity;
    private final LearningClient learning;

    public AdventureService(LocationRepository locations, GameEventRepository events,
                            IdentityClient identity, LearningClient learning) {
        this.locations = locations;
        this.events = events;
        this.identity = identity;
        this.learning = learning;
    }

    @Transactional(readOnly = true)
    public List<LocationDto> listLocations() {
        return locations.findAll().stream().map(LocationDto::from).toList();
    }

    @Transactional
    public LocationDto createLocation(CreateLocationRequest request) {
        String normalizedCode = request.codigoQr().trim().toUpperCase(Locale.ROOT);
        if (locations.existsByQrCodeIgnoreCase(normalizedCode)) {
            throw ApiException.conflict("Ese código QR ya está asignado a un lugar.");
        }
        Location location = new Location(
                request.id().trim(), normalizedCode, request.nombre().trim(), request.barrio().trim(),
                request.descripcion().trim(), request.categoria().trim(), request.latitud(),
                request.longitud(), request.turistico(), request.videoTitulo().trim(), request.videoUrl().trim());
        return LocationDto.from(locations.save(location));
    }

    @Transactional
    public ScanResponse scanQr(String rawCode, String bearerToken) {
        StudentProfileDto student = requireStudent(bearerToken);
        String code = rawCode.trim().toUpperCase(Locale.ROOT);
        Location location = locations.findByQrCodeIgnoreCase(code)
                .orElseThrow(() -> ApiException.notFound("El QR no pertenece a un punto registrado."));

        boolean firstVisit = !events.existsByUserIdAndLocationIdAndType(
                student.id(), location.getId(), "QR");
        int awarded = firstVisit ? QR_REWARD : 0;
        if (firstVisit) {
            events.save(new GameEvent(student.id(), location.getId(), "QR", "QR escaneado",
                    location.getName(), awarded, Instant.now()));
        }

        List<CapsuleDto> matchingCapsules = findCapsules(location.getId(), bearerToken);
        String message = firstVisit
                ? "¡Punto descubierto! Ganaste 10 puntos."
                : "Este jugador ya descubrió este punto.";
        return new ScanResponse(LocationDto.from(location), firstVisit, awarded,
                totalPoints(student.id()), matchingCapsules, message);
    }

    @Transactional
    public RewardResponse captureSelfie(String locationId, String bearerToken) {
        StudentProfileDto student = requireStudent(bearerToken);
        Location location = locations.findById(locationId)
                .orElseThrow(() -> ApiException.notFound("No se encontró el lugar."));
        if (!location.isTourist()) {
            throw ApiException.badRequest("Este punto no entrega recompensa por selfie turística.");
        }

        boolean firstTime = !events.existsByUserIdAndLocationIdAndType(
                student.id(), location.getId(), "SELFIE");
        int awarded = firstTime ? TOURIST_SELFIE_REWARD : 0;
        if (firstTime) {
            events.save(new GameEvent(student.id(), location.getId(), "SELFIE", "Selfie turística",
                    location.getName(), awarded, Instant.now()));
        }
        String message = firstTime ? "¡Selfie registrada! Ganaste 100 puntos." : "La selfie ya había sido registrada.";
        return new RewardResponse(location.getId(), "SELFIE", firstTime, awarded,
                totalPoints(student.id()), message);
    }

    @Transactional
    public RewardResponse recordVideo(String locationId, String bearerToken) {
        StudentProfileDto student = requireStudent(bearerToken);
        Location location = locations.findById(locationId)
                .orElseThrow(() -> ApiException.notFound("No se encontró el lugar."));
        boolean firstTime = !events.existsByUserIdAndLocationIdAndType(
                student.id(), location.getId(), "VIDEO");
        if (firstTime) {
            events.save(new GameEvent(student.id(), location.getId(), "VIDEO", "Video visto",
                    location.getVideoTitle(), 0, Instant.now()));
        }
        return new RewardResponse(location.getId(), "VIDEO", firstTime, 0,
                totalPoints(student.id()), firstTime ? "Reproducción registrada." : "El video ya estaba en tu historial.");
    }

    @Transactional(readOnly = true)
    public ProgressDto progress(Long userId) {
        List<GameEvent> userEvents = events.findAllByUserId(userId);
        Set<String> discovered = userEvents.stream()
                .filter(event -> "QR".equals(event.getType()))
                .map(GameEvent::getLocationId)
                .collect(Collectors.toSet());
        int total = userEvents.stream().mapToInt(GameEvent::getPoints).sum();
        return new ProgressDto(userId, total, count(userEvents, "QR"), count(userEvents, "VIDEO"),
                count(userEvents, "SELFIE"), discovered.size());
    }

    @Transactional(readOnly = true)
    public List<GameEventDto> history(Long userId) {
        return events.findAllByUserIdOrderByOccurredAtDesc(userId).stream()
                .map(GameEventDto::from).toList();
    }

    private StudentProfileDto requireStudent(String bearerToken) {
        try {
            StudentProfileDto user = identity.currentUser(bearerToken);
            if (!"STUDENT".equals(user.role())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Solo los estudiantes pueden registrar progreso.");
            }
            return user;
        } catch (FeignException exception) {
            if (exception.status() == 401 || exception.status() == 403) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "La sesión no es válida o venció.");
            }
            if (exception.status() == 404) {
                throw ApiException.notFound("No se encontró el perfil.");
            }
            throw ApiException.unavailable("Identidad no está disponible para validar la sesión.");
        }
    }

    private List<CapsuleDto> findCapsules(String locationId, String bearerToken) {
        try {
            return learning.capsulesAt(locationId, bearerToken);
        } catch (FeignException exception) {
            log.warn("Aprendizaje no respondió para el punto {}. El QR se registra sin cápsula.", locationId);
            return List.of();
        }
    }

    private int totalPoints(Long userId) {
        return events.findAllByUserId(userId).stream().mapToInt(GameEvent::getPoints).sum();
    }

    private int count(List<GameEvent> userEvents, String type) {
        return (int) userEvents.stream().filter(event -> type.equals(event.getType())).count();
    }
}