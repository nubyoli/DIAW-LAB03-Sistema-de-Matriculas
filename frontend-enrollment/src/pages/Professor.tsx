import { useEffect, useState } from "react";
import { api } from "../api";
import type { AlunoTurma } from "../types";
import { Periodo } from "../App";
import type { PageProps } from "../App";
export function Professor({ catalogo, semestre, user, falha }: PageProps) {
  const [selecionada, setSelecionada] = useState("");
  const [alunos, setAlunos] = useState<AlunoTurma[]>([]);
  const [loading, setLoading] = useState(false);
  const turmas = catalogo.disciplinas.filter(
    (d) => d.professorId === user.id && semestre?.disciplinaIds.includes(d.id),
  );
  const disciplina = turmas.find((d) => d.id === selecionada) || turmas[0];
  useEffect(() => {
    let ativo = true;
    // oxlint-disable-next-line react/set-state-in-effect -- limpa a consulta anterior
    setAlunos([]);
    if (!disciplina || !semestre) return;
    setLoading(true);
    api<AlunoTurma[]>(
      `/professor/semestres/${semestre.id}/disciplinas/${disciplina.id}/alunos`,
    )
      .then((d) => {
        if (ativo) setAlunos(d);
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
  }, [disciplina, semestre, falha]);
  return (
    <>
      <div className="page-title">
        <h1>Ensinar também é transformar.</h1>
        <p>Olá, {user.nome}. Consulte os alunos das suas disciplinas.</p>
      </div>
      {semestre && <Periodo semestre={semestre} />}
      {!disciplina ? (
        <div className="empty">
          Nenhuma turma atribuída a você neste semestre.
        </div>
      ) : (
        <>
          <label className="filter">
            Minha disciplina
            <select
              value={disciplina.id}
              onChange={(e) => setSelecionada(e.target.value)}
            >
              {turmas.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.nome}
                </option>
              ))}
            </select>
          </label>
          <div className="teacher-layout">
            <article className="dark-card">
              <span className="eyebrow">MINHA DISCIPLINA</span>
              <h2>{disciplina.nome}</h2>
              <p>
                {disciplina.codigo} ·{" "}
                {catalogo.cursos.find((c) => c.id === disciplina.cursoId)?.nome}
              </p>
              <hr />
              <h1>
                {alunos.filter((a) => a.situacao === "CONFIRMADA").length}
              </h1>
              <p>alunos confirmados / 60 vagas</p>
              <p>
                {disciplina.creditos} créditos · Semestre {semestre?.nome}
              </p>
              {semestre?.canceladas.includes(disciplina.id) && (
                <p>Turma cancelada por falta de alunos.</p>
              )}
            </article>
            <section>
              <h2>Alunos matriculados</h2>
              {loading ? (
                <p role="status">Carregando alunos…</p>
              ) : (
                <>
                  <p className="muted">
                    {alunos.length} registros, incluindo reservas identificadas
                    abaixo.
                  </p>
                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>Matrícula</th>
                          <th>Nome do aluno</th>
                          <th>Curso</th>
                          <th>Situação</th>
                        </tr>
                      </thead>
                      <tbody>
                        {alunos.map((a) => (
                          <tr key={a.id}>
                            <td>{a.identificacao}</td>
                            <td>{a.nome}</td>
                            <td>{a.curso}</td>
                            <td>
                              {a.situacao === "RESERVA"
                                ? "Reserva"
                                : "Confirmada"}
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                  {!alunos.length && (
                    <div className="empty">
                      Nenhum aluno inscrito nesta turma.
                    </div>
                  )}
                </>
              )}
            </section>
          </div>
        </>
      )}
    </>
  );
}
