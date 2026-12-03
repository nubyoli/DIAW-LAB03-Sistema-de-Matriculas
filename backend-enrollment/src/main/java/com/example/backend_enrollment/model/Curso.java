package com.example.backend_enrollment.model;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
@Document("cursos")
public class Curso {
    @Id public String id;
    public String nome;
    public int creditos;
}
