import type {
  CareerTeam,
  FinalGame,
  Focus,
  GameBox,
  GamePlan,
  Leader,
  LeaderStat,
  Office,
  PlayerCard,
  Roster,
  RotationMatrix,
  ScheduleGame,
  Schools,
  SimSpan,
  Standing,
  TeamRoster,
} from "./types";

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
  standings: (careerId: string) => request<Standing[]>(`/api/careers/${careerId}/standings`),
  teams: (careerId: string) => request<CareerTeam[]>(`/api/careers/${careerId}/teams`),
  team: (careerId: string, teamId: string) => request<TeamRoster>(`/api/careers/${careerId}/teams/${teamId}`),
  leaders: (careerId: string, stat: LeaderStat) =>
    request<Leader[]>(`/api/careers/${careerId}/leaders?stat=${stat}`),
  player: (careerId: string, playerId: string) =>
    request<PlayerCard>(`/api/careers/${careerId}/players/${playerId}`),
  games: (careerId: string) => request<FinalGame[]>(`/api/careers/${careerId}/games`),
  schedule: (careerId: string) => request<ScheduleGame[]>(`/api/careers/${careerId}/schedule`),
  game: (careerId: string, gameId: string) => request<GameBox>(`/api/careers/${careerId}/games/${gameId}`),
  create: (coachName: string, focus: Focus, programId: string) =>
    mutate<Office>("/api/careers", "POST", { coachName, focus, programId }),
  savePlan: (careerId: string, version: number, plan: GamePlan) =>
    mutate<Office>(`/api/careers/${careerId}/game-plan`, "PUT", { version, ...plan }),
  saveRotation: (careerId: string, version: number, players: { playerId: string; minutes: number }[]) =>
    mutate<Roster>(`/api/careers/${careerId}/rotation`, "PUT", { version, players }),
  rotationMatrix: (careerId: string) => request<RotationMatrix>(`/api/careers/${careerId}/rotation-matrix`),
  saveRotationMatrix: (careerId: string, version: number, matrix: { regulation: string[][]; overtime: string[]; garbage: string[] }) =>
    mutate<RotationMatrix>(`/api/careers/${careerId}/rotation-matrix`, "PUT", { version, ...matrix }),
  sim: (careerId: string, version: number, span: SimSpan) =>
    mutate<Office>(`/api/careers/${careerId}/sim`, "POST", { version, span }),
};
