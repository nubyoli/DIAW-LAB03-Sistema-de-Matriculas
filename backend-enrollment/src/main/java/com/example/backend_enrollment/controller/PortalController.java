package com.example.backend_enrollment.controller;
import com.example.backend_enrollment.dto.Entradas.*;
import com.example.backend_enrollment.model.*;
import com.example.backend_enrollment.service.*;
import java.security.Principal;
import java.util.*;
import jakarta.validation.Valid;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.FORBIDDEN;

@RestController
@RequestMapping("/api")
public class PortalController {
    private final CadastroService cadastros;
    private final MatriculaService matriculas;
    public PortalController(CadastroService c, MatriculaService m) { cadastros=c; matriculas=m; }
    @GetMapping("/auth/csrf") public Map<String,String> csrf(CsrfToken token) { return Map.of("token",token.getToken(),"headerName",token.getHeaderName()); }
    @GetMapping("/auth/me") public Usuario eu(Principal p) { return cadastros.porLogin(p.getName()); }
    @GetMapping("/catalogo") public Map<String,Object> catalogo() {
        return Map.of("cursos",cadastros.cursos.findAll(),"disciplinas",cadastros.disciplinas.findAll(),
            "professores",cadastros.usuarios.findAll().stream().filter(u -> u.perfil==Usuario.Perfil.PROFESSOR).map(u -> Map.of("id",u.id,"nome",u.nome)).toList());
    }
    @GetMapping("/semestres") public List<Map<String,Object>> semestres() { return matriculas.listar().stream().map(this::resumo).toList(); }
    private Map<String,Object> resumo(Semestre s) {
        Map<String,Object> r=new LinkedHashMap<>();
        r.put("id",s.id); r.put("nome",s.nome); r.put("inicio",s.inicio); r.put("fim",s.fim); r.put("encerrado",s.encerrado); r.put("aberto",matriculas.aberto(s));
        r.put("disciplinaIds",s.disciplinaIds); r.put("canceladas",s.canceladas);
        r.put("ofertas",s.disciplinaIds.stream().map(id -> Map.of("disciplinaId",id,"inscritos",matriculas.inscritos(s,id),"confirmados",matriculas.confirmados(s,id))).toList()); return r;
    }
    @GetMapping("/aluno/semestres/{id}/matriculas") public Map<String,Object> minhas(@PathVariable String id, Principal p) {
        Semestre s=matriculas.buscar(id); String aluno=cadastros.porLogin(p.getName()).id;
        return Map.of("matriculas",s.matriculas.stream().filter(m -> m.alunoId.equals(aluno)).toList(),"notificacoes",s.notificacoes.stream().filter(n -> n.alunoId.equals(aluno)).toList());
    }
    @PutMapping("/aluno/semestres/{id}/matriculas") public Map<String,Object> matricular(@PathVariable String id, @Valid @RequestBody Selecao v, Principal p) {
        matriculas.matricular(id,cadastros.porLogin(p.getName()),v); return minhas(id,p);
    }
    @GetMapping("/professor/semestres/{id}/disciplinas/{disciplinaId}/alunos") public List<Map<String,String>> alunos(@PathVariable String id,@PathVariable String disciplinaId,Principal p) {
        if (!cadastros.disciplina(disciplinaId).professorId.equals(cadastros.porLogin(p.getName()).id)) throw new ResponseStatusException(FORBIDDEN,"Consulte apenas suas turmas.");
        return matriculas.buscar(id).matriculas.stream().filter(m -> m.disciplinaId.equals(disciplinaId) && m.situacao!=Matricula.Situacao.CANCELADA)
            .map(m -> { Usuario u=cadastros.usuario(m.alunoId); return Map.of("id",u.id,"nome",u.nome,"identificacao",u.identificacao,"curso",cadastros.curso(u.cursoId).nome,"situacao",m.situacao.name()); }).toList();
    }
    @GetMapping("/secretaria/usuarios") public List<Usuario> usuarios() { return cadastros.usuarios.findAll(); }
    @PostMapping("/secretaria/usuarios") public Usuario criarUsuario(@Valid @RequestBody UsuarioInput v) { return cadastros.salvarUsuario(null,v); }
    @PutMapping("/secretaria/usuarios/{id}") public Usuario atualizarUsuario(@PathVariable String id,@Valid @RequestBody UsuarioInput v) { return cadastros.salvarUsuario(id,v); }
    @DeleteMapping("/secretaria/usuarios/{id}") public void excluirUsuario(@PathVariable String id,Principal p) { cadastros.excluirUsuario(id,p.getName()); }
    @PostMapping("/secretaria/cursos") public Curso criarCurso(@Valid @RequestBody CursoInput v) { return cadastros.salvarCurso(null,v); }
    @PutMapping("/secretaria/cursos/{id}") public Curso atualizarCurso(@PathVariable String id,@Valid @RequestBody CursoInput v) { return cadastros.salvarCurso(id,v); }
    @DeleteMapping("/secretaria/cursos/{id}") public void excluirCurso(@PathVariable String id) { cadastros.excluirCurso(id); }
    @PostMapping("/secretaria/disciplinas") public Disciplina criarDisciplina(@Valid @RequestBody DisciplinaInput v) { return cadastros.salvarDisciplina(null,v); }
    @PutMapping("/secretaria/disciplinas/{id}") public Disciplina atualizarDisciplina(@PathVariable String id,@Valid @RequestBody DisciplinaInput v) { return cadastros.salvarDisciplina(id,v); }
    @DeleteMapping("/secretaria/disciplinas/{id}") public void excluirDisciplina(@PathVariable String id) { cadastros.excluirDisciplina(id); }
    @PostMapping("/secretaria/semestres") public Map<String,Object> criarSemestre(@Valid @RequestBody SemestreInput v) { return resumo(matriculas.salvarSemestre(null,v)); }
    @PutMapping("/secretaria/semestres/{id}") public Map<String,Object> atualizarSemestre(@PathVariable String id,@Valid @RequestBody SemestreInput v) { return resumo(matriculas.salvarSemestre(id,v)); }
    @PostMapping("/secretaria/semestres/{id}/encerrar") public Map<String,Object> encerrar(@PathVariable String id) { return resumo(matriculas.encerrar(id)); }
    @GetMapping("/secretaria/semestres/{id}/cobrancas") public List<NotificacaoCobranca> cobrancas(@PathVariable String id) { return matriculas.buscar(id).notificacoes; }
}

