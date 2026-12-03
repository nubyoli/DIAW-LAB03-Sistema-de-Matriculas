package com.example.backend_enrollment.service;
import com.example.backend_enrollment.dto.Entradas.*;
import com.example.backend_enrollment.model.*;
import com.example.backend_enrollment.repository.SemestreRepository;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;
import static com.example.backend_enrollment.service.CadastroService.rejeitar;
import static com.example.backend_enrollment.model.Matricula.Situacao.*;
import static com.example.backend_enrollment.model.Matricula.Tipo.*;

@Service
public class MatriculaService {
    private final SemestreRepository repository;
    private final CadastroService cadastros;
    private final CobrancaService cobranca;
    private final Clock clock;
    public MatriculaService(SemestreRepository r, CadastroService c, CobrancaService b, Clock clock) { repository=r; cadastros=c; cobranca=b; this.clock=clock; }
    public List<Semestre> listar() { return repository.findAll().stream().sorted(Comparator.comparing((Semestre s) -> s.nome).reversed()).toList(); }
    public Semestre buscar(String id) { return repository.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND,"Semestre não encontrado.")); }
    public boolean aberto(Semestre s) { LocalDate hoje=LocalDate.now(clock); return !s.encerrado && !hoje.isBefore(s.inicio) && !hoje.isAfter(s.fim); }
    public long inscritos(Semestre s, String disciplinaId) { return s.matriculas.stream().filter(m -> m.disciplinaId.equals(disciplinaId) && m.situacao != CANCELADA).count(); }
    public long confirmados(Semestre s, String disciplinaId) { return s.matriculas.stream().filter(m -> m.disciplinaId.equals(disciplinaId) && m.situacao == CONFIRMADA).count(); }
    public Semestre salvarSemestre(String id, SemestreInput v) {
        if (v.fim().isBefore(v.inicio())) rejeitar("A data final deve ser igual ou posterior à inicial.");
        if (new HashSet<>(v.disciplinaIds()).size() != v.disciplinaIds().size()) rejeitar("Não repita disciplinas no currículo.");
        v.disciplinaIds().forEach(cadastros::disciplina);
        Semestre s=id == null ? new Semestre() : buscar(id);
        if (id != null && (s.encerrado || !s.matriculas.isEmpty())) rejeitar("Currículo com matrículas ou encerrado não pode ser alterado.");
        if (listar().stream().anyMatch(outro -> !outro.id.equals(id) && outro.nome.equals(v.nome()))) rejeitar("Semestre já cadastrado.");
        s.nome=v.nome(); s.inicio=v.inicio(); s.fim=v.fim(); s.disciplinaIds=new ArrayList<>(v.disciplinaIds());
        return repository.save(s);
    }
    public Semestre matricular(String semestreId, Usuario aluno, Selecao selecao) {
        Semestre s=buscar(semestreId);
        if (!aberto(s)) rejeitar("O período de matrículas está fechado.");
        if (selecao.obrigatorias().size()>4 || selecao.alternativas().size()>2) rejeitar("Selecione até 4 obrigatórias e 2 alternativas.");
        List<String> todas=new ArrayList<>(selecao.obrigatorias()); todas.addAll(selecao.alternativas());
        if (new HashSet<>(todas).size()!=todas.size()) rejeitar("Uma disciplina não pode ser selecionada mais de uma vez.");
        if (selecao.obrigatorias().isEmpty() && !selecao.alternativas().isEmpty()) rejeitar("Selecione ao menos uma disciplina de primeira opção.");
        for (String id:todas) {
            if (!s.disciplinaIds.contains(id) || !Objects.equals(cadastros.disciplina(id).cursoId,aluno.cursoId)) rejeitar("Selecione disciplinas do currículo do seu curso.");
            long outros=s.matriculas.stream().filter(m -> m.disciplinaId.equals(id) && !m.alunoId.equals(aluno.id) && m.situacao!=CANCELADA).count();
            if (outros>=60) rejeitar("Uma das disciplinas está lotada (60 alunos). Atualize sua seleção.");
        }
        List<Matricula> anteriores=s.matriculas.stream().filter(m -> m.alunoId.equals(aluno.id)).toList();
        boolean igual=anteriores.stream().noneMatch(m -> m.situacao==CANCELADA)
            && anteriores.stream().filter(m -> m.tipo==OBRIGATORIA).map(m -> m.disciplinaId).toList().equals(selecao.obrigatorias())
            && anteriores.stream().filter(m -> m.tipo==ALTERNATIVA).map(m -> m.disciplinaId).toList().equals(selecao.alternativas());
        if (igual) return s;
        s.matriculas.removeIf(m -> m.alunoId.equals(aluno.id));
        selecao.obrigatorias().forEach(id -> s.matriculas.add(new Matricula(aluno.id,id,OBRIGATORIA)));
        selecao.alternativas().forEach(id -> s.matriculas.add(new Matricula(aluno.id,id,ALTERNATIVA)));
        cobranca.notificar(s,aluno.id,todas.isEmpty()?"CANCELAMENTO":"MATRICULA_ATUALIZADA");
        // @Version impede sobrelotação e perda de alterações em requisições simultâneas.
        return repository.save(s);
    }
    public Semestre encerrar(String id) {
        Semestre s=buscar(id);
        if (s.encerrado) return s;
        if (LocalDate.now(clock).isBefore(s.inicio)) rejeitar("O período ainda não começou.");
        // Reservas não ativam turmas: o mínimo considera matrículas de primeira opção.
        s.canceladas=s.disciplinaIds.stream().filter(d -> confirmados(s,d)<3).toList();
        Map<String,Integer> substituicoes=new LinkedHashMap<>();
        for (Matricula m:s.matriculas) {
            if (s.canceladas.contains(m.disciplinaId) && m.situacao!=CANCELADA) {
                if (m.situacao==CONFIRMADA) substituicoes.merge(m.alunoId,1,Integer::sum);
                m.situacao=CANCELADA;
            }
        }
        for (Matricula m:s.matriculas) {
            int faltantes=substituicoes.getOrDefault(m.alunoId,0);
            if (faltantes>0 && m.situacao==RESERVA && !s.canceladas.contains(m.disciplinaId) && confirmados(s,m.disciplinaId)<60) {
                m.situacao=CONFIRMADA; substituicoes.put(m.alunoId,faltantes-1);
            }
        }
        s.encerrado=true;
        s.matriculas.stream().map(m -> m.alunoId).distinct().forEach(aluno -> cobranca.notificar(s,aluno,"ENCERRAMENTO"));
        return repository.save(s);
    }
    @Scheduled(fixedDelay=60000)
    public void encerrarVencidos() {
        for (Semestre s:listar()) if (!s.encerrado && LocalDate.now(clock).isAfter(s.fim)) {
            try { encerrar(s.id); } catch (OptimisticLockingFailureException ignored) { /* próxima execução repete com dados novos */ }
        }
    }
}
