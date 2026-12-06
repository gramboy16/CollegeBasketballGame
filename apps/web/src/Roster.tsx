import { useEffect, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useOutletContext } from "react-router-dom";
import { ApiError, api } from "./api";
import type { Office, RosterPlayer } from "./types";

export function Roster() {
  const office = useOutletContext<Office>();
  const queryClient = useQueryClient();
  const roster = useQuery({
    queryKey: ["roster", office.id],
    queryFn: () => api.roster(office.id),
  });
  const [minutes, setMinutes] = useState<Record<string, number>>({});

  useEffect(() => {
    if (!roster.data) {
      return;
    }
    const next: Record<string, number> = {};
    for (const player of roster.data.players) {
      next[player.id] = player.minutes;
    }
    setMinutes(next);
  }, [roster.data]);

  const assigned = Object.values(minutes).reduce((sum, value) => sum + value, 0);
  const ready = roster.data && assigned === roster.data.minutesRequired;

  const save = useMutation({
    mutationFn: () => {
      const players = (roster.data?.players ?? []).map((player) => ({
        playerId: player.id,
        minutes: minutes[player.id] ?? 0,
      }));
      return api.saveRotation(office.id, office.version, players);
    },
    onSuccess: (saved) => {
      queryClient.setQueryData(["roster", office.id], saved);
      queryClient.invalidateQueries({ queryKey: ["current"] });
    },
  });

  if (roster.isLoading) {
    return <p className="font-sans text-ink/70">Pulling the roster…</p>;
  }
  if (roster.isError || !roster.data) {
    return (
      <div>
        <p className="font-sans">{roster.error instanceof Error ? roster.error.message : "The roster did not load."}</p>
        <button className="btn mt-4" onClick={() => roster.refetch()}>Try again</button>
      </div>
    );
  }

  return (
    <div>
      <div className="flex items-end justify-between gap-4">
        <div>
          <h2 className="font-display text-2xl italic">{roster.data.teamName}</h2>
          <p className="mt-1 font-sans text-sm text-ink/70">
            Minutes must sum to {roster.data.minutesRequired}. A player is less effective past the stamina line, which bottoms out at 85% eight minutes over.
          </p>
        </div>
        <p className={`font-display text-3xl ${ready ? "text-ink" : "text-clay"}`}>
          {assigned}
          <span className="text-lg text-ink/50">/{roster.data.minutesRequired}</span>
        </p>
      </div>
      <div className="mt-4 overflow-x-auto">
        <table className="w-full border-collapse font-sans text-sm">
          <thead>
            <tr className="border-b border-ink/20 text-left text-xs uppercase tracking-wider text-ink/60">
              <th className="py-2 pr-3 font-medium">Player</th>
              <th className="px-2 font-medium">Pos</th>
              <th className="px-2 font-medium">Year</th>
              <th className="px-2 font-medium">Ovr</th>
              <th className="px-2 font-medium">Min</th>
            </tr>
          </thead>
          <tbody>
            {roster.data.players.map((player) => (
              <PlayerRow
                key={player.id}
                player={player}
                minutes={minutes[player.id] ?? 0}
                onMinutes={(value) => setMinutes((current) => ({ ...current, [player.id]: value }))}
              />
            ))}
          </tbody>
        </table>
      </div>
      <button className="btn mt-5" disabled={!ready || save.isPending} onClick={() => save.mutate()}>
        {save.isPending ? "Saving…" : "Save rotation"}
      </button>
      {!ready && <p className="mt-2 font-sans text-sm text-clay">The rotation has to add up to 200 before it can be saved.</p>}
      {save.isError && (
        <p className="mt-2 font-sans text-sm text-clay">
          {save.error instanceof ApiError ? save.error.message : "The rotation was not saved."}
        </p>
      )}
    </div>
  );
}

function PlayerRow({
  player,
  minutes,
  onMinutes,
}: {
  player: RosterPlayer;
  minutes: number;
  onMinutes: (minutes: number) => void;
}) {
  return (
    <tr className="border-b border-paper-dark">
      <td className="py-2 pr-3">
        <span className="font-medium">{player.name}</span>
        <span className="ml-2 text-xs uppercase tracking-wide text-ink/45">{player.origin.toLowerCase()}</span>
      </td>
      <td className="px-2">{player.position}</td>
      <td className="px-2 capitalize">{player.classYear.toLowerCase()}</td>
      <td className="px-2 tabular-nums">{player.overall}</td>
      <td className="px-2">
        <input
          aria-label={`Minutes for ${player.name}`}
          type="number"
          min={0}
          max={40}
          value={minutes}
          onChange={(event) => onMinutes(clampMinutes(event.target.value))}
          className="w-16 border border-paper-dark bg-white px-2 py-1 tabular-nums outline-none focus:border-clay"
        />
      </td>
    </tr>
  );
}

function clampMinutes(raw: string) {
  const parsed = Number.parseInt(raw, 10);
  if (Number.isNaN(parsed)) {
    return 0;
  }
  return Math.max(0, Math.min(40, parsed));
}
