import { useEffect, useState } from "react";
import type { FormEvent } from "react";
import { api } from "../api";
import type { Curso, Disciplina, Usuario } from "../types";
import type { PageProps } from "../App";
type Tipo = "ALUNO" | "PROFESSOR" | "SECRETARIA" | "CURSO" | "DISCIPLINA";
type Registro = Partial<Usuario & Curso & Disciplina>;
export function Cadastros({
  catalogo,
  busy,
  executar,
  falha,
  revision,
}: PageProps) {
  const [tipo, setTipo] = useState<Tipo>("ALUNO");
  const [usuarios, setUsuarios] = useState<Usuario[]>([]);
  const [editando, setEditando] = useState<Registro>({});
  const [formKey, setFormKey] = useState(0);
  useEffect(() => {
    let ativo = true;
    api<Usuario[]>("/secretaria/usuarios")
      .then((d) => {
        if (ativo) setUsuarios(d);
      })
      .catch(falha);
    return () => {
      ativo = false;
    };
  }, [revision, falha]);
  const pessoa = ["ALUNO", "PROFESSOR", "SECRETARIA"].includes(tipo);
  const endpoint = pessoa
    ? "usuarios"
    : tipo === "CURSO"
      ? "cursos"
      : "disciplinas";
  const registros = pessoa
    ? usuarios.filter((u) => u.perfil === tipo)
    : tipo === "CURSO"
      ? catalogo.cursos
      : catalogo.disciplinas;
  function limpar() {
    setEditando({});
    setFormKey((k) => k + 1);
  }
  async function salvar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const data = new FormData(e.currentTarget);
    const texto = (name: string) => String(data.get(name) || "");
    const body = pessoa
      ? {
          nome: texto("nome"),
          login: editando.login || texto("login"),
          senha: texto("senha"),
          perfil: tipo,
          identificacao: texto("identificacao"),
          cursoId: tipo === "ALUNO" ? texto("cursoId") : null,
          departamento: texto("departamento"),
        }
      : tipo === "CURSO"
        ? { nome: texto("nome"), creditos: Number(data.get("creditos")) }
        : {
            nome: texto("nome"),
            codigo: texto("codigo"),
            creditos: Number(data.get("creditos")),
            cursoId: texto("cursoId"),
            professorId: texto("professorId"),
          };
    await executar(async () => {
      await api(
        `/secretaria/${endpoint}${editando.id ? "/" + editando.id : ""}`,
        editando.id ? "PUT" : "POST",
        body,
      );
      limpar();
    }, "Cadastro salvo com sucesso.");
  }
  const nomes: Record<Tipo, string> = {
    ALUNO: "Alunos",
    PROFESSOR: "Professores",
    SECRETARIA: "Secretaria",
    CURSO: "Cursos",
    DISCIPLINA: "Disciplinas",
  };
  return (
    <>
      <div className="page-title">
        <h1>Cada detalhe em seu lugar.</h1>
        <p>
          Mantenha as informações acadêmicas de alunos, professores, cursos e
          disciplinas.
        </p>
      </div>
      <div className="tabs" role="group" aria-label="Tipo de cadastro">
        {(Object.keys(nomes) as Tipo[]).map((t) => (
          <button
            key={t}
            className={tipo === t ? "active" : ""}
            onClick={() => {
              setTipo(t);
              limpar();
            }}
          >
            {nomes[t]}
          </button>
        ))}
      </div>
      <div className="registration-layout">
        <form
          className="card"
          onSubmit={salvar}
          key={`${tipo}-${editando.id}-${formKey}`}
        >
          <h2>{editando.id ? "Editar cadastro" : "Novo cadastro"}</h2>
          <label>
            Nome
            <input
              name="nome"
              required
              maxLength={100}
              defaultValue={editando.nome}
            />
          </label>
          {pessoa ? (
            <>
              <label>
                Usuário
                <input
                  name="login"
                  required
                  pattern="[a-z0-9._-]{3,60}"
                  title="De 3 a 60 letras minúsculas, números, ponto, hífen ou sublinhado"
                  disabled={!!editando.id}
                  defaultValue={editando.login}
                  autoComplete="off"
                />
              </label>
              <label>
                {editando.id ? "Nova senha (opcional)" : "Senha"}
                <input
                  name="senha"
                  type="password"
                  required={!editando.id}
                  minLength={8}
                  maxLength={72}
                  autoComplete="new-password"
                />
              </label>
              <label>
                {tipo === "ALUNO" ? "Matrícula / RA" : "Identificação"}
                <input
                  name="identificacao"
                  required
                  maxLength={40}
                  defaultValue={editando.identificacao}
                />
              </label>
              {tipo === "PROFESSOR" && (
                <label>
                  Departamento
                  <input
                    name="departamento"
                    maxLength={100}
                    defaultValue={editando.departamento}
                  />
                </label>
              )}
            </>
          ) : (
            <>
              {tipo === "DISCIPLINA" && (
                <label>
                  Código
                  <input
                    name="codigo"
                    required
                    maxLength={30}
                    defaultValue={editando.codigo}
                  />
                </label>
              )}
              <label>
                Créditos
                <input
                  name="creditos"
                  type="number"
                  required
                  min={1}
                  max={tipo === "CURSO" ? 1000 : 100}
                  defaultValue={editando.creditos}
                />
              </label>
            </>
          )}
          {(tipo === "ALUNO" || tipo === "DISCIPLINA") && (
            <label>
              Curso
              <select
                name="cursoId"
                required
                defaultValue={editando.cursoId || ""}
              >
                <option value="">Selecione um curso</option>
                {catalogo.cursos.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.nome}
                  </option>
                ))}
              </select>
            </label>
          )}
          {tipo === "DISCIPLINA" && (
            <label>
              Professor responsável
              <select
                name="professorId"
                required
                defaultValue={editando.professorId || ""}
              >
                <option value="">Selecione um professor</option>
                {catalogo.professores.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.nome}
                  </option>
                ))}
              </select>
            </label>
          )}
          <div className="actions">
            <button className="primary" disabled={busy}>
              {busy ? "Salvando…" : "Salvar cadastro"}
            </button>
            {editando.id && (
              <button type="button" onClick={limpar}>
                Cancelar edição
              </button>
            )}
          </div>
        </form>
        <section>
          <h2>{nomes[tipo]} cadastrados</h2>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Nome</th>
                  <th>Identificação</th>
                  <th>Ações</th>
                </tr>
              </thead>
              <tbody>
                {registros.map((r) => (
                  <tr key={r.id}>
                    <td>{r.nome}</td>
                    <td>
                      {"identificacao" in r
                        ? String(r.identificacao)
                        : "codigo" in r
                          ? String(r.codigo)
                          : `${r.creditos} créditos`}
                    </td>
                    <td>
                      <div className="actions">
                        <button
                          disabled={busy}
                          onClick={() => {
                            setEditando(r);
                            setFormKey((k) => k + 1);
                          }}
                        >
                          Editar
                        </button>
                        <button
                          className="danger"
                          disabled={busy}
                          onClick={() => {
                            if (
                              window.confirm(
                                `Excluir ${r.nome}? Registros com vínculos serão preservados.`,
                              )
                            )
                              void executar(async () => {
                                await api(
                                  `/secretaria/${endpoint}/${r.id}`,
                                  "DELETE",
                                );
                                limpar();
                              }, "Registro excluído.");
                          }}
                        >
                          Excluir
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {!registros.length && (
            <div className="empty">
              Nenhum registro. Use o formulário para cadastrar.
            </div>
          )}
          <p className="small muted">
            Cadastre primeiro o curso e o professor, depois o aluno e a
            disciplina. Registros com vínculos são protegidos contra exclusão.
          </p>
        </section>
      </div>
    </>
  );
}
