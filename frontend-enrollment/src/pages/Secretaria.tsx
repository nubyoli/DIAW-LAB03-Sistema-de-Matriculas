import { useEffect, useState } from "react";
import type { FormEvent } from "react";
import { api } from "../api";
import type { Notificacao, Usuario } from "../types";
import { Periodo } from "../App";
import type { PageProps } from "../App";
export function Secretaria({
  catalogo,
  semestre,
  busy,
  executar,
  falha,
  revision,
}: PageProps) {
  const [usuarios, setUsuarios] = useState<Usuario[]>([]);
  const [notificacoes, setNotificacoes] = useState<Notificacao[]>([]);
  const [form, setForm] = useState<"novo" | "editar" | null>(null);
  useEffect(() => {
    let ativo = true;
    api<Usuario[]>("/secretaria/usuarios")
      .then((u) => {
        if (ativo) setUsuarios(u);
      })
      .catch(falha);
    return () => {
      ativo = false;
    };
  }, [revision, falha]);
  useEffect(() => {
    let ativo = true;
    // oxlint-disable-next-line react/set-state-in-effect -- reinicia a consulta externa do semestre
    setNotificacoes([]);
    setForm(null);
    if (semestre)
      api<Notificacao[]>(`/secretaria/semestres/${semestre.id}/cobrancas`)
        .then((n) => {
          if (ativo) setNotificacoes(n);
        })
        .catch(falha);
    return () => {
      ativo = false;
    };
  }, [semestre, revision, falha]);
  async function salvar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const d = new FormData(e.currentTarget);
    await executar(async () => {
      await api(
        form === "editar"
          ? `/secretaria/semestres/${semestre?.id}`
          : "/secretaria/semestres",
        form === "editar" ? "PUT" : "POST",
        {
          nome: d.get("nome"),
          inicio: d.get("inicio"),
          fim: d.get("fim"),
          disciplinaIds: d.getAll("disciplinas"),
        },
      );
      setForm(null);
    }, "Currículo salvo com sucesso.");
  }
  return (
    <>
      <div className="page-title">
        <h1>Um semestre bem organizado.</h1>
        <p>Gerencie o currículo e acompanhe as matrículas da universidade.</p>
      </div>
      <div className="actions">
        <button className="primary" onClick={() => setForm("novo")}>
          Novo currículo +
        </button>
        {semestre && (
          <>
            <button
              onClick={() => setForm("editar")}
              disabled={semestre.encerrado || busy}
            >
              Editar currículo
            </button>
            <button
              className="danger"
              disabled={semestre.encerrado || busy}
              onClick={() => {
                if (
                  window.confirm(
                    "Encerrar o período? Turmas com menos de 3 primeiras opções serão canceladas. Esta ação não pode ser desfeita.",
                  )
                )
                  void executar(
                    () =>
                      api(
                        `/secretaria/semestres/${semestre.id}/encerrar`,
                        "POST",
                      ),
                    "Período encerrado e cobranças atualizadas.",
                  );
              }}
            >
              Encerrar período →
            </button>
          </>
        )}
      </div>
      {form && (
        <form
          className="card curriculum"
          onSubmit={salvar}
          key={`${form}-${semestre?.id}`}
        >
          <h2>{form === "novo" ? "Novo currículo" : "Editar currículo"}</h2>
          <div className="form-grid">
            <label>
              Semestre
              <input
                name="nome"
                required
                pattern="[0-9]{4}\.[12]"
                placeholder="2026.2"
                defaultValue={form === "editar" ? semestre?.nome : ""}
              />
            </label>
            <label>
              Início das matrículas
              <input
                name="inicio"
                type="date"
                required
                defaultValue={form === "editar" ? semestre?.inicio : ""}
              />
            </label>
            <label>
              Fim das matrículas
              <input
                name="fim"
                type="date"
                required
                defaultValue={form === "editar" ? semestre?.fim : ""}
              />
            </label>
          </div>
          <fieldset>
            <legend>Disciplinas do currículo</legend>
            {catalogo.disciplinas.map((d) => (
              <label className="check" key={d.id}>
                <input
                  name="disciplinas"
                  value={d.id}
                  type="checkbox"
                  defaultChecked={
                    form === "editar" && semestre?.disciplinaIds.includes(d.id)
                  }
                />
                {d.nome} ·{" "}
                {catalogo.cursos.find((c) => c.id === d.cursoId)?.nome}
              </label>
            ))}
          </fieldset>
          <div className="actions">
            <button
              className="primary"
              disabled={busy || !catalogo.disciplinas.length}
            >
              Salvar currículo
            </button>
            <button type="button" onClick={() => setForm(null)}>
              Cancelar
            </button>
          </div>
          <p className="muted small">
            Currículos com matrículas não podem ser editados. Cadastre cursos,
            professores e disciplinas primeiro.
          </p>
        </form>
      )}
      {semestre ? (
        <>
          <Periodo semestre={semestre} />
          <div className="stats">
            <article>
              <h2>{semestre.disciplinaIds.length}</h2>
              <p>Disciplinas ofertadas</p>
            </article>
            <article>
              <h2>{usuarios.filter((u) => u.perfil === "ALUNO").length}</h2>
              <p>Alunos cadastrados</p>
            </article>
            <article>
              <h2>{catalogo.professores.length}</h2>
              <p>Professores cadastrados</p>
            </article>
            <article>
              <h2>
                {semestre.ofertas.filter((o) => o.confirmados < 3).length}
              </h2>
              <p>Turmas abaixo do mínimo</p>
            </article>
          </div>
          <h2>Currículo do semestre</h2>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Disciplina</th>
                  <th>Docente</th>
                  <th>Créditos</th>
                  <th>Inscritos / reservas</th>
                  <th>Situação</th>
                </tr>
              </thead>
              <tbody>
                {semestre.ofertas.map((o) => {
                  const d = catalogo.disciplinas.find(
                    (d) => d.id === o.disciplinaId,
                  );
                  return (
                    <tr key={o.disciplinaId}>
                      <td>{d?.nome}</td>
                      <td>
                        {
                          catalogo.professores.find(
                            (p) => p.id === d?.professorId,
                          )?.nome
                        }
                      </td>
                      <td>{d?.creditos}</td>
                      <td>
                        {o.inscritos}/60 · {o.inscritos - o.confirmados}{" "}
                        reservas
                      </td>
                      <td>
                        <span className="badge">
                          {semestre.canceladas.includes(o.disciplinaId)
                            ? "Cancelada"
                            : semestre.encerrado
                              ? "Ativa"
                              : o.inscritos >= 60
                                ? "Lotada"
                                : o.confirmados < 3
                                  ? "Abaixo do mínimo"
                                  : "Em formação"}
                        </span>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
          <h2>Notificações de cobrança</h2>
          <p className="muted">
            Simulador local: histórico persistido das disciplinas cobradas.
            Reservas não geram cobrança.
          </p>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Data</th>
                  <th>Aluno</th>
                  <th>Evento</th>
                  <th>Disciplinas cobradas</th>
                </tr>
              </thead>
              <tbody>
                {[...notificacoes].reverse().map((n) => (
                  <tr key={n.id}>
                    <td>{new Date(n.criadaEm).toLocaleString("pt-BR")}</td>
                    <td>
                      {usuarios.find((u) => u.id === n.alunoId)?.nome ||
                        n.alunoId}
                    </td>
                    <td>{n.motivo.replaceAll("_", " ")}</td>
                    <td>
                      {n.disciplinas
                        .map(
                          (id) =>
                            catalogo.disciplinas.find((d) => d.id === id)?.nome,
                        )
                        .join(", ") || "Nenhuma"}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {!notificacoes.length && (
            <p className="empty">Nenhuma notificação neste semestre.</p>
          )}
        </>
      ) : (
        <div className="empty">
          Crie os cadastros e publique o primeiro currículo para abrir as
          matrículas.
        </div>
      )}
    </>
  );
}
