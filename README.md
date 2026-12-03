# Hogwarts · Sistema de Matrículas

Portal acadêmico desenvolvido para o **Laboratório 03 de Desenvolvimento e Integração de Aplicações Web**. Alunos escolhem disciplinas, professores consultam turmas e a secretaria administra cadastros, currículos e períodos de matrícula.

Interface baseada no protótipo fornecido, com uma aplicação Spring Boot organizada em camadas simples e persistência em MongoDB. A estrutura deste README adapta o template da disciplina às funcionalidades efetivamente implementadas.

## Índice

- [Documentação](#documentação)
- [Funcionalidades](#funcionalidades)
- [Tecnologias e arquitetura](#tecnologias-e-arquitetura)
- [Instalação e execução](#instalação-e-execução)
- [Estrutura de pastas](#estrutura-de-pastas)

## Documentação

| Documento | Conteúdo |
| --- | --- |
| [Histórias de usuário](doc/HISTORIAS.md) | Requisitos, critérios de aceite e rastreabilidade |
| [Diagramas](doc/DIAGRAMAS.md) | Casos de uso, classes, arquitetura e sequência, com imagens em `doc/img` |
| [Protótipo](doc/PROTOTIPO.md) | Seis telas de referência preservadas |
| [API](doc/API.md) | Endpoints, autenticação, corpos e respostas de erro |

## Funcionalidades

- Login obrigatório para aluno, professor e secretaria, com BCrypt, sessão e CSRF.
- Cadastros de cursos, alunos, professores, usuários de secretaria e disciplinas.
- Publicação de currículo por semestre e definição do período de matrícula.
- Seleção de até quatro primeiras opções e duas alternativas por aluno.
- Validação de curso, currículo, duplicatas, período e capacidade de 60 inscritos.
- Consulta e cancelamento de matrículas individuais ou do semestre.
- Encerramento manual ou automático: turmas com menos de três primeiras opções são canceladas.
- Promoção de alternativas elegíveis para substituir primeiras opções canceladas.
- Consulta de alunos exclusivamente pelo professor responsável pela turma.
- Registro persistente de notificações no simulador de cobranças, sem cobrar reservas.
- Layout responsivo, mensagens de erro e estados vazios.

## Tecnologias e arquitetura

| Camada | Tecnologia |
| --- | --- |
| Backend | Java **25**, Spring Boot **4.0.8**, Maven Wrapper |
| Segurança | Spring Security, BCrypt, sessão HTTP e CSRF |
| Persistência | Spring Data MongoDB, MongoDB Atlas |
| Frontend | React 19, TypeScript, Vite 8, CSS |
| Testes | JUnit, MockMvc, mongo-java-server e Playwright |

Fluxo: **React → controller → service → repository → MongoDB**. O backend é uma única aplicação. Os diagramas usam os mesmos nomes de classes e serviços do código.

![Arquitetura implementada](doc/img/diagrama-arquitetura.svg)

O documento `Semestre` contém suas matrículas e notificações. Uma única gravação persiste a mudança acadêmica e a atualização de cobrança. O campo `@Version` impede que requisições concorrentes sobrescrevam vagas ou matrículas. Essa organização é adequada ao escopo pequeno do laboratório; o limite de 16 MB de documento do MongoDB é uma limitação para crescimento em escala institucional.

## Instalação e execução

### Pré-requisitos

- JDK 25 com `JAVA_HOME` configurado.
- Node.js 24 LTS e npm.
- MongoDB Atlas configurado conforme a última seção, ou MongoDB local.
- Não é necessário instalar Maven: os wrappers estão versionados.

### Backend — terminal 1 (PowerShell)

Na raiz do repositório:

```powershell
cd backend-enrollment
$env:MONGODB_URI='mongodb://localhost:27017/matriculas'
$env:ADMIN_PASSWORD='defina-uma-senha-forte'
./mvnw.cmd spring-boot:run
```

O primeiro acesso da secretaria usa login **`secretaria`** e a senha definida em `ADMIN_PASSWORD`. A variável cria o acesso apenas se ele ainda não existir; não redefine senhas em execuções seguintes. Para alterar uma senha existente, use Cadastros no portal.

### Frontend — terminal 2

```powershell
cd frontend-enrollment
npm ci
npm run dev
```

Acesse **[http://localhost:5173](http://localhost:5173)**. O Vite encaminha `/api` para a porta 8080; não é necessário configurar CORS ou guardar credenciais no navegador.

Se alterar a porta do backend, atualize os destinos `server.proxy` e `preview.proxy` em `frontend-enrollment/vite.config.ts`.

### Primeiro uso

1. Entre como secretaria.
2. Em **Cadastros**, crie o curso e os professores.
3. Cadastre alunos e disciplinas, vinculando curso e professor.
4. Em **Visão geral → Novo currículo**, selecione disciplinas e datas.
5. Entre com um aluno e confirme a seleção dentro do período.
6. Entre com o professor para consultar os alunos da turma.
7. A secretaria acompanha as turmas e as notificações de cobrança na visão geral.

### Build

```powershell
cd backend-enrollment
./mvnw.cmd clean verify
```

```powershell
cd frontend-enrollment
npm run build
npm run lint
```


## Estrutura de pastas

```text
backend-enrollment/
  src/main/java/com/example/backend_enrollment/
    config/       # Segurança, relógio/agendamento e dados iniciais
    controller/   # Rotas HTTP e tratamento de erros
    dto/          # Entradas validadas
    model/        # Usuario, Curso, Disciplina, Semestre, Matricula, NotificacaoCobranca
    repository/   # Repositórios MongoDB
    service/      # Cadastros, matrícula e cobrança simulada
  src/main/resources/application.properties
  src/test/java/  # Integração e lançador de demonstração
frontend-enrollment/
  src/pages/      # Aluno, Professor, Secretaria e Cadastros
  src/api.ts      # Cliente HTTP e CSRF
  src/types.ts    # Tipos do contrato da API
  tests/          # Testes de navegador
doc/
  HISTORIAS.md
  DIAGRAMAS.md
  PROTOTIPO.md
  API.md
  img/            # Protótipo e imagens SVG dos diagramas
```

## Autoria

[Núbia Torres de Oliveira](https://github.com/nubyoli).

## Documentação técnica utilizada

- [Spring Boot 4.0 — MongoDB](https://docs.spring.io/spring-boot/4.0/reference/data/nosql.html)
- [Spring Security](https://docs.spring.io/spring-security/reference/servlet/index.html)
- [React](https://react.dev/reference/react)
- [Vite](https://vite.dev/guide/)
- [MongoDB Atlas](https://www.mongodb.com/docs/atlas/)
