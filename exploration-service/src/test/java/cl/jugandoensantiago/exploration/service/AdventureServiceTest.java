package cl.jugandoensantiago.exploration.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import cl.jugandoensantiago.exploration.client.IdentityClient;
import cl.jugandoensantiago.exploration.client.LearningClient;
import cl.jugandoensantiago.exploration.domain.GameEvent;
import cl.jugandoensantiago.exploration.domain.GameEventRepository;
import cl.jugandoensantiago.exploration.domain.Location;
import cl.jugandoensantiago.exploration.domain.LocationRepository;
import cl.jugandoensantiago.exploration.dto.*;
import cl.jugandoensantiago.shared.errors.ApiException;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import feign.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AdventureServiceTest {
    private static final String TOKEN = "Bearer test-token";
    private static final Long PLAYER_ID = 12L;

    private LocationRepository locations;
    private GameEventRepository events;
    private IdentityClient identity;
    private LearningClient learning;
    private AdventureService service;

    @BeforeEach
    void setUp() {
        locations = mock(LocationRepository.class);
        events = mock(GameEventRepository.class);
        identity = mock(IdentityClient.class);
        learning = mock(LearningClient.class);
        service = new AdventureService(locations, events, identity, learning);
    }

    @Test
    void listsLocationsAsMobileDtos() {
        when(locations.findAll()).thenReturn(List.of(location(true)));

        assertEquals("Plaza de Armas", service.listLocations().getFirst().nombre());
    }

    @Test
    void createsNormalizedLocationAndRejectsDuplicateQr() {
        when(locations.existsByQrCodeIgnoreCase("SCL-NUEVO-001")).thenReturn(false, true);
        when(locations.save(any(Location.class))).thenAnswer(invocation -> invocation.getArgument(0));
        CreateLocationRequest request = new CreateLocationRequest(
                "nuevo", " scl-nuevo-001 ", "Nuevo", "Centro", "Descripción", "Museo",
                -33.44, -70.65, true, "Video", "https://example.cl/video");

        LocationDto saved = service.createLocation(request);

        assertEquals("SCL-NUEVO-001", saved.codigoQr());
        assertThrows(ApiException.class, () -> service.createLocation(request));
    }

    @Test
    void firstQrVisitAwardsTenPointsAndIncludesTheCapsuleFromLearning() {
        when(identity.currentUser(TOKEN)).thenReturn(player());
        when(locations.findByQrCodeIgnoreCase("SCL-PLAZA-001")).thenReturn(Optional.of(location(true)));
        when(events.existsByUserIdAndLocationIdAndType(PLAYER_ID, "plaza-armas", "QR")).thenReturn(false);
        when(events.save(any(GameEvent.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(events.findAllByUserId(PLAYER_ID)).thenReturn(List.of(event("QR", "plaza-armas", 10)));
        CapsuleDto capsule = new CapsuleDto(1L, "plaza-armas", "ia", "Intro", "GenCont",
                "desc", "https://example.cl/video", true, true, "Soy {{nombre alumno}} y te enseñaré a {{tema}}");
        when(learning.capsulesAt("plaza-armas", TOKEN)).thenReturn(List.of(capsule));

        ScanResponse result = service.scanQr(" scl-plaza-001 ", TOKEN);

        assertTrue(result.firstVisit());
        assertEquals(10, result.pointsAwarded());
        assertEquals(10, result.totalPoints());
        assertEquals(1, result.capsules().size());
        verify(events).save(any(GameEvent.class));
    }

    @Test
    void repeatedQrIsIdempotentAndLearningOutageDoesNotLoseTheScan() {
        when(identity.currentUser(TOKEN)).thenReturn(player());
        when(locations.findByQrCodeIgnoreCase("SCL-PLAZA-001")).thenReturn(Optional.of(location(true)));
        when(events.existsByUserIdAndLocationIdAndType(PLAYER_ID, "plaza-armas", "QR")).thenReturn(true);
        when(events.findAllByUserId(PLAYER_ID)).thenReturn(List.of(event("QR", "plaza-armas", 10)));
        when(learning.capsulesAt("plaza-armas", TOKEN)).thenThrow(feignError(503));

        ScanResponse result = service.scanQr("SCL-PLAZA-001", TOKEN);

        assertFalse(result.firstVisit());
        assertEquals(0, result.pointsAwarded());
        assertEquals(10, result.totalPoints());
        assertTrue(result.capsules().isEmpty());
        verify(events, never()).save(any());
    }

    @Test
    void rejectsQrThatIsNotRegistered() {
        when(identity.currentUser(TOKEN)).thenReturn(player());
        when(locations.findByQrCodeIgnoreCase("BAD-CODE")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> service.scanQr("BAD-CODE", TOKEN));
        verifyNoInteractions(learning);
    }

    @Test
    void deniesInvalidTokenAndNonStudentRole() {
        when(identity.currentUser(TOKEN)).thenThrow(feignError(401));
        assertThrows(ApiException.class, () -> service.scanQr("SCL-PLAZA-001", TOKEN));

        doReturn(new StudentProfileDto(
                99L, "Admin", "admin@example.cl", "ADMIN", null, null)).when(identity).currentUser(TOKEN);
        assertThrows(ApiException.class, () -> service.scanQr("SCL-PLAZA-001", TOKEN));
    }

    @Test
    void returnsServiceUnavailableWhenIdentityCannotBeReached() {
        when(identity.currentUser(TOKEN)).thenThrow(feignError(503));

        assertThrows(ApiException.class, () -> service.captureSelfie("plaza-armas", TOKEN));
    }

    @Test
    void awardsFirstSelfieAtTouristLocationOnce() {
        when(identity.currentUser(TOKEN)).thenReturn(player());
        when(locations.findById("plaza-armas")).thenReturn(Optional.of(location(true)));
        when(events.existsByUserIdAndLocationIdAndType(PLAYER_ID, "plaza-armas", "SELFIE")).thenReturn(false);
        when(events.save(any(GameEvent.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(events.findAllByUserId(PLAYER_ID)).thenReturn(List.of(event("SELFIE", "plaza-armas", 100)));

        RewardResponse result = service.captureSelfie("plaza-armas", TOKEN);

        assertTrue(result.firstTime());
        assertEquals(100, result.pointsAwarded());
        assertEquals(100, result.totalPoints());
    }

    @Test
    void repeatedSelfieDoesNotAwardAgainAndNonTouristPointRejectsSelfie() {
        when(identity.currentUser(TOKEN)).thenReturn(player());
        when(locations.findById("plaza-armas")).thenReturn(Optional.of(location(true)));
        when(events.existsByUserIdAndLocationIdAndType(PLAYER_ID, "plaza-armas", "SELFIE")).thenReturn(true);
        when(events.findAllByUserId(PLAYER_ID)).thenReturn(List.of(event("SELFIE", "plaza-armas", 100)));

        assertEquals(0, service.captureSelfie("plaza-armas", TOKEN).pointsAwarded());
        verify(events, never()).save(any());

        when(locations.findById("gam")).thenReturn(Optional.of(location(false)));
        assertThrows(ApiException.class, () -> service.captureSelfie("gam", TOKEN));
    }

    @Test
    void registersVideoOnlyOnceAndDoesNotChangeTheScore() {
        when(identity.currentUser(TOKEN)).thenReturn(player());
        when(locations.findById("plaza-armas")).thenReturn(Optional.of(location(true)));
        when(events.existsByUserIdAndLocationIdAndType(PLAYER_ID, "plaza-armas", "VIDEO"))
                .thenReturn(false, true);
        when(events.save(any(GameEvent.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(events.findAllByUserId(PLAYER_ID)).thenReturn(List.of());

        assertTrue(service.recordVideo("plaza-armas", TOKEN).firstTime());
        assertFalse(service.recordVideo("plaza-armas", TOKEN).firstTime());
        verify(events, times(1)).save(any(GameEvent.class));
    }

    @Test
    void summarizesCountsScoreAndUniqueDiscoveredPlaces() {
        when(events.findAllByUserId(PLAYER_ID)).thenReturn(List.of(
                event("QR", "plaza-armas", 10),
                event("SELFIE", "plaza-armas", 100),
                event("QR", "gam", 10),
                event("VIDEO", "gam", 0)));

        ProgressDto result = service.progress(PLAYER_ID);

        assertEquals(120, result.totalPoints());
        assertEquals(2, result.qrCount());
        assertEquals(1, result.videoCount());
        assertEquals(1, result.selfieCount());
        assertEquals(2, result.discoveredLocations());
    }

    @Test
    void returnsHistoryInRepositoryOrder() {
        GameEvent newest = event("QR", "plaza-armas", 10);
        when(events.findAllByUserIdOrderByOccurredAtDesc(PLAYER_ID)).thenReturn(List.of(newest));

        assertEquals("QR escaneado", service.history(PLAYER_ID).getFirst().title());
    }

    private StudentProfileDto player() {
        return new StudentProfileDto(PLAYER_ID, "Ana", "ana@example.cl", "STUDENT", null, null);
    }

    private Location location(boolean tourist) {
        return new Location(tourist ? "plaza-armas" : "gam",
                tourist ? "SCL-PLAZA-001" : "SCL-GAM-006",
                tourist ? "Plaza de Armas" : "GAM", "Centro", "Descripción", "Lugar",
                -33.4372, -70.6506, tourist, "Video", "https://example.cl/video");
    }

    private GameEvent event(String type, String locationId, int points) {
        return new GameEvent(PLAYER_ID, locationId, type, "QR escaneado", locationId,
                points, Instant.parse("2026-12-01T10:00:00Z"));
    }

    private FeignException feignError(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "/api/users/me", Map.of(),
                null, StandardCharsets.UTF_8, new RequestTemplate());
        Response response = Response.builder().status(status).reason("simulated").request(request).build();
        return FeignException.errorStatus("GET /api/users/me", response);
    }
}