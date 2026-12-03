package com.example.backend_enrollment.model;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
@Document("disciplinas")
public class Disciplina {
    @Id public String id;
    @Indexed(unique = true) public String codigo;
    public String nome;
    public int creditos;
    public String cursoId;
    public String professorId;
}
