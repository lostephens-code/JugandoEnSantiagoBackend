package cl.jugandoensantiago.learning.dto;
/** Android sustituye los marcadores del intro por nombre del jugador y tema. */
public record CapsuleDto(Long id,String locationId,String topicId,String title,String author,
 String description,String videoUrl,boolean publicAllowed,boolean standardIntro,String introTemplate) {}