import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { useOutletContext } from "react-router-dom";
import { api } from "./api";
import { PlayerLink } from "./PlayerCard";
import type { Leader, LeaderStat, Office } from "./types";

const STATS: { id: LeaderStat; label: string }[] = [
  { id: "pts", label: "Points" },
  { id: "reb", label: "Rebounds" },
  { id: "ast", label: "Assists" },
  { id: "stl", label: "Steals" },
  { id: "blk", label: "Blocks" },
  { id: "tpm", label: "Threes" },
];

const COLUMNS: { id: LeaderStat | "games" | "minutes" | "turnovers" | "fg" | "fg3" | "ft"; label: string; cell: (leader: Leader) => string }[] = [
  { id: "games", label: "GP", cell: (leader) => String(leader.games) },
  { id: "minutes", label: "MPG", cell: (leader) => leader.minutesPerGame.toFixed(1) },
  { id: "pts", label: "PPG", cell: (leader) => leader.pointsPerGame.toFixed(1) },
  { id: "reb", label: "RPG", cell: (leader) => leader.reboundsPerGame.toFixed(1) },
  { id: "ast", label: "APG", cell: (leader) => leader.assistsPerGame.toFixed(1) },
  { id: "stl", label: "SPG", cell: (leader) => leader.stealsPerGame.toFixed(1) },
  { id: "blk", label: "BPG", cell: (leader) => leader.blocksPerGame.toFixed(1) },
  { id: "turnovers", label: "TO", cell: (leader) => leader.turnoversPerGame.toFixed(1) },
  { id: "tpm", label: "3PG", cell: (leader) => leader.threesPerGame.toFixed(1) },
  { id: "fg", label: "FG%", cell: (leader) => percent(leader.fieldGoalsMade, leader.fieldGoalsAttempted) },
  { id: "fg3", label: "3P%", cell: (leader) => percent(leader.threesMade, leader.threesAttempted) },
  { id: "ft", label: "FT%", cell: (leader) => percent(leader.freeThrowsMade, leader.freeThrowsAttempted) },
];

export function Leaders() {
  const office = useOutletContext<Office>();
  const [stat, setStat] = useState<LeaderStat>("pts");
  const leaders = useQuery({
    queryKey: ["leaders", office.id, stat],
    queryFn: () => api.leaders(office.id, stat),
  });

  return (
    <div>
      <h2 className="font-display text-2xl italic">Leaders</h2>
      <p className="mt-1 font-sans text-sm text-ink/70">
        Ranked by the selected stat. Every column is per game, from games a player actually played. Exhibition is left off.
      </p>
      <div className="mt-4 flex flex-wrap gap-2" role="radiogroup" aria-label="Stat">
        {STATS.map((option) => (
          <label
            key={option.id}
            className={`cursor-pointer border px-3 py-1 font-sans text-sm ${stat === option.id ? "border-clay bg-white text-clay" : "border-paper-dark"}`}
          >
            <input
              className="sr-only"
              type="radio"
              name="leader-stat"
              checked={stat === option.id}
              onChange={() => setStat(option.id)}
            />
            {option.label}
          </label>
        ))}
      </div>
      {leaders.isLoading ? (
        <p className="mt-4 font-sans text-ink/70">Pulling the leaders…</p>
      ) : leaders.isError || !leaders.data ? (
        <div className="mt-4">
          <p className="font-sans">
            {leaders.error instanceof Error ? leaders.error.message : "The leaders did not load."}
          </p>
          <button className="btn mt-4" onClick={() => leaders.refetch()}>Try again</button>
        </div>
      ) : leaders.data.length === 0 ? (
        <p className="mt-4 font-sans text-ink/70">No counting game has been played, so the leaderboard is empty.</p>
      ) : (
        <div className="mt-4 overflow-x-auto">
          <table className="w-full border-collapse font-sans text-sm">
            <thead>
              <tr className="border-b border-ink/20 text-left text-xs uppercase tracking-wider text-ink/60">
                <th className="py-2 pr-3 font-medium">Player</th>
                <th className="px-2 font-medium">Team</th>
                {COLUMNS.map((column) => (
                  <th key={column.id} className={`px-2 font-medium ${column.id === stat ? "text-clay" : ""}`}>
                    {column.label}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {leaders.data.map((leader, index) => (
                <tr key={leader.id} className="border-b border-paper-dark">
                  <td className="py-2 pr-3 whitespace-nowrap">
                    <span className="mr-2 tabular-nums text-ink/45">{index + 1}</span>
                    <PlayerLink id={leader.id} className="font-medium underline decoration-brass/40">
                      {leader.name}
                    </PlayerLink>
                  </td>
                  <td className="px-2 whitespace-nowrap">{leader.teamName}</td>
                  {COLUMNS.map((column) => (
                    <td key={column.id} className={`px-2 tabular-nums ${column.id === stat ? "text-clay" : ""}`}>
                      {column.cell(leader)}
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

function percent(made: number, attempted: number) {
  if (attempted === 0) {
    return "—";
  }
  return ((made / attempted) * 100).toFixed(1);
}
