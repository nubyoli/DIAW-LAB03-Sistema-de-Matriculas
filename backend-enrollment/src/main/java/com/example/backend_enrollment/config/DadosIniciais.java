package com.example.backend_enrollment.config;
import com.example.backend_enrollment.dto.Entradas.*;
import com.example.backend_enrollment.model.*;
import com.example.backend_enrollment.service.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
@Component
public class DadosIniciais implements CommandLineRunner {
    private final CadastroService c; private final MatriculaService m; private final Clock clock;
    private final boolean demo; private final String senhaAdmin;
    public DadosIniciais(CadastroService c, MatriculaService m, Clock clock,@Value("${app.demo}") boolean demo,@Value("${app.admin-password}") String senha) {
        this.c=c; this.m=m; this.clock=clock; this.demo=demo; senhaAdmin=senha;
    }
    @Override public void run(String... args) {
        if (c.usuarios.findByLogin("secretaria").isEmpty()) {
            String senha=demo?"Magia123!":senhaAdmin;
            if (senha.isBlank()) throw new IllegalStateException("Defina ADMIN_PASSWORD (mínimo 8 caracteres) para criar o primeiro acesso, ou APP_DEMO=true para demonstração.");
            c.salvarUsuario(null,new UsuarioInput("Secretaria acadêmica","secretaria",senha,Usuario.Perfil.SECRETARIA,"SEC-001",null,"Gestão acadêmica"));
        }
        if (!demo || c.cursos.count()>0) return;
        Curso curso=c.salvarCurso(null,new CursoInput("Formação em Magia",180));
        Usuario professor=c.salvarUsuario(null,new UsuarioInput("Minerva McGonagall","minerva.mcgonagall","Magia123!",Usuario.Perfil.PROFESSOR,"DOC-001",null,"Magia"));
        List<Usuario> alunos=new ArrayList<>();
        String[] nomes={"Hermione Granger","Harry Potter","Rony Weasley"};
        String[] logins={"hermione.granger","harry.potter","rony.weasley"};
        for(int i=0;i<3;i++) alunos.add(c.salvarUsuario(null,new UsuarioInput(nomes[i],logins[i],"Magia123!",Usuario.Perfil.ALUNO,"202600"+(17+i),curso.id,null)));
        String[] nomesDisciplinas={"Transfiguração","Poções","Feitiços","Defesa Contra as Artes das Trevas","Herbologia","Astronomia","História da Magia","Adivinhação"};
        List<String> ids=new ArrayList<>();
        for(int i=0;i<nomesDisciplinas.length;i++) ids.add(c.salvarDisciplina(null,new DisciplinaInput("MAG-"+(301+i),nomesDisciplinas[i],i<4?4:2,curso.id,professor.id)).id);
        LocalDate hoje=LocalDate.now(clock);
        Semestre semestre=m.salvarSemestre(null,new SemestreInput(hoje.getYear()+"."+(hoje.getMonthValue()<=6?1:2),hoje.minusDays(1),hoje.plusDays(14),ids));
        for(Usuario aluno:alunos) m.matricular(semestre.id,aluno,new Selecao(ids.subList(0,4),ids.subList(4,6)));
    }
}
