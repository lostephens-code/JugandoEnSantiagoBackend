package cl.jugandoensantiago.learning.dto;
import jakarta.validation.constraints.NotBlank;
public record AssignTopicsRequest(@NotBlank String firstTopicId,@NotBlank String secondTopicId) {}