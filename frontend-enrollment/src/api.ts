let csrf: { token: string; headerName: string } | undefined;
export class ApiError extends Error {
  status: number;
  constructor(message: string, status: number) {
    super(message);
    this.status = status;
  }
}
export async function renovarCsrf() {
  const r = await fetch("/api/auth/csrf", { credentials: "same-origin" });
  if (!r.ok)
    throw new Error("Não foi possível iniciar a sessão. Confira o backend.");
  csrf = await r.json();
}
export async function api<T>(
  path: string,
  method = "GET",
  body?: unknown,
): Promise<T> {
  const headers: Record<string, string> = {};
  if (method !== "GET") {
    if (!csrf) await renovarCsrf();
    headers[csrf!.headerName] = csrf!.token;
  }
  if (body !== undefined)
    headers["Content-Type"] =
      body instanceof URLSearchParams
        ? "application/x-www-form-urlencoded"
        : "application/json";
  let r: Response;
  try {
    r = await fetch(`/api${path}`, {
      method,
      credentials: "same-origin",
      headers,
      body:
        body === undefined
          ? undefined
          : body instanceof URLSearchParams
            ? body.toString()
            : JSON.stringify(body),
    });
  } catch {
    throw new Error(
      "Não foi possível conectar ao servidor. Confira se o backend está em execução.",
    );
  }
  if (!r.ok) {
    const error = await r.json().catch(() => ({}));
    throw new ApiError(
      error.message || "Não foi possível concluir a operação.",
      r.status,
    );
  }
  const text = await r.text();
  return text ? (JSON.parse(text) as T) : (undefined as T);
}
