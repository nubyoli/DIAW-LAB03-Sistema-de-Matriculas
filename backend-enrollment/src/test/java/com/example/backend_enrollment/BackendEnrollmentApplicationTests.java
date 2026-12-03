package com.example.backend_enrollment;

import com.example.backend_enrollment.dto.Entradas.*;
import com.example.backend_enrollment.model.*;
import com.example.backend_enrollment.repository.SemestreRepository;
import com.example.backend_enrollment.service.*;
import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static com.example.backend_enrollment.model.Matricula.Tipo.*;
import static com.example.backend_enrollment.model.Matricula.Situacao.*;

@SpringBootTest(properties={"app.demo=false","app.admin-password=Teste123!","logging.level.root=WARN"})
@AutoConfigureMockMvc
class BackendEnrollmentApplicationTests {
    static final MongoServer mongo = new MongoServer(new MemoryBackend());
    static final java.net.InetSocketAddress address = mongo.bind();
    @DynamicPropertySource static void mongoProperties(DynamicPropertyRegistry r) {
        r.add("spring.mongodb.uri", () -> "mongodb://localhost:"+address.getPort()+"/teste");
    }
    @Autowired MockMvc mvc;
    @Autowired CadastroService c;
    @Autowired MatriculaService m;
    @Autowired SemestreRepository repository;
    @Autowired Clock clock;
    Curso curso; Usuario aluno,professor; List<String> ids; Semestre semestre;
    @BeforeEach void preparar() {
        repository.deleteAll(); c.disciplinas.deleteAll(); c.usuarios.deleteAll(); c.cursos.deleteAll();
        curso=c.salvarCurso(null,new CursoInput("Magia",180));
        professor=c.salvarUsuario(null,new UsuarioInput("Minerva","minerva","Teste123!",Usuario.Perfil.PROFESSOR,"P1",null,"Magia"));
        aluno=novoAluno("aluno"); ids=new ArrayList<>();
        for(int i=0;i<8;i++) ids.add(c.salvarDisciplina(null,new DisciplinaInput("D"+i,"Disciplina "+i,4,curso.id,professor.id)).id);
        LocalDate hoje=LocalDate.now(clock);
        semestre=m.salvarSemestre(null,new SemestreInput("2026.2",hoje.minusDays(1),hoje.plusDays(1),ids));
    }
    Usuario novoAluno(String login) { return c.salvarUsuario(null,new UsuarioInput(login,login,"Teste123!",Usuario.Perfil.ALUNO,login,curso.id,null)); }
    Selecao selecao(int n,int a) { return new Selecao(ids.subList(0,n),ids.subList(n,n+a)); }
    @Test void loginValidaSenhaESessao() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf()).param("username","aluno").param("password","errada")).andExpect(status().isUnauthorized());
        var result=mvc.perform(post("/api/auth/login").with(csrf()).param("username","aluno").param("password","Teste123!")).andExpect(status().isNoContent()).andReturn();
        MockHttpSession session=(MockHttpSession)result.getRequest().getSession(false);
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk()).andExpect(jsonPath("$.perfil").value("ALUNO")).andExpect(jsonPath("$.senha").doesNotExist());
        mvc.perform(post("/api/auth/logout").session(session).with(csrf())).andExpect(status().isNoContent());
        assertTrue(session.isInvalid()); assertNotEquals("Teste123!",aluno.senha);
    }
    @Test void exigeLoginPerfilECsrf() throws Exception {
        mvc.perform(get("/api/catalogo")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/secretaria/usuarios").with(user("aluno").roles("ALUNO"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/aluno/semestres/"+semestre.id+"/matriculas").with(user("minerva").roles("PROFESSOR"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/secretaria/cursos").with(user("admin").roles("SECRETARIA")).contentType("application/json").content("{\"nome\":\"Curso\",\"creditos\":10}")).andExpect(status().isForbidden());
    }
    @Test void matriculaQuatroMaisDuasECobrancaSemReservas() {
        Semestre s=m.matricular(semestre.id,aluno,selecao(4,2));
        assertEquals(6,s.matriculas.size()); assertEquals(4,s.notificacoes.getFirst().disciplinas.size());
        assertEquals(2,s.matriculas.stream().filter(x -> x.situacao==RESERVA).count());
        assertEquals(6,repository.findById(s.id).orElseThrow().matriculas.size());
    }
    @Test void repeticaoNaoDuplicaMatriculaNemCobranca() {
        m.matricular(semestre.id,aluno,selecao(4,2));
        Semestre s=m.matricular(semestre.id,aluno,selecao(4,2)); assertEquals(1,s.notificacoes.size()); assertEquals(6,s.matriculas.size());
    }
    @Test void rejeitaLimitesDuplicatasEReservaSemPrincipal() {
        assertThrows(ResponseStatusException.class,()->m.matricular(semestre.id,aluno,selecao(5,0)));
        assertThrows(ResponseStatusException.class,()->m.matricular(semestre.id,aluno,selecao(4,3)));
        assertThrows(ResponseStatusException.class,()->m.matricular(semestre.id,aluno,new Selecao(List.of(ids.getFirst()),List.of(ids.getFirst()))));
        assertThrows(ResponseStatusException.class,()->m.matricular(semestre.id,aluno,new Selecao(List.of(),List.of(ids.getFirst()))));
    }
    @Test void impedeDisciplinaDeOutroCursoOuForaDoCurriculo() {
        Curso outro=c.salvarCurso(null,new CursoInput("Outro",100));
        Disciplina d=c.salvarDisciplina(null,new DisciplinaInput("OUT","Outra",2,outro.id,professor.id));
        semestre.disciplinaIds.add(d.id); repository.save(semestre);
        assertThrows(ResponseStatusException.class,()->m.matricular(semestre.id,aluno,new Selecao(List.of(d.id),List.of())));
        assertThrows(ResponseStatusException.class,()->m.matricular(semestre.id,aluno,new Selecao(List.of("inexistente"),List.of())));
    }
    @Test void limiteSessentaECancelamentoLiberaVaga() {
        for(int i=0;i<59;i++) semestre.matriculas.add(new Matricula("fixture-"+i,ids.getFirst(),OBRIGATORIA));
        repository.save(semestre); m.matricular(semestre.id,aluno,selecao(1,0));
        Usuario outro=novoAluno("outro");
        assertThrows(ResponseStatusException.class,()->m.matricular(semestre.id,outro,selecao(1,0)));
        assertEquals(60,m.inscritos(m.matricular(semestre.id,aluno,selecao(1,0)),ids.getFirst()));
        m.matricular(semestre.id,aluno,new Selecao(List.of(),List.of()));
        assertEquals(60,m.inscritos(m.matricular(semestre.id,outro,selecao(1,0)),ids.getFirst()));
    }
    @Test void cancelamentoZeraCobranca() {
        m.matricular(semestre.id,aluno,selecao(4,2));
        Semestre s=m.matricular(semestre.id,aluno,new Selecao(List.of(),List.of()));
        assertTrue(s.matriculas.isEmpty()); assertTrue(s.notificacoes.getLast().disciplinas.isEmpty());
        assertEquals("CANCELAMENTO",s.notificacoes.getLast().motivo);
    }
    @Test void bloqueiaForaDoPeriodoInclusiveCancelamento() {
        m.matricular(semestre.id,aluno,selecao(1,0));
        Semestre s=m.buscar(semestre.id); s.fim=LocalDate.now(clock).minusDays(1); repository.save(s);
        assertThrows(ResponseStatusException.class,()->m.matricular(semestre.id,aluno,new Selecao(List.of(),List.of())));
        s=m.buscar(s.id); s.inicio=LocalDate.now(clock).plusDays(1); s.fim=s.inicio.plusDays(3); repository.save(s);
        assertFalse(m.aberto(s));
    }
    @Test void encerramentoAtivaTresCancelaDoisEPromoveReserva() {
        Usuario b=novoAluno("alunob"),d=novoAluno("alunoc"),e=novoAluno("alunod");
        m.matricular(semestre.id,b,new Selecao(List.of(ids.get(1)),List.of()));
        m.matricular(semestre.id,d,new Selecao(List.of(ids.get(1)),List.of()));
        m.matricular(semestre.id,e,new Selecao(List.of(ids.get(1)),List.of()));
        m.matricular(semestre.id,aluno,new Selecao(List.of(ids.get(0)),List.of(ids.get(1))));
        Semestre s=m.encerrar(semestre.id);
        assertTrue(s.encerrado); assertTrue(s.canceladas.contains(ids.get(0))); assertFalse(s.canceladas.contains(ids.get(1)));
        assertEquals(4,m.confirmados(s,ids.get(1)));
        assertEquals(List.of(ids.get(1)),s.notificacoes.getLast().disciplinas);
        assertEquals(s.notificacoes.size(),m.encerrar(s.id).notificacoes.size());
        assertThrows(ResponseStatusException.class,()->m.matricular(s.id,aluno,selecao(1,0)));
    }
    @Test void encerramentoAutomaticoAposDataFinal() {
        semestre.fim=LocalDate.now(clock).minusDays(1); repository.save(semestre); m.encerrarVencidos(); assertTrue(m.buscar(semestre.id).encerrado);
    }
    @Test void persistenciaRejeitaAtualizacaoConcorrente() {
        Semestre copia1=m.buscar(semestre.id),copia2=m.buscar(semestre.id);
        copia1.matriculas.add(new Matricula(aluno.id,ids.getFirst(),OBRIGATORIA)); repository.save(copia1);
        copia2.matriculas.add(new Matricula(aluno.id,ids.get(1),OBRIGATORIA));
        assertThrows(OptimisticLockingFailureException.class,()->repository.save(copia2));
        assertEquals(ids.getFirst(),m.buscar(semestre.id).matriculas.getFirst().disciplinaId);
    }
    @Test void professorConsultaSomenteSuasTurmas() throws Exception {
        m.matricular(semestre.id,aluno,selecao(1,0));
        mvc.perform(get("/api/professor/semestres/"+semestre.id+"/disciplinas/"+ids.getFirst()+"/alunos").with(user("minerva").roles("PROFESSOR")))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].identificacao").value("aluno")).andExpect(jsonPath("$[0].senha").doesNotExist());
        c.salvarUsuario(null,new UsuarioInput("Outro professor","outroprof","Teste123!",Usuario.Perfil.PROFESSOR,"P2",null,"Magia"));
        mvc.perform(get("/api/professor/semestres/"+semestre.id+"/disciplinas/"+ids.getFirst()+"/alunos").with(user("outroprof").roles("PROFESSOR"))).andExpect(status().isForbidden());
    }
    @Test void catalogoNaoExpoeMatriculasDeOutrosAlunos() throws Exception {
        m.matricular(semestre.id,aluno,selecao(1,0));
        mvc.perform(get("/api/semestres").with(user("aluno").roles("ALUNO"))).andExpect(status().isOk()).andExpect(jsonPath("$[0].matriculas").doesNotExist()).andExpect(jsonPath("$[0].ofertas[0].inscritos").value(1));
        Usuario outro=novoAluno("outro");
        mvc.perform(get("/api/aluno/semestres/"+semestre.id+"/matriculas").with(user(outro.login).roles("ALUNO"))).andExpect(jsonPath("$.matriculas").isEmpty());
    }
    @Test void validaDadosNaApi() throws Exception {
        mvc.perform(post("/api/secretaria/cursos").with(user("admin").roles("SECRETARIA")).with(csrf()).contentType("application/json").content("{\"nome\":\"\",\"creditos\":0}")).andExpect(status().isBadRequest());
        mvc.perform(put("/api/aluno/semestres/"+semestre.id+"/matriculas").with(user("aluno").roles("ALUNO")).with(csrf()).contentType("application/json").content("{}")).andExpect(status().isBadRequest());
    }
    @Test void cadastrosProtegemVinculos() {
        assertThrows(ResponseStatusException.class,()->c.excluirCurso(curso.id));
        assertThrows(ResponseStatusException.class,()->c.excluirUsuario(professor.id,"admin"));
        assertThrows(ResponseStatusException.class,()->c.excluirDisciplina(ids.getFirst()));
        m.matricular(semestre.id,aluno,selecao(1,0));
        assertThrows(ResponseStatusException.class,()->c.excluirUsuario(aluno.id,"admin"));
        assertThrows(ResponseStatusException.class,()->m.salvarSemestre(semestre.id,new SemestreInput("2026.2",semestre.inicio,semestre.fim,ids)));
    }
    @Test void crudCursoSemVinculos() throws Exception {
        Curso novo=c.salvarCurso(null,new CursoInput("Curso novo",10));
        mvc.perform(put("/api/secretaria/cursos/"+novo.id).with(user("admin").roles("SECRETARIA")).with(csrf()).contentType("application/json").content("{\"nome\":\"Atualizado\",\"creditos\":20}")).andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("Atualizado"));
        mvc.perform(delete("/api/secretaria/cursos/"+novo.id).with(user("admin").roles("SECRETARIA")).with(csrf())).andExpect(status().isOk());
        assertFalse(c.cursos.existsById(novo.id));
    }
}
