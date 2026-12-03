package com.example.backend_enrollment.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("usuarios")
@CompoundIndex(name="perfil_identificacao", def="{'perfil':1,'identificacao':1}", unique=true)
public class Usuario {
    @Id public String id;
    public String nome;
    @Indexed(unique = true) public String login;
    @JsonIgnore public String senha;
    public Perfil perfil;
    public String identificacao;
    public String cursoId;
    public String departamento;
    public enum Perfil { ALUNO, PROFESSOR, SECRETARIA }
}
