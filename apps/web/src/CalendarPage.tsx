import { useMemo, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Link, useOutletContext } from "react-router-dom";
import { ApiError, api } from "./api";
import { formatDay, MONTHS, monthCells, monthOf, shiftMonth } from "./calendar";
import type { Office, ScheduleGame, SimSpan } from "./types";

const WEEKDAYS = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];

const SPANS: { span: SimSpan; label: string }[] = [
  { span: "DAY", label: "Sim day" },
  { span: "WEEK", label: "Sim week" },
  { span: "MONTH", label: "Sim month" },
  { span: "YEAR", label: "Sim year" },
  { span: "NEXT_GAME", label: "Next game" },
];

export function CalendarPage() {
  const office = useOutletContext<Office>();
  const queryClient = useQueryClient();
  const schedule = useQuery({
    queryKey: ["schedule", office.id],
    queryFn: () => api.schedule(office.id),
  });
  const [cursor, setCursor] = useState(monthOf(office.opensOn, office.currentDay));
  const [selected, setSelected] = useState(office.currentDay);
  const [rankedOnly, setRankedOnly] = useState(false);
  const [conference, setConference] = useState("all");
  const sim = useMutation({
    mutationFn: (span: SimSpan) => api.sim(office.id, office.version, span),
    onSuccess: (next) => {
      queryClient.setQueryData(["current"], { career: next });
      queryClient.invalidateQueries({ queryKey: ["standings", next.id] });
      queryClient.invalidateQueries({ queryKey: ["leaders", next.id] });
      queryClient.invalidateQueries({ queryKey: ["games", next.id] });
      queryClient.invalidateQueries({ queryKey: ["roster", next.id] });
      queryClient.invalidateQueries({ queryKey: ["player", next.id] });
      queryClient.invalidateQueries({ queryKey: ["schedule", next.id] });
      const month = monthOf(next.opensOn, next.currentDay);
      if (month) {
        setCursor(month);
      }
      setSelected(next.currentDay);
    },
  });

  const games = schedule.data ?? [];
  const conferences = useMemo(() => {
    const names = new Set<string>();
    for (const game of games) {
      names.add(game.homeConference);
      names.add(game.awayConference);
    }
    return [...names].sort((left, right) => left.localeCompare(right));
  }, [games]);
  const view = cursor ?? monthOf(office.opensOn, office.currentDay);
  const cells = view ? monthCells(office.opensOn, view.year, view.month, office.currentDay) : [];
  const mine = games.filter((game) => game.userCoached);
  const mineInMonth = view ? mine.filter((game) => inMonth(office.opensOn, game.dayIndex, view.year, view.month)) : [];
  const onDay = games.filter((game) => game.dayIndex === selected);
  const slate = onDay.filter((game) => matches(game, rankedOnly, conference));

  return (
    <div>
      <h2 className="font-display text-2xl italic">Calendar</h2>
      <p className="mt-1 font-sans text-sm text-ink/70">
        Your games sit on the month. Open a day for the rest of the slate. A ranked game has a team in the top ten by record.
      </p>
      <section className="mt-4">
        {office.nextEvent?.continueBlocked && office.nextEvent.blockReason && (
          <p className="mb-3 font-sans text-sm text-clay">{office.nextEvent.blockReason}</p>
        )}
        <div className="flex flex-wrap gap-2">
          {SPANS.map((action) => (
            <button
              key={action.span}
              className="btn"
              disabled={sim.isPending}
              onClick={() => sim.mutate(action.span)}
            >
              {sim.isPending && sim.variables === action.span ? "Working…" : action.label}
            </button>
          ))}
        </div>
        {sim.isError && (
          <p className="mt-3 font-sans text-sm text-clay">
            {sim.error instanceof ApiError ? sim.error.message : "That did not go through."}
          </p>
        )}
      </section>

      {schedule.isLoading && <p className="mt-6 font-sans text-ink/70">Pulling the calendar…</p>}
      {schedule.isError && (
        <div className="mt-6">
          <p className="font-sans">{schedule.error instanceof Error ? schedule.error.message : "The calendar did not load."}</p>
          <button className="btn mt-4" onClick={() => schedule.refetch()}>Try again</button>
        </div>
      )}
      {schedule.data && view && (
        <>
          <div className="mt-6 flex items-center justify-between gap-3">
            <button className="font-sans text-sm text-ink/70 underline" onClick={() => setCursor(shiftMonth(view.year, view.month, -1))}>
              Previous
            </button>
            <h3 className="font-display text-2xl text-ink">{MONTHS[view.month]} {view.year}</h3>
            <button className="font-sans text-sm text-ink/70 underline" onClick={() => setCursor(shiftMonth(view.year, view.month, 1))}>
              Next
            </button>
          </div>
          {mineInMonth.length === 0 && (
            <p className="mt-3 font-sans text-sm text-ink/60">No game for you this month.</p>
          )}
          <div className="mt-4 grid grid-cols-7 gap-2">
            {WEEKDAYS.map((day) => (
              <p key={day} className="font-sans text-xs font-semibold uppercase tracking-widest text-brass">{day}</p>
            ))}
            {cells.map((cell, index) => (
              cell ? (
                <button
                  key={cell.dayIndex}
                  type="button"
                  aria-pressed={selected === cell.dayIndex}
                  onClick={() => setSelected(cell.dayIndex)}
                  className={cellClass(cell.today, selected === cell.dayIndex)}
                >
                  <span className="font-sans text-xs text-ink/60">{cell.dayOfMonth}</span>
                  <ul className="mt-1 space-y-1">
                    {mine.filter((game) => game.dayIndex === cell.dayIndex).map((game) => (
                      <li key={game.id} className="font-sans text-xs font-semibold text-ink">
                        {label(game)}
                      </li>
                    ))}
                  </ul>
                </button>
              ) : (
                <div key={`blank-${index}`} className="min-h-16" />
              )
            ))}
          </div>

          <section className="mt-8">
            <h3 className="font-display text-2xl text-ink">{formatDay(office.opensOn, selected, true)}</h3>
            <div className="mt-4 flex flex-wrap items-center gap-3 font-sans text-sm">
              <label className="flex items-center gap-2">
                <span className="text-ink/60">Games</span>
                <select
                  className="border border-brass/40 bg-paper px-2 py-1"
                  value={rankedOnly ? "ranked" : "all"}
                  onChange={(event) => setRankedOnly(event.target.value === "ranked")}
                >
                  <option value="all">All games</option>
                  <option value="ranked">Ranked</option>
                </select>
              </label>
              <label className="flex items-center gap-2">
                <span className="text-ink/60">Conference</span>
                <select
                  className="border border-brass/40 bg-paper px-2 py-1"
                  value={conference}
                  onChange={(event) => setConference(event.target.value)}
                >
                  <option value="all">All conferences</option>
                  {conferences.map((name) => (
                    <option key={name} value={name}>{name}</option>
                  ))}
                </select>
              </label>
            </div>
            {onDay.length === 0 && (
              <p className="mt-4 font-sans text-sm text-ink/60">No games this day.</p>
            )}
            {onDay.length > 0 && slate.length === 0 && (
              <p className="mt-4 font-sans text-sm text-ink/60">No games this day match.</p>
            )}
            {slate.length > 0 && (
              <ul className="mt-4 space-y-2">
                {slate.map((game) => (
                  <li key={game.id} className={game.userCoached ? "font-sans text-sm font-semibold text-ink" : "font-sans text-sm text-ink/80"}>
                    <GameLine game={game} />
                  </li>
                ))}
              </ul>
            )}
          </section>
        </>
      )}
    </div>
  );
}

function cellClass(today: boolean, open: boolean) {
  const base = "min-h-16 w-full cursor-pointer bg-transparent p-1 text-left";
  if (today && open) {
    return `${base} border-2 border-clay bg-paper-dark`;
  }
  if (today) {
    return `${base} border border-clay bg-paper-dark`;
  }
  if (open) {
    return `${base} border-2 border-ink bg-paper-dark`;
  }
  return `${base} border border-brass/30`;
}

function GameLine({ game }: { game: ScheduleGame }) {
  const text = label(game);
  const played = game.homeScore !== null && game.awayScore !== null;
  if (!played) {
    return <span>{text}</span>;
  }
  return (
    <Link to={`/season/scores/${game.id}`} className="underline decoration-brass/40 hover:text-clay">
      {text}
    </Link>
  );
}

function label(game: ScheduleGame) {
  const text = `${side(game.awayName, game.awayRank)} at ${side(game.homeName, game.homeRank)}`;
  const played = game.homeScore !== null && game.awayScore !== null;
  return played ? `${text} ${game.awayScore}–${game.homeScore}` : text;
}

function side(name: string, rank: number | null) {
  return rank === null ? name : `(${rank}) ${name}`;
}

function matches(game: ScheduleGame, rankedOnly: boolean, conference: string) {
  if (rankedOnly && game.homeRank === null && game.awayRank === null) {
    return false;
  }
  if (conference !== "all" && game.homeConference !== conference && game.awayConference !== conference) {
    return false;
  }
  return true;
}

function inMonth(opensOn: string, dayIndex: number, year: number, month: number) {
  const placed = monthOf(opensOn, dayIndex);
  return placed?.year === year && placed?.month === month;
}
