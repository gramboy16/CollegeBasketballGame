import type { RosterPlayer, SharedPair } from "./types";

/** Matches Chemistry.java. Freshmen and new arrivals sit at 0. Five seniors who have shared a season sit at the cap. */
const CAP = 6;
const MINUTES_FULL = 800;

export function programYears(classYear: string, origin: string): number {
  if (origin === "RECRUIT" || origin === "PORTAL") {
    return 1;
  }
  switch (classYear) {
    case "FRESHMAN":
      return 1;
    case "SOPHOMORE":
      return 2;
    case "JUNIOR":
      return 3;
    case "SENIOR":
      return 4;
    default:
      return 1;
  }
}

export function lineupChemistry(ids: string[], players: RosterPlayer[], pairs: SharedPair[]): number | null {
  if (ids.length !== 5) {
    return null;
  }
  const byId = new Map(players.map((player) => [player.id, player]));
  const group = ids.map((id) => byId.get(id));
  if (group.some((player) => !player)) {
    return null;
  }
  const minutes = new Map(pairs.map((pair) => [`${pair.playerLow}|${pair.playerHigh}`, pair.minutes]));
  let total = 0;
  let count = 0;
  for (let i = 0; i < group.length; i++) {
    for (let j = i + 1; j < group.length; j++) {
      const left = group[i]!;
      const right = group[j]!;
      const years = Math.min(programYears(left.classYear, left.origin), programYears(right.classYear, right.origin));
      const yearSignal = clamp((years - 1) / 3);
      const key = left.id < right.id ? `${left.id}|${right.id}` : `${right.id}|${left.id}`;
      const minuteSignal = clamp((minutes.get(key) ?? 0) / MINUTES_FULL);
      total += (yearSignal + minuteSignal) * (CAP / 2);
      count++;
    }
  }
  return count === 0 ? 0 : total / count;
}

function clamp(signal: number) {
  return Math.max(0, Math.min(1, signal));
}
