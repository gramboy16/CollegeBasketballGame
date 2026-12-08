import { useEffect, useState, type ReactNode } from "react";
import { useQuery } from "@tanstack/react-query";
import { Link, useLocation, useNavigate, useParams, type Location } from "react-router-dom";
import { api } from "./api";
import type { PlayerCard as Card, PlayerRatings, PlayerSeason } from "./types";

export function PlayerLink({ id, className, children }: { id: string; className?: string; children: ReactNode }) {
  const location = useLocation();
  return (
    <Link to={`/players/${id}`} state={{ background: location }} className={className}>
      {children}
    </Link>
  );
}

const TABS = ["Bio", "Stats", "Ratings", "Tendencies", "Awards"] as const;
type Tab = (typeof TABS)[number];

const POSITIONS: Record<string, string> = {
  PG: "Point guard",
  SG: "Shooting guard",
  SF: "Small forward",
  PF: "Power forward",
  C: "Center",
};

const RATING_ROWS: { key: keyof PlayerRatings; label: string }[] = [
  { key: "finishing", label: "Finishing" },
  { key: "midrange", label: "Midrange" },
  { key: "three", label: "Three" },
  { key: "playmaking", label: "Playmaking" },
  { key: "handle", label: "Handle" },
  { key: "rebound", label: "Rebound" },
  { key: "perimeterDefense", label: "Perimeter defense" },
  { key: "interiorDefense", label: "Interior defense" },
  { key: "stamina", label: "Stamina" },
  { key: "iq", label: "IQ" },
  { key: "potential", label: "Potential" },
];

export function PlayerCard() {
  const navigate = useNavigate();
  const location = useLocation();
  const { playerId = "" } = useParams();
  const career = useQuery({ queryKey: ["current"], queryFn: api.current });
  const careerId = career.data?.career?.id ?? "";
  const [tab, setTab] = useState<Tab>("Bio");
  const player = useQuery({
    queryKey: ["player", careerId, playerId],
    queryFn: () => api.player(careerId, playerId),
    enabled: careerId.length > 0 && playerId.length > 0,
  });

  function close() {
    const background = (location.state as { background?: Location } | null)?.background;
    if (background) {
      navigate(background.pathname + background.search, { replace: true });
      return;
    }
    navigate("/roster");
  }

  const waiting = career.isLoading || player.isLoading;
  const failed = career.isError || player.isError || (career.data && !career.data.career) || (!waiting && !player.data);

  return (
    <CardDialog onClose={close}>
      {waiting && <p className="font-sans text-ink/70">Pulling the card…</p>}
      {failed && !waiting && (
        <div>
          <p className="font-sans">{player.error instanceof Error ? player.error.message : "The card did not load."}</p>
          <button className="btn mt-4" onClick={() => player.refetch()}>Try again</button>
        </div>
      )}
      {player.data && <CardBody card={player.data} tab={tab} onTab={setTab} />}
    </CardDialog>
  );
}

function CardDialog({ onClose, children }: { onClose: () => void; children: ReactNode }) {
  useEffect(() => {
    function onKey(event: KeyboardEvent) {
      if (event.key === "Escape") {
        onClose();
      }
    }
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);

  return (
    <div
      className="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto bg-field-deep/80 px-4 py-10"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) {
          onClose();
        }
      }}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby="player-card-title"
        className="relative w-full max-w-3xl rounded-md border border-brass/40 bg-paper px-6 py-6 shadow-lg"
      >
        <button
          type="button"
          onClick={onClose}
          className="absolute right-4 top-4 font-sans text-sm text-ink/60 underline decoration-brass/50"
        >
          Close
        </button>
        {children}
      </div>
    </div>
  );
}

function CardBody({ card, tab, onTab }: { card: Card; tab: Tab; onTab: (tab: Tab) => void }) {
  return (
    <div>
      <nav className="flex flex-wrap gap-x-6 gap-y-2 font-sans text-sm font-semibold">
        {TABS.map((name) => (
          <button
            key={name}
            type="button"
            onClick={() => onTab(name)}
            className={tab === name ? "text-clay underline decoration-2 underline-offset-8" : "text-ink/55"}
          >
            {name}
          </button>
        ))}
      </nav>
      <div className="mt-6">
        {tab === "Bio" && <Bio card={card} />}
        {tab === "Stats" && <Stats years={card.years} />}
        {tab === "Ratings" && <Ratings card={card} />}
        {tab === "Tendencies" && <Tendencies card={card} />}
        {tab === "Awards" && <Awards card={card} />}
      </div>
    </div>
  );
}

function Bio({ card }: { card: Card }) {
  return (
    <div>
      <div className="flex items-start gap-6">
        <div
          className="flex shrink-0 items-center justify-center border border-brass/40 bg-paper-dark font-display text-5xl italic text-brass"
          style={{ width: 160, height: 160 }}
        >
          {initials(card.name)}
        </div>
        <div className="min-w-0">
          <h2 id="player-card-title" className="pr-16 font-display text-4xl italic leading-tight text-ink">{card.name}</h2>
          <p className="mt-2 font-sans text-sm text-ink/80">
            {card.teamId ? (
              <Link to={`/teams/${card.teamId}`} className="font-semibold text-clay underline decoration-brass/50">
                {card.teamName}
              </Link>
            ) : (
              "No team"
            )}
            <span className="text-ink/40"> · </span>
            {yearLabel(card.classYear)}
            <span className="text-ink/40"> · </span>
            {POSITIONS[card.position] ?? card.position}
          </p>
          <dl className="mt-4 grid grid-cols-2 gap-4 font-sans text-sm">
            <Fact label="Height" value={heightLabel(card.height)} />
            <Fact label="Weight" value={`${card.weight} lb`} />
            <Fact label="Wingspan" value={heightLabel(card.wingspan)} />
            <Fact label="Hometown" value={`${card.hometown}, ${card.state}`} />
            <Fact label="Recruiting" value={card.recruitingRank == null ? "Unranked" : `No. ${card.recruitingRank}`} />
          </dl>
          <p className="mt-3 font-sans text-lg tracking-widest text-brass" aria-label={`${card.stars} of 5 stars`}>
            {"★".repeat(card.stars)}
            <span className="text-ink/25">{"★".repeat(5 - card.stars)}</span>
          </p>
        </div>
      </div>
      <p className="mt-6 border-t border-brass/30 pt-4 font-sans text-sm text-ink/80">
        <span className="font-display text-3xl text-clay">{card.overall}</span>
        <span className="ml-2 uppercase tracking-widest text-brass">Overall</span>
        <span className="mx-3 text-ink/30">·</span>
        {card.years.length === 0
          ? "No counting game yet."
          : `${card.years[0].year}: ${per(card.years[0].points, card.years[0].games)} PPG, ${per(card.years[0].rebounds, card.years[0].games)} RPG, ${per(card.years[0].assists, card.years[0].games)} APG`}
      </p>
    </div>
  );
}

function Stats({ years }: { years: PlayerSeason[] }) {
  if (years.length === 0) {
    return <p className="font-sans text-ink/70">No counting game has been played.</p>;
  }
  const rows = years.length > 1 ? [...years, career(years)] : years;
  return (
    <div>
      <p className="font-sans text-sm text-ink/70">Per game, counting games only. Exhibition stays off this card.</p>
      <div className="mt-4 overflow-x-auto">
        <table className="w-full border-collapse font-sans text-sm">
          <thead>
            <tr className="border-b border-ink/20 text-left text-xs uppercase tracking-wider text-ink/60">
              <th className="py-2 pr-3 font-medium">Year</th>
              <th className="px-2 font-medium">GP</th>
              <th className="px-2 font-medium">Min</th>
              <th className="px-2 font-medium">Pts</th>
              <th className="px-2 font-medium">Reb</th>
              <th className="px-2 font-medium">Ast</th>
              <th className="px-2 font-medium">Stl</th>
              <th className="px-2 font-medium">Blk</th>
              <th className="px-2 font-medium">TO</th>
              <th className="px-2 font-medium">FG</th>
              <th className="px-2 font-medium">3P</th>
              <th className="px-2 font-medium">FT</th>
            </tr>
          </thead>
          <tbody>
            {rows.map((season) => (
              <tr key={season.year} className="border-b border-paper-dark">
                <td className="py-2 pr-3 font-medium">{season.year === 0 ? "Career" : season.year}</td>
                <td className="px-2 tabular-nums">{season.games}</td>
                <td className="px-2 tabular-nums">{per(season.minutes, season.games)}</td>
                <td className="px-2 tabular-nums">{per(season.points, season.games)}</td>
                <td className="px-2 tabular-nums">{per(season.rebounds, season.games)}</td>
                <td className="px-2 tabular-nums">{per(season.assists, season.games)}</td>
                <td className="px-2 tabular-nums">{per(season.steals, season.games)}</td>
                <td className="px-2 tabular-nums">{per(season.blocks, season.games)}</td>
                <td className="px-2 tabular-nums">{per(season.turnovers, season.games)}</td>
                <td className="whitespace-nowrap px-2 tabular-nums">{shot(season.fieldGoalsMade, season.fieldGoalsAttempted)}</td>
                <td className="whitespace-nowrap px-2 tabular-nums">{shot(season.threesMade, season.threesAttempted)}</td>
                <td className="whitespace-nowrap px-2 tabular-nums">{shot(season.freeThrowsMade, season.freeThrowsAttempted)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

function career(years: PlayerSeason[]): PlayerSeason {
  return years.reduce(
    (sum, season) => ({
      year: 0,
      games: sum.games + season.games,
      minutes: sum.minutes + season.minutes,
      points: sum.points + season.points,
      rebounds: sum.rebounds + season.rebounds,
      assists: sum.assists + season.assists,
      steals: sum.steals + season.steals,
      blocks: sum.blocks + season.blocks,
      turnovers: sum.turnovers + season.turnovers,
      fieldGoalsMade: sum.fieldGoalsMade + season.fieldGoalsMade,
      fieldGoalsAttempted: sum.fieldGoalsAttempted + season.fieldGoalsAttempted,
      threesMade: sum.threesMade + season.threesMade,
      threesAttempted: sum.threesAttempted + season.threesAttempted,
      freeThrowsMade: sum.freeThrowsMade + season.freeThrowsMade,
      freeThrowsAttempted: sum.freeThrowsAttempted + season.freeThrowsAttempted,
    }),
    {
      year: 0,
      games: 0,
      minutes: 0,
      points: 0,
      rebounds: 0,
      assists: 0,
      steals: 0,
      blocks: 0,
      turnovers: 0,
      fieldGoalsMade: 0,
      fieldGoalsAttempted: 0,
      threesMade: 0,
      threesAttempted: 0,
      freeThrowsMade: 0,
      freeThrowsAttempted: 0,
    },
  );
}

function Ratings({ card }: { card: Card }) {
  return (
    <div>
      <p className="font-sans text-sm text-ink/70">
        Overall <span className="font-display text-2xl text-clay">{card.overall}</span>
      </p>
      <ul className="mt-4 max-w-md space-y-2 font-sans text-sm">
        {RATING_ROWS.map((row) => (
          <li key={row.key} className="grid grid-cols-[9rem_1fr_2rem] items-center gap-3">
            <span className="text-ink/70">{row.label}</span>
            <span className="h-1.5 bg-paper-dark">
              <span className="block h-1.5 bg-brass" style={{ width: `${card.ratings[row.key]}%` }} />
            </span>
            <span className="tabular-nums text-right">{card.ratings[row.key]}</span>
          </li>
        ))}
      </ul>
    </div>
  );
}

function Tendencies({ card }: { card: Card }) {
  return (
    <div>
      <p className="font-sans text-sm text-ink/70">Read from the ratings. The shot line is the same mix the possession engine starts from.</p>
      <dl className="mt-4 max-w-lg space-y-4 font-sans text-sm">
        {card.tendencies.map((item) => (
          <div key={item.label}>
            <dt className="text-xs font-semibold uppercase tracking-widest text-brass">{item.label}</dt>
            <dd className="mt-1">{item.detail}</dd>
          </div>
        ))}
      </dl>
    </div>
  );
}

function Awards({ card }: { card: Card }) {
  if (card.awards.length === 0) {
    return <p className="font-sans text-ink/70">No awards yet.</p>;
  }
  return (
    <ul className="space-y-2 font-sans text-sm">
      {card.awards.map((award) => (
        <li key={award}>{award}</li>
      ))}
    </ul>
  );
}

function Fact({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <dt className="text-xs uppercase tracking-widest text-brass">{label}</dt>
      <dd>{value}</dd>
    </div>
  );
}

function initials(name: string) {
  const parts = name.split(/\s+/).filter(Boolean);
  if (parts.length === 0) {
    return "";
  }
  if (parts.length === 1) {
    return parts[0].slice(0, 2).toUpperCase();
  }
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

function yearLabel(classYear: string) {
  return classYear.charAt(0) + classYear.slice(1).toLowerCase();
}

function heightLabel(inches: number) {
  return `${Math.floor(inches / 12)}-${inches % 12}`;
}

function per(total: number, games: number) {
  return (total / games).toFixed(1);
}

function shot(made: number, attempted: number) {
  if (attempted === 0) {
    return "—";
  }
  return `${Math.round((100 * made) / attempted)}% (${made}-${attempted})`;
}
