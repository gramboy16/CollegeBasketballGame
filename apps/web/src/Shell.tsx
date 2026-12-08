import type { ReactNode } from "react";
import { NavLink, Navigate, Outlet } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { api } from "./api";
import { useAuth } from "./auth";
import { formatDay } from "./calendar";

export function Shell() {
  const { user, signOut } = useAuth();
  const career = useQuery({ queryKey: ["current"], queryFn: api.current });

  if (career.isLoading) {
    return (
      <Frame>
        <p className="font-sans text-ink/70">Opening the office…</p>
      </Frame>
    );
  }
  if (career.isError) {
    return (
      <Frame>
        <p className="font-sans text-ink">{career.error.message}</p>
        <button className="btn mt-4" onClick={() => career.refetch()}>Try again</button>
      </Frame>
    );
  }
  if (!career.data?.career) {
    return <Navigate to="/home" replace />;
  }

  const office = career.data.career;
  return (
    <div className="mx-auto min-h-screen max-w-5xl px-4 py-8">
      <header className="rounded-t-md border border-b-0 border-brass/40 bg-paper px-6 py-5 shadow-sm">
        <div className="flex items-start justify-between gap-4">
          <div>
            <p className="font-sans text-xs font-semibold uppercase tracking-[0.22em] text-brass">The Program</p>
            <h1 className="font-display text-4xl italic leading-tight text-ink">{office.teamName}</h1>
            <p className="mt-1 font-sans text-sm text-ink/70">
              {office.conference} · {phaseLabel(office.phase)} {office.seasonYear} · {office.coachName}
            </p>
            <p className="mt-3 font-display text-2xl text-ink">{formatDay(office.opensOn, office.currentDay, true)}</p>
          </div>
          <button className="font-sans text-sm text-ink/60 underline decoration-brass/50" onClick={signOut}>
            Sign out {user}
          </button>
        </div>
        <dl className="mt-5 grid grid-cols-3 gap-3 border-t border-paper-dark pt-4 font-sans">
          <Stat label="Record" value={`${office.wins}–${office.losses}`} />
          <Stat label="Job security" value={String(office.jobSecurity)} />
          <Stat
            label="Next"
            value={office.nextEvent ? formatDay(office.opensOn, office.nextEvent.dayIndex) : "clear"}
          />
        </dl>
        <p className="mt-3 font-display text-lg text-ink">
          {office.nextEvent?.summary ?? "The calendar is clear."}
        </p>
      </header>
      <nav className="flex flex-wrap gap-x-6 gap-y-2 border-x border-brass/40 bg-paper-dark px-6 py-3 font-sans text-sm font-semibold">
        <Tab to="/office">Office</Tab>
        <Tab to="/team">Team</Tab>
        <Tab to="/season">Season</Tab>
        <Tab to="/calendar">Calendar</Tab>
        <Tab to="/teams">Teams</Tab>
      </nav>
      <main className="rounded-b-md border border-t-0 border-brass/40 bg-paper px-6 py-6">
        <Outlet context={office} />
      </main>
    </div>
  );
}

function Frame({ children }: { children: ReactNode }) {
  return (
    <div className="mx-auto max-w-xl px-4 py-16">
      <div className="rounded-md border border-brass/40 bg-paper px-8 py-8">{children}</div>
    </div>
  );
}

function Stat({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <dt className="text-xs uppercase tracking-widest text-brass">{label}</dt>
      <dd className="font-display text-2xl text-ink">{value}</dd>
    </div>
  );
}

function Tab({ to, children }: { to: string; children: string }) {
  return (
    <NavLink
      to={to}
      className={({ isActive }) =>
        isActive ? "text-clay underline decoration-2 underline-offset-8" : "text-ink/70"
      }
    >
      {children}
    </NavLink>
  );
}

function phaseLabel(phase: string) {
  return phase.charAt(0) + phase.slice(1).toLowerCase().replaceAll("_", " ");
}
