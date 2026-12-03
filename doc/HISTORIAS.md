# Histórias de usuário

As histórias abaixo traduzem os requisitos do laboratório e o protótipo em critérios verificáveis. São vinculadas aos [diagramas](DIAGRAMAS.md) e à [API](API.md).

## HU01 — Acessar o portal

Como **usuário**, quero entrar com usuário e senha para acessar as funções do meu perfil.

- Aluno, professor e secretaria devem se autenticar.
- Senha incorreta retorna uma mensagem sem revelar se o usuário existe.
- Senhas são armazenadas com BCrypt e nunca aparecem nas respostas da API.
- A sessão define o perfil; alterar a interface não concede permissões.
- Sair invalida a sessão. Escritas exigem token CSRF.

## HU02 — Manter cursos

Como **secretaria**, quero cadastrar e atualizar cursos para organizar a formação acadêmica.

- Curso possui nome e quantidade positiva de créditos.
- É possível listar, criar, editar e excluir cursos.
- Um curso vinculado a alunos ou disciplinas não pode ser excluído.

## HU03 — Manter alunos e professores

Como **secretaria**, quero manter os dados e acessos de alunos e professores.

- Alunos possuem nome, login, senha, matrícula e curso existente.
- Professores possuem nome, login, senha, identificação e departamento.
- Login é único; identificação é única dentro de cada perfil.
- A edição não muda login ou perfil; senha vazia preserva a existente.
- Usuários vinculados a disciplinas, matrículas ou cobranças não podem ser excluídos.
- A secretaria pode criar outros acessos de secretaria e não pode excluir a própria conta.

## HU04 — Manter disciplinas

Como **secretaria**, quero cadastrar disciplinas e seus professores para compor o currículo.

- Disciplina possui código único, nome, créditos positivos, curso e professor válidos.
- Disciplina incluída em um currículo não pode ser editada ou excluída, preservando o histórico.
- Uma nova versão pode ser cadastrada com outro código quando necessário.

## HU05 — Publicar currículo e período

Como **secretaria**, quero gerar o currículo de cada semestre e definir suas datas de matrícula.

- O semestre possui nome único no formato ano.1 ou ano.2, início, fim e disciplinas existentes.
- A data final não antecede a inicial e não há disciplinas duplicadas.
- Um currículo pode ser editado enquanto não possuir matrículas e não estiver encerrado.
- Os usuários podem consultar semestres anteriores pelo seletor do portal.

## HU06 — Selecionar disciplinas

Como **aluno**, quero escolher minhas primeiras opções e alternativas para me matricular no semestre.

- São permitidas **até 4 primeiras opções e até 2 alternativas**, sem repetição entre listas.
- A confirmação requer pelo menos uma primeira opção; listas vazias representam cancelamento integral.
- Somente disciplinas do curso do aluno e do currículo escolhido são aceitas.
- A matrícula acontece entre início e fim, inclusive, no fuso `America/Sao_Paulo`.
- A interface apresenta créditos, docente, vagas e resumo da seleção.
- O servidor repete todas as validações, mesmo para chamadas diretas à API.

## HU07 — Respeitar a capacidade

Como **secretaria**, quero limitar cada turma a 60 inscritos para não exceder sua capacidade.

- Primeiras opções e reservas ocupam vagas; a soma não pode ultrapassar 60.
- A 61ª inscrição é rejeitada; manter a própria inscrição em turma cheia é permitido.
- Cancelar libera a vaga.
- Atualizações concorrentes usam a versão do documento; uma alteração desatualizada recebe 409.

## HU08 — Consultar e cancelar matrículas

Como **aluno**, quero consultar e cancelar minhas matrículas durante o período permitido.

- A tela mostra primeiras opções, reservas, cancelamentos por encerramento e créditos efetivos.
- É possível cancelar uma disciplina ou todas as matrículas do semestre.
- Cancelar a última primeira opção também remove as alternativas.
- Após o período, inclusão e cancelamento são bloqueados no servidor.
- O aluno não pode consultar nem alterar matrículas de outro aluno.

## HU09 — Encerrar o período

Como **secretaria**, quero encerrar o período para confirmar quais turmas ocorrerão.

- Turmas com pelo menos 3 primeiras opções ficam ativas; as demais são canceladas.
- Reservas não contam para o mínimo de ativação, pois não são matrículas efetivas.
- Para cada primeira opção cancelada, uma alternativa elegível é promovida, na ordem registrada, somente se a turma alternativa permaneceu ativa e possui capacidade.
- Alternativas não utilizadas permanecem como reservas, sem cobrança. Alternativas de turmas canceladas ficam canceladas.
- O sistema não reabre o período após o encerramento.
- Repetir o encerramento não duplica notificações. Períodos vencidos são encerrados automaticamente em até um minuto enquanto o backend estiver ativo.

## HU10 — Notificar o sistema de cobranças

Como **sistema de cobranças**, quero receber as disciplinas efetivas de cada aluno após mudanças de matrícula.

- Confirmação, alteração, cancelamento e encerramento geram uma notificação persistida.
- A notificação contém protocolo, aluno, instante, motivo e lista atual de disciplinas cobradas.
- Reservas não são cobradas; cancelamento integral gera lista vazia.
- Matrícula e notificação são gravadas atomicamente no mesmo documento.
- Reenviar exatamente a mesma seleção não duplica a notificação.
- Como não há contrato de API financeira no enunciado, o destinatário implementado é um **simulador local**, consultável pela secretaria. Não há cobrança monetária nem envio externo real.

## HU11 — Consultar turmas do professor

Como **professor**, quero consultar os alunos inscritos nas minhas disciplinas.

- O portal lista apenas as disciplinas atribuídas ao professor no semestre escolhido.
- A consulta mostra nome, matrícula, curso e situação do aluno.
- Reservas são distinguidas das matrículas confirmadas.
- Uma tentativa de consultar turma de outro professor recebe 403.

## Rastreabilidade

| Histórias | Tela | Implementação principal |
| --- | --- | --- |
| HU01 | Acesso e navegação | SegurancaConfig, PortalController, App |
| HU02–HU04 | Cadastros acadêmicos | CadastroService, Cadastros |
| HU05 e HU09 | Secretaria | MatriculaService, Secretaria |
| HU06–HU08 | Matrícula e Minhas disciplinas | MatriculaService, Aluno |
| HU10 | Notificações na secretaria | CobrancaService, NotificacaoCobranca |
| HU11 | Portal do professor | PortalController, Professor |
