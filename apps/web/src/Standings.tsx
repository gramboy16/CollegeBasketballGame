import { useQuery } from "@tanstack/react-query";
import { useOutletContext } from "react-router-dom";
import { api } from "./api";
import type { Office, Standing } from "./types";

export function Standings() {
  const office = useOutletContext<Office>();
  const standings = useQuery({
    queryKey: ["standings", office.id],
    queryFn: () => api.standings(office.id),
  });

  if (standings.isLoading) {
    return <p className="font-sans text-ink/70">Pulling the standings…</p>;
  }
  if (standings.isError || !standings.data) {
    return (
      <div>
        <p className="font-sans">
          {standings.error instanceof Error ? standings.error.message : "The standings did not load."}
        </p>
        <button className="btn mt-4" onClick={() => standings.refetch()}>Try again</button>
      </div>
    );
  }

  const rows = standings.data;
  const unplayed = rows.every((row) => row.overallWins === 0 && row.overallLosses === 0);

  return (
    <div>
      <h2 className="font-display text-2xl italic">Standings</h2>
      <p className="mt-1 font-sans text-sm text-ink/70">
        Conference wins are games between two teams in your conference. Overall counts every final that belongs on the record. Exhibition stays off both.
      </p>
      {rows.length === 0 ? (
        <p className="mt-4 font-sans text-ink/70">No conference teams are on the board.</p>
      ) : (
        <>
          {unplayed && (
            <p className="mt-4 font-sans text-ink/70">No game has counted yet. These records are still even.</p>
          )}
          <div className="mt-4 overflow-x-auto">
            <table className="w-full border-collapse font-sans text-sm">
              <thead>
                <tr className="border-b border-ink/20 text-left text-xs uppercase tracking-wider text-ink/60">
                  <th className="py-2 pr-3 font-medium">Team</th>
                  <th className="px-2 font-medium">Conference</th>
                  <th className="px-2 font-medium">Overall</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((row) => (
                  <StandingRow key={row.id} row={row} />
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}
    </div>
  );
}

function StandingRow({ row }: { row: Standing }) {
  return (
    <tr className="border-b border-paper-dark">
      <td className="py-2 pr-3 font-medium">{row.name}</td>
      <td className="px-2 tabular-nums">{row.conferenceWins}–{row.conferenceLosses}</td>
      <td className="px-2 tabular-nums">{row.overallWins}–{row.overallLosses}</td>
    </tr>
  );
}
