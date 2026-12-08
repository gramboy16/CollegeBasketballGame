import { useQuery } from "@tanstack/react-query";
import { Link, useOutletContext, useParams } from "react-router-dom";
import { api } from "./api";
import { formatDay } from "./calendar";
import { PlayerLink } from "./PlayerCard";
import type { Office, ScoreLine, ScoreSide } from "./types";

export function Score() {
  const office = useOutletContext<Office>();
  const { gameId = "" } = useParams();
  const box = useQuery({
    queryKey: ["game", office.id, gameId],
    queryFn: () => api.game(office.id, gameId),
    enabled: gameId.length > 0,
  });

  if (box.isLoading) {
    return <p className="font-sans text-ink/70">Pulling the box…</p>;
  }
  if (box.isError || !box.data) {
    return (
      <div>
        <p className="font-sans">{box.error instanceof Error ? box.error.message : "The box did not load."}</p>
        <button className="btn mt-4" onClick={() => box.refetch()}>Try again</button>
      </div>
    );
  }

  const game = box.data;
  const note = !game.countsInStandings
    ? "Exhibition · stays off the record"
    : game.userCoached
      ? "You coached this one"
      : "The rest of the slate";

  return (
    <div>
      <Link to="/scores" className="font-sans text-sm text-ink/60 underline decoration-brass/50">
        Back to scores
      </Link>
      <div className="mt-4 flex items-end justify-between gap-4">
        <h2 className="font-display text-2xl italic">
          {game.home.teamName} {game.home.score}, {game.away.teamName} {game.away.score}
        </h2>
        <p className="font-sans text-sm text-brass">{note}</p>
      </div>
      <p className="mt-1 font-sans text-sm text-ink/60">{formatDay(office.opensOn, game.dayIndex)}</p>
      {game.highlights.length > 0 && (
        <ul className="mt-4 space-y-2 border-l-2 border-brass pl-4 font-display text-lg">
          {game.highlights.map((line) => (
            <li key={line}>{line}</li>
          ))}
        </ul>
      )}
      <div className="mt-6 space-y-6">
        <BoxLines side={game.home} />
        <BoxLines side={game.away} />
      </div>
    </div>
  );
}

function BoxLines({ side }: { side: ScoreSide }) {
  return (
    <div>
      <h3 className="font-sans text-sm font-semibold uppercase tracking-widest">
        {side.teamName} <span className="text-clay">{side.score}</span>
        {side.userTeam && <span className="ml-2 text-xs tracking-wide text-brass">Your team</span>}
      </h3>
      {side.players.length === 0 ? (
        <p className="mt-2 font-sans text-sm text-ink/70">No player lines were stored for this team.</p>
      ) : (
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
              {side.players.map((player) => (
                <Line key={player.id} player={player} />
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

function Line({ player }: { player: ScoreLine }) {
  return (
    <tr className="border-b border-paper-dark">
      <td className="py-1 pr-3">
        <PlayerLink id={player.id} className="font-medium underline decoration-brass/40">
          {player.name}
        </PlayerLink>
      </td>
      <td className="px-2 tabular-nums">{player.minutes}</td>
      <td className="px-2 tabular-nums">{player.points}</td>
      <td className="px-2 tabular-nums">{player.rebounds}</td>
      <td className="px-2 tabular-nums">{player.assists}</td>
      <td className="px-2 tabular-nums">{player.steals}</td>
      <td className="px-2 tabular-nums">{player.blocks}</td>
      <td className="px-2 tabular-nums">{player.turnovers}</td>
      <td className="px-2 tabular-nums">{player.fgm}-{player.fga}</td>
      <td className="px-2 tabular-nums">{player.tpm}-{player.tpa}</td>
      <td className="px-2 tabular-nums">{player.ftm}-{player.fta}</td>
    </tr>
  );
}
