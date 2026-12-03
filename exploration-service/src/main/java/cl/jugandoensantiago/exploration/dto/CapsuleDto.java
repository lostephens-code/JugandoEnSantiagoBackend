package cl.jugandoensantiago.exploration.dto;
/** Versión compacta de la cápsula que devuelve Aprendizaje al resolver un QR. */
public record CapsuleDto(Long id,String locationId,String topicId,String title,String author,
 String description,String videoUrl,boolean publicAllowed,boolean standardIntro,String introTemplate) {}