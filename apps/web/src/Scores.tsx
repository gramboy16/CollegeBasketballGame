import { useQuery } from "@tanstack/react-query";
import { Link, useOutletContext } from "react-router-dom";
import { api } from "./api";
import { formatDay } from "./calendar";
import type { FinalGame, Office } from "./types";

export function Scores() {
  const office = useOutletContext<Office>();
  const games = useQuery({
    queryKey: ["games", office.id],
    queryFn: () => api.games(office.id),
  });

  if (games.isLoading) {
    return <p className="font-sans text-ink/70">Pulling the scores…</p>;
  }
  if (games.isError || !games.data) {
    return (
      <div>
        <p className="font-sans">{games.error instanceof Error ? games.error.message : "The scores did not load."}</p>
        <button className="btn mt-4" onClick={() => games.refetch()}>Try again</button>
      </div>
    );
  }

  const days = byDay(games.data);

  return (
    <div>
      <h2 className="font-display text-2xl italic">Scores</h2>
      <p className="mt-1 font-sans text-sm text-ink/70">Finals only, in the order they were played.</p>
      {days.length === 0 ? (
        <p className="mt-4 font-sans text-ink/70">No final score is posted yet.</p>
      ) : (
        <div className="mt-6 space-y-6">
          {days.map((day) => (
            <section key={day.dayIndex}>
              <h3 className="font-sans text-xs font-semibold uppercase tracking-widest text-brass">
                {formatDay(office.opensOn, day.dayIndex)}
              </h3>
              <ul className="mt-2">
                {day.games.map((game) => (
                  <li key={game.id}>
                    <Link
                      to={`/scores/${game.id}`}
                      className="flex flex-wrap items-baseline justify-between gap-2 border-b border-paper-dark py-2 font-sans hover:text-clay"
                    >
                      <span>
                        {game.homeName} {game.homeScore}, {game.awayName} {game.awayScore}
                      </span>
                      {note(game) && (
                        <span className="text-xs uppercase tracking-wide text-brass">{note(game)}</span>
                      )}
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

function byDay(games: FinalGame[]) {
  const days: { dayIndex: number; games: FinalGame[] }[] = [];
  for (const game of games) {
    const last = days[days.length - 1];
    if (!last || last.dayIndex !== game.dayIndex) {
      days.push({ dayIndex: game.dayIndex, games: [game] });
    } else {
      last.games.push(game);
    }
  }
  return days;
}

function note(game: FinalGame) {
  const parts: string[] = [];
  if (game.userCoached) {
    parts.push("You coached");
  }
  if (!game.countsInStandings) {
    parts.push("Exhibition");
  }
  return parts.join(" · ");
}
