import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Link, useOutletContext } from "react-router-dom";
import { ApiError, api } from "./api";
import type { Office as OfficeView, Standing } from "./types";
import { FOCUSES } from "./types";

export function Office() {
  const seeded = useOutletContext<OfficeView>();
  const queryClient = useQueryClient();
  const career = useQuery({ queryKey: ["current"], queryFn: api.current });
  const office = career.data?.career ?? seeded;
  const standings = useQuery({
    queryKey: ["standings", office.id],
    queryFn: () => api.standings(office.id),
  });

  const tip = useMutation({
    mutationFn: () => api.continue(office.id, office.version),
    onSuccess: (next) => {
      queryClient.setQueryData(["current"], { career: next });
      queryClient.invalidateQueries({ queryKey: ["standings", next.id] });
      queryClient.invalidateQueries({ queryKey: ["leaders", next.id] });
      queryClient.invalidateQueries({ queryKey: ["games", next.id] });
      queryClient.invalidateQueries({ queryKey: ["roster", next.id] });
    },
  });

  const focus = FOCUSES.find((option) => option.id === office.focus);
  const place = standings.data ? conferencePlace(standings.data, office.teamName) : null;
  const result = office.lastResult;
  const blocked = office.nextEvent?.continueBlocked ?? false;

  return (
    <div>
      <h2 className="font-display text-2xl italic">Office</h2>
      <div className="mt-4 grid gap-6 sm:grid-cols-2">
        <section>
          <h3 className="font-sans text-xs font-semibold uppercase tracking-widest text-brass">Coach</h3>
          <p className="mt-2 font-display text-2xl text-ink">{office.coachName}</p>
          <dl className="mt-3 space-y-1 font-sans text-sm">
            <Fact label="Focus" value={focus?.title ?? office.focus} />
            <Fact label="Reputation" value={String(office.reputation)} />
            <Fact label="Job security" value={String(office.jobSecurity)} />
          </dl>
          {focus && <p className="mt-3 font-sans text-sm text-ink/70">{focus.detail}</p>}
        </section>
        <section>
          <h3 className="font-sans text-xs font-semibold uppercase tracking-widest text-brass">Program</h3>
          <p className="mt-2 font-display text-2xl text-ink">{office.teamName}</p>
          <dl className="mt-3 space-y-1 font-sans text-sm">
            <Fact label="Conference" value={office.conference} />
            <Fact label="Prestige" value={String(office.prestige)} />
            <Fact label="Season" value={String(office.seasonYear)} />
          </dl>
        </section>
      </div>

      <section className="mt-8">
        <h3 className="font-sans text-xs font-semibold uppercase tracking-widest text-brass">Record</h3>
        <dl className="mt-3 grid gap-4 font-sans sm:grid-cols-3">
          <Place label="Overall" value={`${office.wins}–${office.losses}`} />
          <Place
            label="Conference"
            value={place ? `${place.conferenceWins}–${place.conferenceLosses}` : "—"}
          />
          <Place
            label="Conference place"
            value={place ? place.label : standings.isError ? "—" : "…"}
          />
        </dl>
        {standings.isError && (
          <p className="mt-3 font-sans text-sm text-clay">The standings did not load, so the conference place is missing.</p>
        )}
      </section>

      {result && (
        <section className="mt-8">
          <h3 className="font-sans text-xs font-semibold uppercase tracking-widest text-brass">Last game</h3>
          <p className="mt-2 font-display text-2xl text-ink">
            {result.homeTeam} {result.homeScore}, {result.awayTeam} {result.awayScore}
          </p>
          <p className="mt-1 font-sans text-sm text-brass">
            {result.countsInStandings ? "Counts in the standings" : "Exhibition · stays off the record"}
          </p>
          {result.highlights.length > 0 && (
            <ul className="mt-3 space-y-1 font-sans text-sm text-ink/80">
              {result.highlights.slice(0, 3).map((line) => (
                <li key={line}>{line}</li>
              ))}
            </ul>
          )}
          <Link className="mt-3 inline-block font-sans text-sm text-clay underline" to={`/scores/${result.gameId}`}>
            Full box score
          </Link>
        </section>
      )}

      {office.nextEvent && (
        <div className="mt-8">
          {blocked && office.nextEvent.blockReason && (
            <p className="mb-3 font-sans text-sm text-clay">{office.nextEvent.blockReason}</p>
          )}
          <button className="btn" disabled={blocked || tip.isPending} onClick={() => tip.mutate()}>
            {tip.isPending ? "Working…" : continueLabel(office.nextEvent.kind)}
          </button>
          {tip.isError && (
            <p className="mt-3 font-sans text-sm text-clay">
              {tip.error instanceof ApiError ? tip.error.message : "That did not go through."}
            </p>
          )}
        </div>
      )}
    </div>
  );
}

function conferencePlace(rows: Standing[], teamName: string) {
  const row = rows.find((item) => item.name === teamName);
  if (!row) {
    return null;
  }
  const ahead = rows.filter(
    (item) =>
      item.conferenceWins > row.conferenceWins ||
      (item.conferenceWins === row.conferenceWins && item.conferenceLosses < row.conferenceLosses),
  ).length;
  const tied =
    rows.filter(
      (item) => item.conferenceWins === row.conferenceWins && item.conferenceLosses === row.conferenceLosses,
    ).length > 1;
  const place = ahead + 1;
  const text = ordinal(place);
  return {
    conferenceWins: row.conferenceWins,
    conferenceLosses: row.conferenceLosses,
    label: `${tied ? `T-${text}` : text} of ${rows.length}`,
  };
}

function ordinal(n: number) {
  const mod100 = n % 100;
  if (mod100 >= 11 && mod100 <= 13) {
    return `${n}th`;
  }
  switch (n % 10) {
    case 1:
      return `${n}st`;
    case 2:
      return `${n}nd`;
    case 3:
      return `${n}rd`;
    default:
      return `${n}th`;
  }
}

function continueLabel(kind: string) {
  if (kind === "PREP") {
    return "Finish prep";
  }
  if (kind === "GAME") {
    return "Tip off";
  }
  if (kind === "SLATE") {
    return "Play the slate";
  }
  return "Continue";
}

function Fact({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex justify-between gap-4">
      <dt className="text-ink/60">{label}</dt>
      <dd>{value}</dd>
    </div>
  );
}

function Place({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <dt className="text-xs uppercase tracking-widest text-brass">{label}</dt>
      <dd className="font-display text-3xl text-ink">{value}</dd>
    </div>
  );
}
