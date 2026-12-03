# API do portal

Base: `/api`. Requisições passam pelo proxy do Vite em desenvolvimento. O navegador usa o mesmo domínio, sem armazenar senha ou token de sessão em `localStorage`.

## Sessão

1. `GET /auth/csrf` retorna `{ token, headerName }` e inicia a sessão.
2. `POST /auth/login`: formulário URL encoded com `username` e `password`, incluindo o cabeçalho CSRF recebido. Retorna 204 ou 401.
3. Depois do login, buscar novamente `/auth/csrf`, pois o Spring renova a proteção da sessão.
4. `GET /auth/me` retorna o usuário autenticado, sem hash de senha.
5. `POST /auth/logout`, com CSRF, invalida a sessão.

Todas as escritas exigem CSRF; todas as rotas acadêmicas exigem sessão. A sessão expira após 30 minutos de inatividade.

## Consultas comuns

| Método | Caminho | Resposta |
| --- | --- | --- |
| GET | `/catalogo` | Cursos, disciplinas e nomes dos professores |
| GET | `/semestres` | Currículos, datas, situação, contagem de inscritos e confirmados; sem dados individuais dos alunos |

## Aluno

| Método | Caminho | Operação |
| --- | --- | --- |
| GET | `/aluno/semestres/{id}/matriculas` | Matrículas e notificações exclusivamente do aluno autenticado |
| PUT | `/aluno/semestres/{id}/matriculas` | Substituir a seleção do aluno, respeitando as regras |

Corpo de uma seleção:

```json
{
  "obrigatorias": ["id-disciplina-1", "id-disciplina-2"],
  "alternativas": ["id-disciplina-3"]
}
```

As listas vazias cancelam todas as matrículas no período. Remover um ID cancela uma disciplina. Sem primeiras opções, as alternativas também devem ser removidas. O aluno é identificado pela sessão, nunca por um ID enviado no corpo.

## Professor

`GET /professor/semestres/{id}/disciplinas/{disciplinaId}/alunos`: nome, matrícula, curso e situação de cada inscrito. Somente o professor responsável pode acessar. Reservas são identificadas como `RESERVA`.

## Secretaria

| Método | Caminho | Operação |
| --- | --- | --- |
| GET | `/secretaria/usuarios` | Consultar usuários sem senha |
| POST | `/secretaria/usuarios` | Criar aluno, professor ou secretaria |
| PUT / DELETE | `/secretaria/usuarios/{id}` | Atualizar / excluir usuário sem vínculos |
| POST | `/secretaria/cursos` | Criar curso |
| PUT / DELETE | `/secretaria/cursos/{id}` | Atualizar / excluir curso sem vínculos |
| POST | `/secretaria/disciplinas` | Criar disciplina |
| PUT / DELETE | `/secretaria/disciplinas/{id}` | Atualizar / excluir disciplina ainda não publicada |
| POST | `/secretaria/semestres` | Publicar currículo e período |
| PUT | `/secretaria/semestres/{id}` | Editar currículo sem matrículas e não encerrado |
| POST | `/secretaria/semestres/{id}/encerrar` | Encerrar período, cancelar turmas e atualizar cobranças |
| GET | `/secretaria/semestres/{id}/cobrancas` | Consultar notificações do simulador local |

Campos de criação:

- **Usuário:** `nome`, `login`, `senha`, `perfil`, `identificacao`, `cursoId` (aluno), `departamento` (professor).
- **Curso:** `nome`, `creditos`.
- **Disciplina:** `codigo`, `nome`, `creditos`, `cursoId`, `professorId`.
- **Semestre:** `nome` no formato `2026.2`, `inicio` e `fim` no formato `YYYY-MM-DD`, `disciplinaIds`.

Edição de usuário preserva login e perfil; senha vazia mantém a senha atual. A senha deve ter ao menos 8 caracteres e no máximo 72 bytes UTF-8. Matrícula/identificação é única por perfil; login, código da disciplina e nome do semestre também são únicos.

## Erros

Formato: `{ "message": "Descrição em português" }`.

| HTTP | Significado |
| --- | --- |
| 400 | Corpo inválido, campos obrigatórios ou formatos incorretos |
| 401 | Sem sessão / login inválido |
| 403 | Perfil sem acesso, turma de outro professor ou CSRF inválido |
| 404 | Registro inexistente |
| 409 | Regra de negócio, duplicata ou alteração concorrente; atualizar antes de tentar novamente |
| 503 | Falha de acesso ao MongoDB |
