import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { useOutletContext } from "react-router-dom";
import { api } from "./api";
import type { LeaderStat, Office } from "./types";

const STATS: { id: LeaderStat; label: string }[] = [
  { id: "pts", label: "Points" },
  { id: "reb", label: "Rebounds" },
  { id: "ast", label: "Assists" },
];

export function Leaders() {
  const office = useOutletContext<Office>();
  const [stat, setStat] = useState<LeaderStat>("pts");
  const leaders = useQuery({
    queryKey: ["leaders", office.id, stat],
    queryFn: () => api.leaders(office.id, stat),
  });
  const column = STATS.find((option) => option.id === stat)?.label ?? "Total";

  return (
    <div>
      <h2 className="font-display text-2xl italic">Leaders</h2>
      <p className="mt-1 font-sans text-sm text-ink/70">
        Totals add up from games that count. Exhibition is left off.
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
                <th className="px-2 font-medium">{column}</th>
              </tr>
            </thead>
            <tbody>
              {leaders.data.map((leader, index) => (
                <tr key={leader.id} className="border-b border-paper-dark">
                  <td className="py-2 pr-3">
                    <span className="mr-2 tabular-nums text-ink/45">{index + 1}</span>
                    <span className="font-medium">{leader.name}</span>
                  </td>
                  <td className="px-2">{leader.teamName}</td>
                  <td className="px-2 tabular-nums">{leader.total}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
