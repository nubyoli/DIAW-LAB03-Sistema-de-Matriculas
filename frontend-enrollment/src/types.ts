export type Perfil = "ALUNO" | "PROFESSOR" | "SECRETARIA";
export interface Usuario {
  id: string;
  nome: string;
  login: string;
  perfil: Perfil;
  identificacao: string;
  cursoId: string;
  departamento: string;
}
export interface Curso {
  id: string;
  nome: string;
  creditos: number;
}
export interface Disciplina {
  id: string;
  codigo: string;
  nome: string;
  creditos: number;
  cursoId: string;
  professorId: string;
}
export interface Catalogo {
  cursos: Curso[];
  disciplinas: Disciplina[];
  professores: { id: string; nome: string }[];
}
export interface Semestre {
  id: string;
  nome: string;
  inicio: string;
  fim: string;
  aberto: boolean;
  encerrado: boolean;
  disciplinaIds: string[];
  canceladas: string[];
  ofertas: { disciplinaId: string; inscritos: number; confirmados: number }[];
}
export interface Matricula {
  alunoId: string;
  disciplinaId: string;
  tipo: "OBRIGATORIA" | "ALTERNATIVA";
  situacao: "CONFIRMADA" | "RESERVA" | "CANCELADA";
}
export interface Notificacao {
  id: string;
  alunoId: string;
  criadaEm: string;
  motivo: string;
  disciplinas: string[];
  destino: string;
}
export interface Minhas {
  matriculas: Matricula[];
  notificacoes: Notificacao[];
}
export interface AlunoTurma {
  id: string;
  nome: string;
  identificacao: string;
  curso: string;
  situacao: string;
}
