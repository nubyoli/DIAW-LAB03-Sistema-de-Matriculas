import { useEffect, useState } from "react";
import { api } from "../api";
import type { Minhas } from "../types";
import { Periodo } from "../App";
import type { PageProps } from "../App";
export function Aluno({
  catalogo,
  semestre,
  user,
  busy,
  executar,
  falha,
  revision,
  minhas,
}: PageProps & { minhas: boolean }) {
  const [dados, setDados] = useState<Minhas>({
    matriculas: [],
    notificacoes: [],
  });
  const [obrigatorias, setObrigatorias] = useState<string[]>([]);
  const [alternativas, setAlternativas] = useState<string[]>([]);
  const [loading, setLoading] = useState(false);
  useEffect(() => {
    let ativo = true;
    if (!semestre) return;
    // A consulta externa reinicia quando o semestre muda.
    // oxlint-disable-next-line react/set-state-in-effect
    setLoading(true);
    api<Minhas>(`/aluno/semestres/${semestre.id}/matriculas`)
      .then((d) => {
        if (!ativo) return;
        setDados(d);
        setObrigatorias(
          d.matriculas
            .filter(
              (m) => m.tipo === "OBRIGATORIA" && m.situacao !== "CANCELADA",
            )
            .map((m) => m.disciplinaId),
        );
        setAlternativas(
          d.matriculas
            .filter(
              (m) => m.tipo === "ALTERNATIVA" && m.situacao !== "CANCELADA",
            )
            .map((m) => m.disciplinaId),
        );
      })
      .catch((e) => {
        if (ativo) falha(e);
      })
      .finally(() => {
        if (ativo) setLoading(false);
      });
    return () => {
      ativo = false;
    };
  }, [semestre, revision, falha]);
  if (!semestre)
    return (
      <div className="empty">A secretaria ainda não publicou um currículo.</div>
    );
  const disciplinas = catalogo.disciplinas.filter(
    (d) => semestre.disciplinaIds.includes(d.id) && d.cursoId === user.cursoId,
  );
  const docente = (id: string) =>
    catalogo.professores.find((p) => p.id === id)?.nome || "Professor";
  const creditos = catalogo.disciplinas
    .filter((d) => obrigatorias.includes(d.id))
    .reduce((n, d) => n + d.creditos, 0);
  function selecionar(id: string, tipo: string) {
    setObrigatorias((old) =>
      tipo === "OBRIGATORIA"
        ? [...old.filter((x) => x !== id), id]
        : old.filter((x) => x !== id),
    );
    setAlternativas((old) =>
      tipo === "ALTERNATIVA"
        ? [...old.filter((x) => x !== id), id]
        : old.filter((x) => x !== id),
    );
  }
  const salvar = (o: string[], a: string[]) =>
    executar(
      () =>
        api(`/aluno/semestres/${semestre.id}/matriculas`, "PUT", {
          obrigatorias: o,
          alternativas: a,
        }),
      "Matrícula atualizada. Notificação registrada no simulador de cobranças.",
    );
  return (
    <>
      <div className="page-title">
        <h1>
          {minhas ? "Tudo pronto para o semestre." : "Seu próximo capítulo."}
        </h1>
        <p>
          {minhas
            ? "Acompanhe suas escolhas e gerencie sua matrícula em um só lugar."
            : "Escolha as disciplinas que vão fazer parte do seu semestre."}
        </p>
      </div>
      <Periodo semestre={semestre} />
      {loading ? (
        <p role="status">Carregando matrícula…</p>
      ) : minhas ? (
        <>
          <div className="stats">
            <article>
              <h2>
                {
                  dados.matriculas.filter((m) => m.situacao === "CONFIRMADA")
                    .length
                }{" "}
                disciplinas
              </h2>
              <p>Confirmadas</p>
            </article>
            <article>
              <h2>
                {
                  dados.matriculas.filter((m) => m.situacao === "RESERVA")
                    .length
                }{" "}
                alternativas
              </h2>
              <p>Reservas do semestre</p>
            </article>
            <article>
              <h2>
                {dados.matriculas
                  .filter((m) => m.situacao === "CONFIRMADA")
                  .reduce(
                    (n, m) =>
                      n +
                      (disciplinas.find((d) => d.id === m.disciplinaId)
                        ?.creditos || 0),
                    0,
                  )}{" "}
                créditos
              </h2>
              <p>Carga acadêmica principal</p>
            </article>
          </div>
          <h2>Minhas disciplinas</h2>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Disciplina / docente</th>
                  <th>Créditos</th>
                  <th>Situação</th>
                  <th>Ação</th>
                </tr>
              </thead>
              <tbody>
                {dados.matriculas.map((m) => {
                  const d = disciplinas.find((d) => d.id === m.disciplinaId);
                  return (
                    <tr key={m.disciplinaId}>
                      <td>
                        {d?.nome}
                        <small>{d && docente(d.professorId)}</small>
                      </td>
                      <td>{d?.creditos}</td>
                      <td>
                        <span className="badge">
                          {m.situacao === "CONFIRMADA"
                            ? "Confirmada"
                            : m.situacao === "RESERVA"
                              ? "Reserva"
                              : "Cancelada"}
                        </span>
                      </td>
                      <td>
                        {m.situacao !== "CANCELADA" && (
                          <button
                            disabled={!semestre.aberto || busy}
                            onClick={() => {
                              if (window.confirm("Cancelar esta disciplina?"))
                                void salvar(
                                  obrigatorias.filter(
                                    (x) => x !== m.disciplinaId,
                                  ),
                                  obrigatorias.filter(
                                    (x) => x !== m.disciplinaId,
                                  ).length
                                    ? alternativas.filter(
                                        (x) => x !== m.disciplinaId,
                                      )
                                    : [],
                                );
                            }}
                          >
                            Cancelar
                          </button>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
          {dados.matriculas.length === 0 && (
            <div className="empty">
              Você ainda não tem disciplinas neste semestre.
            </div>
          )}
          {dados.notificacoes.length > 0 && (
            <p className="muted small">
              Protocolo da última atualização: {dados.notificacoes.at(-1)?.id}.
              Cobrança registrada no simulador local.
            </p>
          )}
          <button
            className="danger"
            disabled={!semestre.aberto || busy || !dados.matriculas.length}
            onClick={() => {
              if (
                window.confirm("Cancelar todas as matrículas deste semestre?")
              )
                void salvar([], []);
            }}
          >
            Cancelar matrícula do semestre
          </button>
        </>
      ) : (
        <div className="selection-layout">
          <section>
            <h2>Disciplinas disponíveis</h2>
            <p className="muted">
              {catalogo.cursos.find((c) => c.id === user.cursoId)?.nome} · até 4
              primeiras opções e 2 alternativas
            </p>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Disciplina / docente</th>
                    <th>Inscritos</th>
                    <th>Seleção</th>
                  </tr>
                </thead>
                <tbody>
                  {disciplinas.map((d) => {
                    const oferta = semestre.ofertas.find(
                      (o) => o.disciplinaId === d.id,
                    );
                    const selected = obrigatorias.includes(d.id)
                      ? "OBRIGATORIA"
                      : alternativas.includes(d.id)
                        ? "ALTERNATIVA"
                        : "";
                    const propria = dados.matriculas.some(
                      (m) =>
                        m.disciplinaId === d.id && m.situacao !== "CANCELADA",
                    );
                    const lotada = (oferta?.inscritos || 0) >= 60 && !propria;
                    return (
                      <tr key={d.id}>
                        <td>
                          {d.nome}
                          <small>
                            {docente(d.professorId)} · {d.creditos} créditos
                          </small>
                        </td>
                        <td>{oferta?.inscritos || 0}/60</td>
                        <td>
                          <select
                            aria-label={`Seleção para ${d.nome}`}
                            value={selected}
                            disabled={!semestre.aberto || busy || lotada}
                            onChange={(e) => selecionar(d.id, e.target.value)}
                          >
                            <option value="">
                              {lotada ? "Lotada" : "Selecionar"}
                            </option>
                            <option
                              value="OBRIGATORIA"
                              disabled={
                                obrigatorias.length >= 4 &&
                                selected !== "OBRIGATORIA"
                              }
                            >
                              1ª opção
                            </option>
                            <option
                              value="ALTERNATIVA"
                              disabled={
                                alternativas.length >= 2 &&
                                selected !== "ALTERNATIVA"
                              }
                            >
                              Alternativa
                            </option>
                          </select>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
            {!disciplinas.length && (
              <div className="empty">
                Não há disciplinas do seu curso neste currículo.
              </div>
            )}
            <p className="muted small">
              Turmas com menos de 3 matrículas de primeira opção serão
              canceladas ao final do período.
            </p>
          </section>
          <aside className="card selection">
            <h2>Sua seleção</h2>
            <span className="eyebrow">SEMESTRE {semestre.nome}</span>
            <hr />
            <p>
              1ª opção · obrigatórias{" "}
              <strong>{obrigatorias.length} de 4</strong>
            </p>
            <p>
              Alternativas · optativas{" "}
              <strong>{alternativas.length} de 2</strong>
            </p>
            <hr />
            <h2>{creditos} créditos</h2>
            <p className="muted small">nas disciplinas de 1ª opção</p>
            <p className="muted">
              As alternativas são reservas para substituir primeiras opções
              canceladas, em turmas que permaneçam ativas.
            </p>
            <button
              className="primary full"
              disabled={!semestre.aberto || busy || !obrigatorias.length}
              onClick={() => void salvar(obrigatorias, alternativas)}
            >
              {busy ? "Salvando…" : "Confirmar matrícula →"}
            </button>
            <small className="muted">
              A cobrança simulada será notificada após a confirmação.
            </small>
          </aside>
        </div>
      )}
    </>
  );
}
