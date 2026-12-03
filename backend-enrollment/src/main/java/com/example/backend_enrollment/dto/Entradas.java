package com.example.backend_enrollment.dto;
import java.time.LocalDate;
import java.util.List;
import jakarta.validation.constraints.*;
import com.example.backend_enrollment.model.Usuario.Perfil;
public final class Entradas {
    private Entradas() {}
    public record UsuarioInput(@NotBlank @Size(max=100) String nome,
        @NotBlank @Pattern(regexp="[a-z0-9._-]{3,60}") String login,
        @Size(max=72) String senha, @NotNull Perfil perfil,
        @NotBlank @Size(max=40) String identificacao, String cursoId, @Size(max=100) String departamento) {}
    public record CursoInput(@NotBlank @Size(max=100) String nome, @Min(1) @Max(1000) int creditos) {}
    public record DisciplinaInput(@NotBlank @Size(max=30) String codigo,
        @NotBlank @Size(max=100) String nome, @Min(1) @Max(100) int creditos,
        @NotBlank String cursoId, @NotBlank String professorId) {}
    public record SemestreInput(@NotBlank @Pattern(regexp="[0-9]{4}\\.[12]") String nome,
        @NotNull LocalDate inicio, @NotNull LocalDate fim,
        @NotEmpty List<@NotBlank String> disciplinaIds) {}
    public record Selecao(@NotNull @Size(max=4) List<@NotBlank String> obrigatorias,
        @NotNull @Size(max=2) List<@NotBlank String> alternativas) {}
}
