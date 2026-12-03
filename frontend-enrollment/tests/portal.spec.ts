import { test, expect } from "@playwright/test";
import type { Page } from "@playwright/test";
async function entrar(page: Page, login: string) {
  await page.goto("/");
  await page.getByLabel("Usuário", { exact: true }).fill(login);
  await page.getByLabel("Senha", { exact: true }).fill("Magia123!");
  await page.getByRole("button", { name: "Entrar no portal" }).click();
  await expect(
    page.getByRole("button", { name: "Sair do portal" }),
  ).toBeVisible();
}
test("login rejeita senha inválida e mantém a tela utilizável", async ({
  page,
}) => {
  await page.goto("/");
  await page.getByLabel("Usuário", { exact: true }).fill("hermione.granger");
  await page.getByLabel("Senha", { exact: true }).fill("incorreta");
  await page.getByRole("button", { name: "Entrar no portal" }).click();
  await expect(page.getByRole("alert")).toContainText(
    "Usuário ou senha inválidos",
  );
});
test("aluno confirma, persiste, cancela e restaura uma matrícula", async ({
  page,
}) => {
  const errors: string[] = [];
  page.on("pageerror", (e) => errors.push(e.message));
  await entrar(page, "hermione.granger");
  await expect(page.getByLabel("Seleção para Transfiguração")).toHaveValue(
    "OBRIGATORIA",
  );
  await page.getByRole("button", { name: "Confirmar matrícula" }).click();
  await expect(page.getByRole("status")).toContainText("Matrícula atualizada");
  await page
    .getByRole("button", { name: "Minhas disciplinas", exact: true })
    .click();
  await expect(page.getByText("4 disciplinas", { exact: true })).toBeVisible();
  page.on("dialog", (d) => d.accept());
  await page
    .getByRole("row")
    .filter({ hasText: "Transfiguração" })
    .getByRole("button", { name: "Cancelar", exact: true })
    .click();
  await expect(page.getByText("3 disciplinas", { exact: true })).toBeVisible();
  await page.reload();
  await page
    .getByRole("button", { name: "Minhas disciplinas", exact: true })
    .click();
  await expect(page.getByText("3 disciplinas", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Matrícula", exact: true }).click();
  await page
    .getByLabel("Seleção para Transfiguração")
    .selectOption("OBRIGATORIA");
  await page.getByRole("button", { name: "Confirmar matrícula" }).click();
  await expect(page.getByRole("status")).toBeVisible();
  await page.getByRole("button", { name: "Sair do portal" }).click();
  await expect(
    page.getByRole("heading", { name: "Bem-vindo de volta." }),
  ).toBeVisible();
  expect(errors).toEqual([]);
});
test("professor consulta os alunos reais da sua turma", async ({ page }) => {
  await entrar(page, "minerva.mcgonagall");
  await expect(
    page.getByRole("cell", { name: "Hermione Granger", exact: true }),
  ).toBeVisible();
  await expect(
    page.getByRole("cell", { name: "Harry Potter", exact: true }),
  ).toBeVisible();
});
test("secretaria cadastra, edita e exclui curso sem vínculos", async ({
  page,
}) => {
  await entrar(page, "secretaria");
  await page.getByRole("button", { name: "Cadastros", exact: true }).click();
  await page.getByRole("button", { name: "Cursos", exact: true }).click();
  await page.getByLabel("Nome", { exact: true }).fill("Curso E2E");
  await page.getByLabel("Créditos", { exact: true }).fill("120");
  await page.getByRole("button", { name: "Salvar cadastro" }).click();
  await expect(
    page.getByRole("cell", { name: "Curso E2E", exact: true }),
  ).toBeVisible();
  await page
    .getByRole("row")
    .filter({ hasText: "Curso E2E" })
    .getByRole("button", { name: "Editar" })
    .click();
  await page.getByLabel("Nome", { exact: true }).fill("Curso E2E editado");
  await page.getByRole("button", { name: "Salvar cadastro" }).click();
  await expect(
    page.getByRole("cell", { name: "Curso E2E editado", exact: true }),
  ).toBeVisible();
  page.on("dialog", (d) => d.accept());
  await page
    .getByRole("row")
    .filter({ hasText: "Curso E2E editado" })
    .getByRole("button", { name: "Excluir" })
    .click();
  await expect(
    page.getByRole("cell", { name: "Curso E2E editado", exact: true }),
  ).toHaveCount(0);
});
test("layout móvel mantém navegação e formulário acessíveis", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await entrar(page, "hermione.granger");
  await expect(
    page.getByRole("button", { name: "Confirmar matrícula" }),
  ).toBeVisible();
  expect(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= window.innerWidth,
    ),
  ).toBe(true);
});
