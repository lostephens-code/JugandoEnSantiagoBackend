package cl.jugandoensantiago.learning.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import cl.jugandoensantiago.learning.client.IdentityClient;
import cl.jugandoensantiago.learning.domain.*;
import cl.jugandoensantiago.learning.dto.*;
import cl.jugandoensantiago.shared.errors.ApiException;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import feign.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LearningServiceTest {
    private TopicRepository topics;
    private LearningAssignmentRepository assignments;
    private CapsuleRepository capsules;
    private IdentityClient identity;
    private LearningService service;

    @BeforeEach
    void setUp() {
        topics = mock(TopicRepository.class);
        assignments = mock(LearningAssignmentRepository.class);
        capsules = mock(CapsuleRepository.class);
        identity = mock(IdentityClient.class);
        service = new LearningService(topics, assignments, capsules, identity);
    }

    @Test
    void listsTopicsAlphabetically() {
        when(topics.findAll()).thenReturn(List.of(
                new Topic("z", "Zeta", "último"),
                new Topic("a", "Alfa", "primero")));

        assertEquals(List.of("Alfa", "Zeta"),
                service.listTopics().stream().map(TopicDto::name).toList());
    }

    @Test
    void assignsTwoDifferentExistingTopicsAfterIdentityValidation() {
        stubTwoTopics();
        when(identity.getUser(7L, "Bearer token")).thenReturn(
                new UserProfileDto(7L, "Ana", "ana@ejemplo.cl", "STUDENT", null, null));
        when(assignments.findAllByStudentId(7L)).thenReturn(List.of(
                new LearningAssignment(7L, "ia"),
                new LearningAssignment(7L, "robot")));

        List<AssignmentDto> result = service.assignTopics(
                7L, new AssignTopicsRequest("ia", "robot"), "Bearer token");

        assertEquals(2, result.size());
        verify(assignments).deleteAllByStudentId(7L);
        verify(assignments).saveAll(any());
    }

    @Test
    void rejectsDuplicateTopicPairWithoutCallingIdentity() {
        assertThrows(ApiException.class, () -> service.assignTopics(
                7L, new AssignTopicsRequest("ia", "ia"), "Bearer token"));
        verifyNoInteractions(identity);
    }

    @Test
    void rejectsUnknownTopicBeforeCallingIdentity() {
        when(topics.findById("missing")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> service.assignTopics(
                7L, new AssignTopicsRequest("missing", "other"), "Bearer token"));
        verifyNoInteractions(identity);
    }

    @Test
    void convertsUnknownStudentIntoNotFound() {
        stubTwoTopics();
        when(identity.getUser(7L, "Bearer token")).thenThrow(feignError(404));

        assertThrows(ApiException.class, () -> service.assignTopics(
                7L, new AssignTopicsRequest("ia", "robot"), "Bearer token"));
        verify(assignments, never()).saveAll(any());
    }

    @Test
    void convertsIdentityOutageIntoServiceUnavailable() {
        stubTwoTopics();
        when(identity.getUser(7L, "Bearer token")).thenThrow(feignError(503));

        assertThrows(ApiException.class, () -> service.assignTopics(
                7L, new AssignTopicsRequest("ia", "robot"), "Bearer token"));
        verify(assignments, never()).saveAll(any());
    }

    @Test
    void mapsDeletedTopicToFriendlyFallback() {
        when(assignments.findAllByStudentId(7L)).thenReturn(List.of(
                new LearningAssignment(7L, "gone")));
        when(topics.findById("gone")).thenReturn(Optional.empty());

        assertEquals("Tema eliminado", service.assignmentsFor(7L).getFirst().topicName());
    }

    @Test
    void includesPublicAndAssignedCapsulesButHidesOtherPrivateCapsules() {
        when(assignments.findAllByStudentId(7L)).thenReturn(List.of(
                new LearningAssignment(7L, "ia")));
        when(capsules.findAllByLocationId("plaza-armas")).thenReturn(List.of(
                capsule("ia", true),
                capsule("ia", false),
                capsule("robot", false)));

        List<CapsuleDto> result = service.listCapsules(7L, "plaza-armas");

        assertEquals(2, result.size());
        assertEquals(LearningService.INTRO_TEMPLATE, result.getFirst().introTemplate());
    }

    @Test
    void canListCapsulesAcrossLocationsWhenNoLocationFilterWasRequested() {
        when(assignments.findAllByStudentId(7L)).thenReturn(List.of());
        when(capsules.findAll()).thenReturn(List.of(capsule("ia", true)));

        assertEquals(1, service.listCapsules(7L, null).size());
    }

    @Test
    void savesCapsuleForExistingTopicAndReturnsStandardIntro() {
        when(topics.existsById("ia")).thenReturn(true);
        when(capsules.save(any(Capsule.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CapsuleDto result = service.publishCapsule(new CapsuleRequest(
                "plaza-armas", "ia", "Video", "GenCont", "desc",
                "https://example.cl/video.mp4", false, true));

        assertEquals("Video", result.title());
        assertEquals(LearningService.INTRO_TEMPLATE, result.introTemplate());
        assertFalse(result.publicAllowed());
    }

    @Test
    void rejectsMissingTopicAndNonSecureVideoUrl() {
        when(topics.existsById("missing")).thenReturn(false);
        assertThrows(ApiException.class, () -> service.publishCapsule(new CapsuleRequest(
                "plaza-armas", "missing", "Video", "Autor", "desc",
                "https://example.cl/v", false, true)));

        when(topics.existsById("ia")).thenReturn(true);
        assertThrows(ApiException.class, () -> service.publishCapsule(new CapsuleRequest(
                "plaza-armas", "ia", "Video", "Autor", "desc",
                "http://example.cl/v", false, true)));
    }

    private void stubTwoTopics() {
        when(topics.findById("ia")).thenReturn(Optional.of(new Topic("ia", "IA", "desc")));
        when(topics.findById("robot")).thenReturn(Optional.of(new Topic("robot", "Robótica", "desc")));
    }

    private Capsule capsule(String topic, boolean isPublic) {
        return new Capsule("plaza-armas", topic, "Cápsula", "Equipo", "desc",
                "https://example.cl/video", isPublic, true);
    }

    private FeignException feignError(int status) {
        Request request = Request.create(
                Request.HttpMethod.GET, "/api/users/7", Map.of(), null,
                StandardCharsets.UTF_8, new RequestTemplate());
        Response response = Response.builder().status(status).reason("simulated")
                .request(request).build();
        return FeignException.errorStatus("GET /api/users/7", response);
    }
}