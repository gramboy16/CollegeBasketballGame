import { useQuery } from "@tanstack/react-query";
import { Link, useOutletContext, useParams } from "react-router-dom";
import { api } from "./api";
import { PlayerLink } from "./PlayerCard";
import type { Office } from "./types";

export function TeamPage() {
  const office = useOutletContext<Office>();
  const { teamId = "" } = useParams();
  const team = useQuery({
    queryKey: ["team", office.id, teamId],
    queryFn: () => api.team(office.id, teamId),
    enabled: teamId.length > 0,
  });

  if (team.isLoading) {
    return <p className="font-sans text-ink/70">Pulling the roster…</p>;
  }
  if (team.isError || !team.data) {
    return (
      <div>
        <p className="font-sans">{team.error instanceof Error ? team.error.message : "The roster did not load."}</p>
        <button className="btn mt-4" onClick={() => team.refetch()}>Try again</button>
      </div>
    );
  }

  const roster = team.data;

  return (
    <div>
      <div className="flex items-end justify-between gap-4">
        <div>
          <h2 className="font-display text-2xl italic">{roster.name}</h2>
          {roster.userControlled ? (
            <p className="mt-1 font-sans text-sm text-ink/70">
              These minutes are the ones saved on your roster.{" "}
              <Link to="/roster" className="font-semibold text-clay underline decoration-brass/50">
                Set minutes on the roster.
              </Link>
            </p>
          ) : (
            <p className="mt-1 font-sans text-sm text-ink/70">Read only. Minutes change on your roster.</p>
          )}
        </div>
      </div>
      {roster.players.length === 0 ? (
        <p className="mt-4 font-sans text-ink/70">This team has no players yet.</p>
      ) : (
        <div className="mt-4 overflow-x-auto">
          <table className="w-full border-collapse font-sans text-sm">
            <thead>
              <tr className="border-b border-ink/20 text-left text-xs uppercase tracking-wider text-ink/60">
                <th className="py-2 pr-3 font-medium">Player</th>
                <th className="px-2 font-medium">Pos</th>
                <th className="px-2 font-medium">Year</th>
                <th className="px-2 font-medium">Ovr</th>
                <th className="px-2 font-medium">Hometown</th>
                <th className="px-2 font-medium">Min</th>
              </tr>
            </thead>
            <tbody>
              {roster.players.map((player) => (
                <tr key={player.id} className="border-b border-paper-dark">
                  <td className="py-2 pr-3 font-medium">
                    <PlayerLink id={player.id} className="underline decoration-brass/40">
                      {player.name}
                    </PlayerLink>
                  </td>
                  <td className="px-2">{player.position}</td>
                  <td className="px-2 capitalize">{player.classYear.toLowerCase()}</td>
                  <td className="px-2 tabular-nums">{player.overall}</td>
                  <td className="px-2">{player.hometown}</td>
                  <td className="px-2 tabular-nums">{player.minutes}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
