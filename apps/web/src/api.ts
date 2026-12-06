import type { Focus, GamePlan, Office, Roster, Schools } from "./types";

const USER_KEY = "program.devUser";

export class ApiError extends Error {
  status: number;
  code: string;

  constructor(status: number, code: string, message: string) {
    super(message);
    this.status = status;
    this.code = code;
  }
}

export function currentUser(): string | null {
  return localStorage.getItem(USER_KEY);
}

export function storeUser(name: string) {
  localStorage.setItem(USER_KEY, name);
}

export function clearUser() {
  localStorage.removeItem(USER_KEY);
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  const user = currentUser();
  if (user) {
    headers.set("X-Dev-User", user);
  }
  if (init.body) {
    headers.set("Content-Type", "application/json");
  }
  const response = await fetch(path, { ...init, headers });
  const text = await response.text();
  const body = text ? (JSON.parse(text) as { code?: string; message?: string }) : null;
  if (!response.ok) {
    throw new ApiError(response.status, body?.code ?? "error", body?.message ?? "The desk can't reach the server.");
  }
  return body as T;
}

function mutate<T>(path: string, method: string, body: unknown): Promise<T> {
  return request<T>(path, {
    method,
    headers: { "Idempotency-Key": crypto.randomUUID() },
    body: JSON.stringify(body),
  });
}

export const api = {
  signIn: () => request<{ name: string }>("/api/sign-in", { method: "POST" }),
  current: () => request<{ career: Office | null }>("/api/careers/current"),
  schools: () => request<Schools>("/api/schools"),
  roster: (careerId: string) => request<Roster>(`/api/careers/${careerId}/roster`),
  create: (coachName: string, focus: Focus, programId: string) =>
    mutate<Office>("/api/careers", "POST", { coachName, focus, programId }),
  savePlan: (careerId: string, version: number, plan: GamePlan) =>
    mutate<Office>(`/api/careers/${careerId}/game-plan`, "PUT", { version, ...plan }),
  saveRotation: (careerId: string, version: number, players: { playerId: string; minutes: number }[]) =>
    mutate<Roster>(`/api/careers/${careerId}/rotation`, "PUT", { version, players }),
  continue: (careerId: string, version: number) =>
    mutate<Office>(`/api/careers/${careerId}/continue`, "POST", { version }),
};
