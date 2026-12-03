package com.example.backend_enrollment.model;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;
@Document("semestres")
public class Semestre {
    @Id public String id;
    @Version public Long versao;
    @Indexed(unique = true) public String nome;
    public LocalDate inicio;
    public LocalDate fim;
    public boolean encerrado;
    public List<String> disciplinaIds = new ArrayList<>();
    public List<String> canceladas = new ArrayList<>();
    public List<Matricula> matriculas = new ArrayList<>();
    public List<NotificacaoCobranca> notificacoes = new ArrayList<>();
}
