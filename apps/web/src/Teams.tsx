import { useQuery } from "@tanstack/react-query";
import { Link, useOutletContext } from "react-router-dom";
import { api } from "./api";
import type { CareerTeam, Office } from "./types";

export function Teams() {
  const office = useOutletContext<Office>();
  const teams = useQuery({
    queryKey: ["teams", office.id],
    queryFn: () => api.teams(office.id),
  });

  if (teams.isLoading) {
    return <p className="font-sans text-ink/70">Pulling the teams…</p>;
  }
  if (teams.isError || !teams.data) {
    return (
      <div>
        <p className="font-sans">{teams.error instanceof Error ? teams.error.message : "The teams did not load."}</p>
        <button className="btn mt-4" onClick={() => teams.refetch()}>Try again</button>
      </div>
    );
  }

  const groups = grouped(teams.data);

  return (
    <div>
      <h2 className="font-display text-2xl italic">Teams</h2>
      <p className="mt-1 font-sans text-sm text-ink/70">Every program in the career. Open one to read the roster.</p>
      {groups.length === 0 ? (
        <p className="mt-4 font-sans text-ink/70">No teams are in this career.</p>
      ) : (
        <div className="mt-6 space-y-6">
          {groups.map((group) => (
            <section key={group.conference}>
              <h3 className="font-sans text-xs font-semibold uppercase tracking-widest text-brass">{group.conference}</h3>
              <ul className="mt-2">
                {group.teams.map((team) => (
                  <li key={team.id}>
                    <Link
                      to={`/teams/${team.id}`}
                      className="flex items-baseline justify-between gap-4 border-b border-paper-dark py-2 font-sans hover:text-clay"
                    >
                      <span>
                        {team.name}
                        {team.userControlled && (
                          <span className="ml-2 text-xs uppercase tracking-wide text-brass">Your program</span>
                        )}
                      </span>
                      <span className="text-sm text-ink/60">Prestige {team.prestige}</span>
                    </Link>
                  </li>
                ))}
              </ul>
            </section>
          ))}
        </div>
      )}
    </div>
  );
}

function grouped(teams: CareerTeam[]) {
  const groups: { conference: string; teams: CareerTeam[] }[] = [];
  for (const team of teams) {
    const last = groups[groups.length - 1];
    if (!last || last.conference !== team.conferenceName) {
      groups.push({ conference: team.conferenceName, teams: [team] });
    } else {
      last.teams.push(team);
    }
  }
  return groups;
}
