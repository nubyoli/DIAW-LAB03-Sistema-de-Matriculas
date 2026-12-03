# Diagramas do Sistema de Matrículas

Modelos alinhados ao código final. As imagens SVG estão em [`doc/img`](img) e podem ser ampliadas sem perda de qualidade.

## Casos de uso

![Diagrama de casos de uso](img/diagrama-casos-de-uso.svg)

Os atores são aluno, professor, secretaria e sistema de cobranças (simulador local). Todas as operações acadêmicas exigem login. Os critérios de cada caso estão em [HISTORIAS.md](HISTORIAS.md).

## Classes

![Diagrama de classes](img/diagrama-classes.svg)

Os perfis compartilham a classe `Usuario`, diferenciados por `Perfil`; não há subclasses vazias. Um aluno pertence a um curso e um professor é responsável por disciplinas. Cursos possuem disciplinas por referência `cursoId`.

`Semestre` agrega o currículo por IDs, matrículas e notificações de cobrança. `Matricula` guarda aluno, disciplina, tipo e situação. `NotificacaoCobranca` contém um retrato das disciplinas efetivas após uma alteração. A composição no documento permite atualizar matrícula, capacidade e cobrança atomicamente; `@Version` rejeita gravações concorrentes desatualizadas.

## Arquitetura

![Diagrama de arquitetura](img/diagrama-arquitetura.svg)

Arquitetura simples em camadas: **React → controller → service → repository → MongoDB**. O backend é uma única aplicação Spring Boot. Não há microsserviços, filas ou infraestrutura adicional obrigatória.

| Elemento | Arquivo/pasta real |
| --- | --- |
| Telas | `frontend-enrollment/src/pages/` |
| Cliente HTTP | `frontend-enrollment/src/api.ts` |
| Controle de acesso | `backend-enrollment/src/main/java/com/example/backend_enrollment/config/SegurancaConfig.java` |
| API e erros | `backend-enrollment/src/main/java/com/example/backend_enrollment/controller/` |
| Regras | `backend-enrollment/src/main/java/com/example/backend_enrollment/service/` |
| Entidades | `backend-enrollment/src/main/java/com/example/backend_enrollment/model/` |
| Persistência | `backend-enrollment/src/main/java/com/example/backend_enrollment/repository/` |
| Entradas validadas | `backend-enrollment/src/main/java/com/example/backend_enrollment/dto/Entradas.java` |

## Sequência de matrícula

![Diagrama de sequência](img/diagrama-sequencia.svg)

A autenticação e o CSRF são verificados pelo filtro do Spring Security antes de chegar ao controller. O controller identifica o aluno pela sessão. O serviço valida todas as regras, cria a notificação e salva o documento com controle de versão.

## Decisões e ajustes em relação ao protótipo

- Mantidos os seis fluxos e a identidade visual verde e creme do [protótipo](PROTOTIPO.md).
- Os números estáticos das imagens foram substituídos por dados reais; a demonstração começa com três alunos.
- Adicionados formulários para cursos e publicação de currículos, necessários ao enunciado.
- Os tipos “primeira opção” e “alternativa” pertencem à escolha do aluno; não são propriedades fixas da disciplina.
- Reservas ocupam vagas, mas não contam como matrículas efetivas para ativação ou cobrança. Esta interpretação resolve a indicação de “reservas” no protótipo e está explícita nas histórias.
- Incluídos estados vazios, erros, sessão expirada e confirmação de cancelamento/encerramento.
- A cobrança foi modelada como simulador local persistente porque não foi fornecido serviço externo.

## Evolução dos modelos

| Versão | Data | Registro |
| --- | --- | --- |
| 1 | 03/12/2026 | Primeira versão preenchida dos diagramas; os arquivos de histórias e diagramas estavam vazios no repositório recebido. Modelo alinhado à implementação e ao protótipo existente. |

Alterações futuras devem atualizar o gerador e estas imagens no mesmo commit do código. O histórico Git preserva as versões produzidas, sem inventar modelos anteriores.
