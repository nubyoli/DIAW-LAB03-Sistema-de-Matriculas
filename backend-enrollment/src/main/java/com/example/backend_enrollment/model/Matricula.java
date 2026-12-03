package com.example.backend_enrollment.model;
public class Matricula {
    public String alunoId;
    public String disciplinaId;
    public Tipo tipo;
    public Situacao situacao = Situacao.CONFIRMADA;
    public enum Tipo { OBRIGATORIA, ALTERNATIVA }
    public enum Situacao { CONFIRMADA, RESERVA, CANCELADA }
    public Matricula() {}
    public Matricula(String alunoId, String disciplinaId, Tipo tipo) {
        this.alunoId = alunoId; this.disciplinaId = disciplinaId; this.tipo = tipo;
        this.situacao = tipo == Tipo.ALTERNATIVA ? Situacao.RESERVA : Situacao.CONFIRMADA;
    }
}
