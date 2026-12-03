package com.example.backend_enrollment.model;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
public class NotificacaoCobranca {
    public String id = UUID.randomUUID().toString();
    public String alunoId;
    public Instant criadaEm = Instant.now();
    public String motivo;
    public List<String> disciplinas;
    public String destino = "SIMULADOR_LOCAL";
}
