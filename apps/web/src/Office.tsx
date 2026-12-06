import { useEffect, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useOutletContext } from "react-router-dom";
import { ApiError, api } from "./api";
import type { BoxPlayer, Defense, GamePlan, Office as OfficeView, Pace, ShotProfile } from "./types";

const PACES: { id: Pace; label: string }[] = [
  { id: "SLOW", label: "Slow" },
  { id: "NEUTRAL", label: "Neutral" },
  { id: "FAST", label: "Fast" },
];

const SHOTS: { id: ShotProfile; label: string }[] = [
  { id: "RIM", label: "Rim" },
  { id: "BALANCED", label: "Balanced" },
  { id: "THREE", label: "Threes" },
];

const DEFENSES: { id: Defense; label: string }[] = [
  { id: "DROP", label: "Drop" },
  { id: "PRESSURE", label: "Pressure" },
];

export function Office() {
  const seeded = useOutletContext<OfficeView>();
  const queryClient = useQueryClient();
  const career = useQuery({ queryKey: ["current"], queryFn: api.current });
  const office = career.data?.career ?? seeded;
  const [pace, setPace] = useState<Pace>(office.gamePlan?.pace ?? "NEUTRAL");
  const [shotProfile, setShotProfile] = useState<ShotProfile>(office.gamePlan?.shotProfile ?? "BALANCED");
  const [defense, setDefense] = useState<Defense>(office.gamePlan?.defense ?? "DROP");

  useEffect(() => {
    if (!office.gamePlan) {
      return;
    }
    setPace(office.gamePlan.pace);
    setShotProfile(office.gamePlan.shotProfile);
    setDefense(office.gamePlan.defense);
  }, [office.gamePlan]);

  const plan: GamePlan = { pace, shotProfile, defense };

  const savePlan = useMutation({
    mutationFn: () => api.savePlan(office.id, office.version, plan),
    onSuccess: (next) => {
      queryClient.setQueryData(["current"], { career: next });
    },
  });

  const tip = useMutation({
    mutationFn: async () => {
      const saved = await api.savePlan(office.id, office.version, plan);
      return api.continue(saved.id, saved.version);
    },
    onSuccess: (next) => {
      queryClient.setQueryData(["current"], { career: next });
      queryClient.invalidateQueries({ queryKey: ["roster", next.id] });
    },
  });

  const blocked = office.nextEvent?.continueBlocked ?? false;
  const result = office.lastResult;

  return (
    <div>
      <section>
        <h2 className="font-display text-2xl italic">Game plan</h2>
        <p className="mt-1 font-sans text-sm text-ink/70">
          This plan belongs to {office.teamName}. It stays in place for every game until you change it.
        </p>
        <div className="mt-4 grid gap-4 md:grid-cols-3">
          <Choice label="Pace" options={PACES} value={pace} onChange={setPace} />
          <Choice label="Shots" options={SHOTS} value={shotProfile} onChange={setShotProfile} />
          <Choice label="Defense" options={DEFENSES} value={defense} onChange={setDefense} />
        </div>
        {office.nextEvent ? (
          <>
            {blocked && <p className="mt-4 font-sans text-sm text-clay">{office.nextEvent.blockReason}</p>}
            <button className="btn mt-5" disabled={blocked || tip.isPending} onClick={() => tip.mutate()}>
              {tip.isPending ? "Working…" : office.nextEvent.kind === "PREP" ? "Lock in prep" : "Tip off"}
            </button>
          </>
        ) : (
          <button className="btn mt-5" disabled={savePlan.isPending} onClick={() => savePlan.mutate()}>
            {savePlan.isPending ? "Saving…" : "Save plan"}
          </button>
        )}
        {(tip.isError || savePlan.isError) && (
          <p className="mt-3 font-sans text-sm text-clay">
            {planError(tip.error ?? savePlan.error)}
          </p>
        )}
      </section>

      {result ? (
        <section className={office.nextEvent ? "mt-10" : ""}>
          <div className="flex items-end justify-between gap-4">
            <h2 className="font-display text-2xl italic">
              {result.homeTeam} {result.homeScore}, {result.awayTeam} {result.awayScore}
            </h2>
            <p className="font-sans text-sm text-brass">
              {result.countsInStandings ? "Counts in the standings" : "Exhibition · stays off the record"}
            </p>
          </div>
          {result.highlights.length > 0 && (
            <ul className="mt-4 space-y-2 border-l-2 border-brass pl-4 font-display text-lg">
              {result.highlights.map((line) => (
                <li key={line}>{line}</li>
              ))}
            </ul>
          )}
          <div className="mt-6 space-y-6">
            {result.teams.map((team) => (
              <BoxScore key={team.teamName} name={team.teamName} score={team.score} players={team.players} />
            ))}
          </div>
        </section>
      ) : (
        !office.nextEvent && <p className="font-sans text-ink/70">No result is on the desk yet.</p>
      )}
    </div>
  );
}

function Choice<T extends string>({
  label,
  options,
  value,
  onChange,
}: {
  label: string;
  options: { id: T; label: string }[];
  value: T;
  onChange: (value: T) => void;
}) {
  return (
    <fieldset>
      <legend className="font-sans text-xs font-semibold uppercase tracking-widest text-brass">{label}</legend>
      <div className="mt-2 flex flex-wrap gap-2">
        {options.map((option) => (
          <label
            key={option.id}
            className={`cursor-pointer border px-3 py-1 font-sans text-sm ${value === option.id ? "border-clay bg-white text-clay" : "border-paper-dark"}`}
          >
            <input
              className="sr-only"
              type="radio"
              name={label}
              checked={value === option.id}
              onChange={() => onChange(option.id)}
            />
            {option.label}
          </label>
        ))}
      </div>
    </fieldset>
  );
}

function planError(error: unknown) {
  return error instanceof ApiError ? error.message : "That change did not go through.";
}

function BoxScore({ name, score, players }: { name: string; score: number; players: BoxPlayer[] }) {
  const dressed = players.filter((player) => player.minutes > 0);
  const bench = players.length - dressed.length;
  return (
    <div>
      <h3 className="font-sans text-sm font-semibold uppercase tracking-widest">
        {name} <span className="text-clay">{score}</span>
      </h3>
      <div className="mt-2 overflow-x-auto">
        <table className="w-full border-collapse font-sans text-sm">
          <thead>
            <tr className="border-b border-ink/20 text-left text-xs uppercase tracking-wider text-ink/60">
              <th className="py-1 pr-3 font-medium">Player</th>
              <th className="px-2 font-medium">Min</th>
              <th className="px-2 font-medium">Pts</th>
              <th className="px-2 font-medium">Reb</th>
              <th className="px-2 font-medium">Ast</th>
              <th className="px-2 font-medium">Stl</th>
              <th className="px-2 font-medium">Blk</th>
              <th className="px-2 font-medium">TO</th>
              <th className="px-2 font-medium">FG</th>
              <th className="px-2 font-medium">3PT</th>
              <th className="px-2 font-medium">FT</th>
            </tr>
          </thead>
          <tbody>
            {dressed.map((player) => (
              <tr key={player.playerId} className="border-b border-paper-dark">
                <td className="py-1 pr-3">{player.name}</td>
                <td className="px-2 tabular-nums">{player.minutes}</td>
                <td className="px-2 tabular-nums">{player.points}</td>
                <td className="px-2 tabular-nums">{player.rebounds}</td>
                <td className="px-2 tabular-nums">{player.assists}</td>
                <td className="px-2 tabular-nums">{player.steals}</td>
                <td className="px-2 tabular-nums">{player.blocks}</td>
                <td className="px-2 tabular-nums">{player.turnovers}</td>
                <td className="px-2 tabular-nums">{player.fieldGoalsMade}-{player.fieldGoalsAttempted}</td>
                <td className="px-2 tabular-nums">{player.threesMade}-{player.threesAttempted}</td>
                <td className="px-2 tabular-nums">{player.freeThrowsMade}-{player.freeThrowsAttempted}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {bench > 0 && <p className="mt-2 font-sans text-xs text-ink/60">{bench} on the bench did not play.</p>}
    </div>
  );
}
