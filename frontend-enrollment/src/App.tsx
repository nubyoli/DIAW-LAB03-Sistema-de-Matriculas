import { useCallback, useEffect, useState } from "react";
import type { FormEvent } from "react";
import { api, ApiError, renovarCsrf } from "./api";
import type { Catalogo, Semestre, Usuario } from "./types";
import { Aluno } from "./pages/Aluno";
import { Professor } from "./pages/Professor";
import { Secretaria } from "./pages/Secretaria";
import { Cadastros } from "./pages/Cadastros";
import "./App.css";
export default function App() {
  const [user, setUser] = useState<Usuario | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [page, setPage] = useState("principal");
  const [catalogo, setCatalogo] = useState<Catalogo>({
    cursos: [],
    disciplinas: [],
    professores: [],
  });
  const [semestres, setSemestres] = useState<Semestre[]>([]);
  const [semestreId, setSemestreId] = useState("");
  const [revision, setRevision] = useState(0);
  async function carregar() {
    const [c, s] = await Promise.all([
      api<Catalogo>("/catalogo"),
      api<Semestre[]>("/semestres"),
    ]);
    setCatalogo(c);
    setSemestres(s);
    setSemestreId((id) => (s.some((x) => x.id === id) ? id : s[0]?.id || ""));
  }
  const falha = useCallback((e: unknown) => {
    setError(e instanceof Error ? e.message : "Ocorreu um erro inesperado.");
    if (e instanceof ApiError && e.status === 401) setUser(null);
  }, []);
  useEffect(() => {
    api<Usuario>("/auth/me")
      .then(async (u) => {
        setUser(u);
        await carregar();
      })
      .catch((e) => {
        if (!(e instanceof ApiError && e.status === 401)) falha(e);
      })
      .finally(() => setLoading(false));
  }, [falha]);
  async function executar(task: () => Promise<unknown>, message: string) {
    setBusy(true);
    setError("");
    setNotice("");
    try {
      await task();
      await carregar();
      setRevision((r) => r + 1);
      setNotice(message);
    } catch (e) {
      falha(e);
    } finally {
      setBusy(false);
    }
  }
  async function login(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    setBusy(true);
    setError("");
    try {
      await renovarCsrf();
      await api(
        "/auth/login",
        "POST",
        new URLSearchParams({
          username: String(data.get("login")),
          password: String(data.get("senha")),
        }),
      );
      await renovarCsrf();
      const u = await api<Usuario>("/auth/me");
      setUser(u);
      setPage("principal");
      setNotice("");
      await carregar();
    } catch (e) {
      falha(e);
    } finally {
      setBusy(false);
    }
  }
  const semestre = semestres.find((s) => s.id === semestreId);
  if (loading)
    return (
      <div className="loading" role="status">
        Preparando seu portal…
      </div>
    );
  if (!user)
    return (
      <div className="login-layout">
        <section className="manifesto">
          <div className="brand">
            HOGWARTS<small>UNIVERSIDADE DE MAGIA</small>
          </div>
          <div>
            <span className="eyebrow gold">UM NOVO SEMESTRE</span>
            <h1>
              O conhecimento
              <br />é a sua melhor
              <br />
              magia.
            </h1>
            <p>
              Seu percurso começa com uma escolha.
              <br />
              Organize suas disciplinas e prepare-se
              <br />
              para o próximo capítulo.
            </p>
          </div>
          <i>Draco dormiens nunquam titillandus.</i>
          <small>PORTAL ACADÊMICO / EST. 990</small>
        </section>
        <main className="login-main">
          <form onSubmit={login}>
            <span className="eyebrow">PORTAL ACADÊMICO</span>
            <h2>Bem-vindo de volta.</h2>
            <p className="muted">Entre para cuidar do seu próximo semestre.</p>
            {error && (
              <div role="alert" className="alert error">
                {error}
              </div>
            )}
            <label>
              Usuário
              <input
                name="login"
                autoComplete="username"
                required
                maxLength={60}
              />
            </label>
            <label>
              Senha
              <input
                name="senha"
                type="password"
                autoComplete="current-password"
                required
                maxLength={72}
              />
            </label>
            <button className="primary full" disabled={busy}>
              {busy ? "Entrando…" : "Entrar no portal →"}
            </button>
            <p className="muted small">
              Use o acesso fornecido pela secretaria acadêmica.
            </p>
          </form>
          <p className="muted small">
            Precisa de ajuda? Fale com a secretaria acadêmica.
          </p>
        </main>
      </div>
    );
  const isAluno = user.perfil === "ALUNO";
  const props = { catalogo, semestre, user, busy, executar, falha, revision };
  return (
    <div className="portal">
      <aside className="sidebar">
        <div className="brand">
          HOGWARTS<small>UNIVERSIDADE DE MAGIA</small>
        </div>
        <nav aria-label="Menu principal">
          <span className="eyebrow">
            PORTAL{" "}
            {user.perfil === "SECRETARIA"
              ? "DA SECRETARIA"
              : isAluno
                ? "DO ALUNO"
                : "DO PROFESSOR"}
          </span>
          <button
            className={page === "principal" ? "active" : ""}
            onClick={() => {
              setPage("principal");
              setNotice("");
              setError("");
            }}
          >
            {isAluno
              ? "Matrícula"
              : user.perfil === "PROFESSOR"
                ? "Minhas turmas"
                : "Visão geral"}
          </button>
          {user.perfil !== "PROFESSOR" && (
            <button
              className={page === "secundaria" ? "active" : ""}
              onClick={() => {
                setPage("secundaria");
                setNotice("");
                setError("");
              }}
            >
              {isAluno ? "Minhas disciplinas" : "Cadastros"}
            </button>
          )}
        </nav>
        <footer>
          <strong>{user.nome}</strong>
          <p className="small muted">{user.identificacao}</p>
          <button
            className="text-button"
            disabled={busy}
            onClick={async () => {
              try {
                await api("/auth/logout", "POST");
                setUser(null);
                setNotice("");
                setError("");
              } catch (e) {
                falha(e);
              }
            }}
          >
            Sair do portal ↗
          </button>
        </footer>
      </aside>
      <main className="workspace">
        <header className="topbar">
          <span>
            Portal acadêmico /{" "}
            {page === "secundaria"
              ? isAluno
                ? "Minhas disciplinas"
                : "Cadastros"
              : "Visão geral"}
          </span>
          <label className="semester-picker">
            Semestre{" "}
            <select
              aria-label="Semestre"
              value={semestreId}
              onChange={(e) => {
                setSemestreId(e.target.value);
                setNotice("");
                setError("");
              }}
            >
              {semestres.length === 0 && (
                <option value="">Nenhum cadastrado</option>
              )}
              {semestres.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.nome}
                </option>
              ))}
            </select>
          </label>
        </header>
        {error && (
          <div className="alert error" role="alert">
            {error}
          </div>
        )}
        {notice && (
          <div className="alert" role="status">
            ✓ {notice}
          </div>
        )}
        {user.perfil === "ALUNO" ? (
          <Aluno {...props} minhas={page === "secundaria"} />
        ) : user.perfil === "PROFESSOR" ? (
          <Professor {...props} />
        ) : page === "secundaria" ? (
          <Cadastros {...props} />
        ) : (
          <Secretaria {...props} />
        )}
      </main>
    </div>
  );
}
export interface PageProps {
  catalogo: Catalogo;
  semestre?: Semestre;
  user: Usuario;
  busy: boolean;
  executar: (task: () => Promise<unknown>, message: string) => Promise<void>;
  falha: (e: unknown) => void;
  revision: number;
}
function dataBR(value: string) {
  return new Date(`${value}T12:00:00`).toLocaleDateString("pt-BR");
}
export function Periodo({ semestre }: { semestre: Semestre }) {
  return (
    <div className="alert">
      <strong>
        {semestre.aberto
          ? "● Matrículas abertas"
          : semestre.encerrado
            ? "Período encerrado"
            : "Fora do período de matrículas"}
      </strong>
      <p>
        Período de matrícula · {dataBR(semestre.inicio)} a{" "}
        {dataBR(semestre.fim)}. Alterações disponíveis somente durante o
        período.
      </p>
    </div>
  );
}
