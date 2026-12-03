package com.example.backend_enrollment.service;
import com.example.backend_enrollment.model.*;
import org.springframework.stereotype.Service;
@Service
public class CobrancaService {
    // Caixa de entrada do simulador: salva atomicamente junto da matrícula.
    // Nenhum serviço financeiro externo foi especificado pelo enunciado.
    public void notificar(Semestre s, String alunoId, String motivo) {
        NotificacaoCobranca n = new NotificacaoCobranca(); n.alunoId=alunoId; n.motivo=motivo;
        n.disciplinas=s.matriculas.stream().filter(m -> m.alunoId.equals(alunoId) && m.situacao == Matricula.Situacao.CONFIRMADA).map(m -> m.disciplinaId).toList();
        s.notificacoes.add(n);
    }
}
