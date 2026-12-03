package cl.jugandoensantiago.learning.service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import cl.jugandoensantiago.learning.client.IdentityClient;
import cl.jugandoensantiago.learning.domain.*;
import cl.jugandoensantiago.learning.dto.*;
import cl.jugandoensantiago.shared.errors.ApiException;
import feign.FeignException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reglas del dominio educativo: catálogo, asignaciones únicas y publicación. */
@Service
public class LearningService {
 public static final String INTRO_TEMPLATE="Soy {{nombre alumno}} y te enseñaré a {{tema}}";
 private final TopicRepository topics;
 private final LearningAssignmentRepository assignments;
 private final CapsuleRepository capsules;
 private final IdentityClient identityClient;

 public LearningService(TopicRepository topics,LearningAssignmentRepository assignments,
   CapsuleRepository capsules,IdentityClient identityClient){
  this.topics=topics;this.assignments=assignments;this.capsules=capsules;this.identityClient=identityClient;
 }

 @Transactional(readOnly=true)
 public List<TopicDto> listTopics(){
  return topics.findAll().stream().sorted((a,b)->a.getName().compareToIgnoreCase(b.getName()))
   .map(t->new TopicDto(t.getId(),t.getName(),t.getDescription())).toList();
 }

 @Transactional(readOnly=true)
 public List<AssignmentDto> assignmentsFor(Long studentId){
  return assignments.findAllByStudentId(studentId).stream().map(a->new AssignmentDto(
   a.getStudentId(),a.getTopicId(),topics.findById(a.getTopicId()).map(Topic::getName).orElse("Tema eliminado"))).toList();
 }

 @Transactional
 public List<AssignmentDto> assignTopics(Long studentId,AssignTopicsRequest request,String bearerToken){
  if(request.firstTopicId().equals(request.secondTopicId()))
   throw ApiException.badRequest("Cada estudiante debe recibir dos temas distintos.");
  Topic first=topics.findById(request.firstTopicId()).orElseThrow(()->ApiException.notFound("No se encontró el primer tema."));
  Topic second=topics.findById(request.secondTopicId()).orElseThrow(()->ApiException.notFound("No se encontró el segundo tema."));
  try { identityClient.getUser(studentId,bearerToken); }
  catch(FeignException.NotFound ex){throw ApiException.notFound("No se encontró el estudiante.");}
  catch(FeignException ex){throw ApiException.unavailable("Identidad no está disponible para validar al estudiante.");}
  assignments.deleteAllByStudentId(studentId);
  assignments.saveAll(List.of(new LearningAssignment(studentId,first.getId()),new LearningAssignment(studentId,second.getId())));
  return assignmentsFor(studentId);
 }

 @Transactional(readOnly=true)
 public List<CapsuleDto> listCapsules(Long studentId,String locationId){
  Set<String> assigned=assignments.findAllByStudentId(studentId).stream().map(LearningAssignment::getTopicId).collect(Collectors.toSet());
  List<Capsule> source=locationId==null||locationId.isBlank()?capsules.findAll():capsules.findAllByLocationId(locationId);
  return source.stream().filter(c->c.isPublicAllowed()||assigned.contains(c.getTopicId())).map(this::toDto).toList();
 }

 @Transactional
 public CapsuleDto publishCapsule(CapsuleRequest request){
  if(!topics.existsById(request.topicId())) throw ApiException.notFound("No se encontró el tema de la cápsula.");
  if(!request.videoUrl().startsWith("https://")&&!request.videoUrl().startsWith("content://"))
   throw ApiException.badRequest("El video debe usar un enlace HTTPS o una URI local.");
  Capsule capsule=capsules.save(new Capsule(request.locationId().trim(),request.topicId().trim(),
   request.title().trim(),request.author().trim(),request.description().trim(),request.videoUrl().trim(),
   request.publicAllowed(),request.standardIntro()));
  return toDto(capsule);
 }

 private CapsuleDto toDto(Capsule c){
  return new CapsuleDto(c.getId(),c.getLocationId(),c.getTopicId(),c.getTitle(),c.getAuthor(),c.getDescription(),
   c.getVideoUrl(),c.isPublicAllowed(),c.isStandardIntro(),INTRO_TEMPLATE);
 }
}