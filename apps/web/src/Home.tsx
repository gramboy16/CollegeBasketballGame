import { Link } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { api } from "./api";
import { useAuth } from "./auth";

export function Home() {
  const { user, signOut } = useAuth();
  const career = useQuery({ queryKey: ["current"], queryFn: api.current });

  return (
    <div className="mx-auto flex min-h-screen max-w-lg items-center px-4">
      <section className="w-full rounded-md border border-brass/40 bg-paper px-8 py-8">
        <div className="flex items-start justify-between gap-4">
          <p className="font-sans text-xs font-semibold uppercase tracking-[0.22em] text-brass">The Program</p>
          <button className="font-sans text-sm text-ink/60 underline decoration-brass/50" onClick={signOut}>
            Sign out {user}
          </button>
        </div>
        {career.isLoading && <p className="mt-6 font-sans text-sm text-ink/70">Looking up your career…</p>}
        {career.isError && (
          <div className="mt-6">
            <p className="font-sans text-sm text-clay">
              {career.error instanceof Error ? career.error.message : "The career did not load."}
            </p>
            <button className="btn mt-4" onClick={() => career.refetch()}>
              Try again
            </button>
          </div>
        )}
        {career.data?.career && (
          <div className="mt-6">
            <h1 className="font-display text-4xl italic text-ink">{career.data.career.teamName}</h1>
            <p className="mt-2 font-sans text-sm leading-6 text-ink/75">
              {career.data.career.coachName} · {career.data.career.conference} · {career.data.career.wins}–
              {career.data.career.losses}
            </p>
            <Link className="btn mt-6 inline-block" to="/office">
              Open the office
            </Link>
          </div>
        )}
        {career.data && !career.data.career && (
          <div className="mt-6">
            <h1 className="font-display text-4xl italic text-ink">No career yet</h1>
            <p className="mt-3 font-sans text-sm leading-6 text-ink/75">
              This account has no save. Take a job in the Lakes Conference to start one.
            </p>
            <Link className="btn mt-6 inline-block" to="/new">
              Create a career
            </Link>
          </div>
        )}
      </section>
    </div>
  );
}
