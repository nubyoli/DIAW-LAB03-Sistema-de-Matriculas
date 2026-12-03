package com.example.backend_enrollment.service;
import com.example.backend_enrollment.dto.Entradas.*;
import com.example.backend_enrollment.model.*;
import com.example.backend_enrollment.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
public class CadastroService {
    public final UsuarioRepository usuarios;
    public final CursoRepository cursos;
    public final DisciplinaRepository disciplinas;
    private final SemestreRepository semestres;
    private final PasswordEncoder encoder;
    public CadastroService(UsuarioRepository u, CursoRepository c, DisciplinaRepository d, SemestreRepository s, PasswordEncoder e) {
        usuarios=u; cursos=c; disciplinas=d; semestres=s; encoder=e;
    }
    public Usuario usuario(String id) { return usuarios.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND,"Usuário não encontrado.")); }
    public Usuario porLogin(String login) { return usuarios.findByLogin(login).orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED,"Sessão inválida.")); }
    public Curso curso(String id) { return cursos.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND,"Curso não encontrado.")); }
    public Disciplina disciplina(String id) { return disciplinas.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND,"Disciplina não encontrada.")); }
    public Usuario salvarUsuario(String id, UsuarioInput v) {
        Usuario u = id == null ? new Usuario() : usuario(id);
        if (id != null && (u.perfil != v.perfil() || !u.login.equals(v.login()))) rejeitar("O perfil e o login não podem ser alterados.");
        if (v.perfil() == Usuario.Perfil.ALUNO) {
            if (v.cursoId() == null) rejeitar("Informe o curso do aluno.");
            curso(v.cursoId());
            if (id != null && !v.cursoId().equals(u.cursoId) && semestres.findAll().stream().anyMatch(s -> s.matriculas.stream().anyMatch(m -> m.alunoId.equals(id)))) rejeitar("Aluno com histórico de matrículas não pode trocar de curso.");
        }
        if (usuarios.findAll().stream().anyMatch(outro -> !outro.id.equals(id) && outro.perfil == v.perfil() && outro.identificacao.equals(v.identificacao().trim()))) rejeitar("Identificação já cadastrada neste perfil.");
        if (v.senha() != null && !v.senha().isEmpty()) {
            if (v.senha().length() < 8 || v.senha().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) rejeitar("A senha deve ter no mínimo 8 caracteres e no máximo 72 bytes.");
            u.senha = encoder.encode(v.senha());
        } else if (id == null) rejeitar("Informe uma senha de pelo menos 8 caracteres.");
        u.nome=v.nome().trim(); u.login=v.login(); u.perfil=v.perfil(); u.identificacao=v.identificacao().trim();
        u.cursoId=v.perfil() == Usuario.Perfil.ALUNO ? v.cursoId() : null; u.departamento=v.departamento();
        return usuarios.save(u);
    }
    public Curso salvarCurso(String id, CursoInput v) {
        Curso c = id == null ? new Curso() : curso(id); c.nome=v.nome().trim(); c.creditos=v.creditos(); return cursos.save(c);
    }
    public Disciplina salvarDisciplina(String id, DisciplinaInput v) {
        curso(v.cursoId());
        if (usuario(v.professorId()).perfil != Usuario.Perfil.PROFESSOR) rejeitar("Selecione um professor.");
        Disciplina d = id == null ? new Disciplina() : disciplina(id);
        if (id != null && semestres.findAll().stream().anyMatch(s -> s.disciplinaIds.contains(id))) rejeitar("Disciplina presente em um currículo não pode ser alterada. Cadastre uma nova versão.");
        d.codigo=v.codigo().trim(); d.nome=v.nome().trim(); d.creditos=v.creditos(); d.cursoId=v.cursoId(); d.professorId=v.professorId();
        return disciplinas.save(d);
    }
    public void excluirUsuario(String id, String loginAtual) {
        Usuario u=usuario(id);
        if (u.login.equals(loginAtual)) rejeitar("Você não pode excluir seu próprio acesso.");
        if (disciplinas.findAll().stream().anyMatch(d -> id.equals(d.professorId)) || semestres.findAll().stream().anyMatch(s -> s.matriculas.stream().anyMatch(m -> m.alunoId.equals(id)) || s.notificacoes.stream().anyMatch(n -> n.alunoId.equals(id)))) rejeitar("Usuário vinculado a disciplinas, matrículas ou cobranças não pode ser excluído.");
        usuarios.deleteById(id);
    }
    public void excluirCurso(String id) {
        curso(id);
        if (disciplinas.findAll().stream().anyMatch(d -> id.equals(d.cursoId)) || usuarios.findAll().stream().anyMatch(u -> id.equals(u.cursoId))) rejeitar("Curso possui vínculos e não pode ser excluído.");
        cursos.deleteById(id);
    }
    public void excluirDisciplina(String id) {
        disciplina(id);
        if (semestres.findAll().stream().anyMatch(s -> s.disciplinaIds.contains(id))) rejeitar("Disciplina presente no currículo não pode ser excluída.");
        disciplinas.deleteById(id);
    }
    public static void rejeitar(String mensagem) { throw new ResponseStatusException(CONFLICT,mensagem); }
}
