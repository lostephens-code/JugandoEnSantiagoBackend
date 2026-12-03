package cl.jugandoensantiago.learning.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
/** Campos de publicación de una cápsula educativa. */
public record CapsuleRequest(@NotBlank @Size(max=80) String locationId,
 @NotBlank @Size(max=80) String topicId,@NotBlank @Size(max=140) String title,
 @NotBlank @Size(max=100) String author,@NotBlank @Size(max=500) String description,
 @NotBlank @Size(max=700) String videoUrl,boolean publicAllowed,boolean standardIntro) {}