import { useState, type ReactNode } from "react";
import { useQuery } from "@tanstack/react-query";
import { useOutletContext } from "react-router-dom";
import { api } from "./api";
import { PlayerLink } from "./PlayerCard";
import type { Office, RosterPlayer } from "./types";

const VIEWS = ["Bio", "Ratings", "Stats"] as const;
type View = (typeof VIEWS)[number];
type Direction = "asc" | "desc";
type Sort = { key: string; direction: Direction };

type Column = {
  key: string;
  label: string;
  initial: Direction;
  value: (player: RosterPlayer) => string | number | null;
  cell: (player: RosterPlayer) => ReactNode;
};

const YEARS: Record<string, number> = { FRESHMAN: 1, SOPHOMORE: 2, JUNIOR: 3, SENIOR: 4 };
const POSITIONS: Record<string, number> = { PG: 1, SG: 2, SF: 3, PF: 4, C: 5 };

export function Roster() {
  const office = useOutletContext<Office>();
  const roster = useQuery({
    queryKey: ["roster", office.id],
    queryFn: () => api.roster(office.id),
  });
  const [view, setView] = useState<View>("Bio");
  const [sort, setSort] = useState<Sort | null>(null);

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

  const columns = columnsFor(view);
  const players = sorted(roster.data.players, columns, sort);

  function chooseView(next: View) {
    setView(next);
    setSort(null);
  }

  function chooseSort(column: Column) {
    setSort((current) => {
      if (current?.key === column.key) {
        return { key: column.key, direction: current.direction === "asc" ? "desc" : "asc" };
      }
      return { key: column.key, direction: column.initial };
    });
  }

  return (
    <div>
      <h2 className="font-display text-2xl italic">{roster.data.teamName}</h2>
      <div className="mt-4 flex flex-wrap gap-2" role="radiogroup" aria-label="Roster view">
        {VIEWS.map((option) => (
          <label
            key={option}
            className={`cursor-pointer border px-3 py-1 font-sans text-sm ${view === option ? "border-clay bg-white text-clay" : "border-paper-dark"}`}
          >
            <input
              className="sr-only"
              type="radio"
              name="roster-view"
              checked={view === option}
              onChange={() => chooseView(option)}
            />
            {option}
          </label>
        ))}
      </div>
      <div className="mt-4 overflow-x-auto">
        <table className="w-full border-collapse font-sans text-sm">
          <thead>
            <tr className="border-b border-ink/20 text-left text-xs uppercase tracking-wider text-ink/60">
              {columns.map((column) => (
                <th key={column.key} className="px-2 py-2 font-medium first:pl-0 first:pr-3" aria-sort={ariaSort(sort, column.key)}>
                  <button
                    type="button"
                    onClick={() => chooseSort(column)}
                    className="inline-flex items-center gap-1 uppercase tracking-wider hover:text-clay"
                  >
                    {column.label}
                    {sort?.key === column.key && <span aria-hidden="true">{sort.direction === "asc" ? "↑" : "↓"}</span>}
                  </button>
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {players.map((player) => (
              <tr key={player.id} className="border-b border-paper-dark">
                {columns.map((column) => (
                  <td key={column.key} className="px-2 py-2 first:pl-0 first:pr-3">
                    {column.cell(player)}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

function columnsFor(view: View): Column[] {
  const name: Column = {
    key: "name",
    label: "Player",
    initial: "asc",
    value: (player) => player.name,
    cell: (player) => (
      <>
        <PlayerLink id={player.id} className="font-medium underline decoration-brass/40">
          {player.name}
        </PlayerLink>
        <span className="ml-2 text-xs uppercase tracking-wide text-ink/45">{player.origin.toLowerCase()}</span>
      </>
    ),
  };
  const minutes: Column = {
    key: "minutes",
    label: "Min",
    initial: "desc",
    value: (player) => player.minutes,
    cell: (player) => <span className="tabular-nums">{player.minutes}</span>,
  };
  if (view === "Bio") {
    return [
      name,
      text("position", "Pos", (player) => player.position, (player) => POSITIONS[player.position] ?? null),
      text("classYear", "Year", (player) => player.classYear.toLowerCase(), (player) => YEARS[player.classYear] ?? null, "capitalize"),
      number("height", "Height", (player) => player.height, (player) => feet(player.height)),
      number("weight", "Weight", (player) => player.weight),
      number("wingspan", "Wingspan", (player) => player.wingspan, (player) => feet(player.wingspan)),
      text("hometown", "Hometown", (player) => `${player.hometown}, ${player.state}`),
      {
        key: "rank",
        label: "Rank",
        initial: "asc",
        value: (player) => player.recruitingRank,
        cell: (player) => <span className="tabular-nums">{player.recruitingRank == null ? "Unranked" : player.recruitingRank}</span>,
      },
      number("overall", "Ovr", (player) => player.overall),
      minutes,
    ];
  }
  if (view === "Ratings") {
    return [
      name,
      number("finishing", "Finishing", (player) => player.finishing),
      number("midrange", "Midrange", (player) => player.midrange),
      number("three", "Three", (player) => player.three),
      number("playmaking", "Playmaking", (player) => player.playmaking),
      number("handle", "Handle", (player) => player.handle),
      number("rebound", "Rebound", (player) => player.rebound),
      number("perimeterDefense", "Perim D", (player) => player.perimeterDefense),
      number("interiorDefense", "Interior D", (player) => player.interiorDefense),
      number("stamina", "Stamina", (player) => player.stamina),
      number("iq", "IQ", (player) => player.iq),
      number("potential", "Potential", (player) => player.potential),
      number("overall", "Ovr", (player) => player.overall),
      minutes,
    ];
  }
  return [
    name,
    number("games", "GP", (player) => player.season.games),
    rate("points", "PPG", (player) => player.season.points, (player) => player.season.games),
    rate("rebounds", "RPG", (player) => player.season.rebounds, (player) => player.season.games),
    rate("assists", "APG", (player) => player.season.assists, (player) => player.season.games),
    rate("steals", "SPG", (player) => player.season.steals, (player) => player.season.games),
    rate("blocks", "BPG", (player) => player.season.blocks, (player) => player.season.games),
    minutes,
  ];
}

function text(
  key: string,
  label: string,
  display: (player: RosterPlayer) => string,
  sortValue: (player: RosterPlayer) => string | number | null = display,
  extraClass = "",
): Column {
  return {
    key,
    label,
    initial: "asc",
    value: sortValue,
    cell: (player) => <span className={extraClass}>{display(player)}</span>,
  };
}

function number(
  key: string,
  label: string,
  value: (player: RosterPlayer) => number,
  display: (player: RosterPlayer) => string = (player) => String(value(player)),
): Column {
  return {
    key,
    label,
    initial: "desc",
    value,
    cell: (player) => <span className="tabular-nums">{display(player)}</span>,
  };
}

function rate(key: string, label: string, total: (player: RosterPlayer) => number, games: (player: RosterPlayer) => number): Column {
  return {
    key,
    label,
    initial: "desc",
    value: (player) => (games(player) === 0 ? null : total(player) / games(player)),
    cell: (player) => <span className="tabular-nums">{perGame(total(player), games(player))}</span>,
  };
}

function sorted(players: RosterPlayer[], columns: Column[], sort: Sort | null) {
  if (!sort) {
    return players;
  }
  const column = columns.find((candidate) => candidate.key === sort.key);
  if (!column) {
    return players;
  }
  return players
    .map((player, index) => ({ player, index }))
    .sort((left, right) => {
      const compared = compare(column.value(left.player), column.value(right.player), sort.direction);
      return compared === 0 ? left.index - right.index : compared;
    })
    .map((entry) => entry.player);
}

function compare(left: string | number | null, right: string | number | null, direction: Direction) {
  if (left == null || right == null) {
    if (left == null && right == null) {
      return 0;
    }
    return left == null ? 1 : -1;
  }
  const base = typeof left === "number" && typeof right === "number"
    ? left - right
    : String(left).localeCompare(String(right), undefined, { sensitivity: "base" });
  return direction === "asc" ? base : -base;
}

function ariaSort(sort: Sort | null, key: string): "ascending" | "descending" | "none" {
  if (sort?.key !== key) {
    return "none";
  }
  return sort.direction === "asc" ? "ascending" : "descending";
}

function feet(inches: number) {
  return `${Math.floor(inches / 12)}-${inches % 12}`;
}

function perGame(total: number, games: number) {
  if (games === 0) {
    return "—";
  }
  return (total / games).toFixed(1);
}
