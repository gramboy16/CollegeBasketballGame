import { FormEvent, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Link, Navigate, useNavigate } from "react-router-dom";
import { ApiError, api } from "./api";
import { FOCUSES, type Focus } from "./types";

export function NewCareer() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const existing = useQuery({ queryKey: ["current"], queryFn: api.current });
  const [coachName, setCoachName] = useState("");
  const [focus, setFocus] = useState<Focus>("TACTICIAN");
  const schools = useQuery({ queryKey: ["schools"], queryFn: api.schools });
  const [programId, setProgramId] = useState("");

  const listed = (schools.data?.conferences ?? []).flatMap((conference) =>
    conference.schools.map((school) => ({ ...school, conference: conference.name })),
  );
  const severalConferences = (schools.data?.conferences.length ?? 0) > 1;
  const selectedProgram = programId || listed[0]?.id || "";

  const create = useMutation({
    mutationFn: () => api.create(coachName.trim(), focus, selectedProgram),
    onSuccess: (office) => {
      queryClient.setQueryData(["current"], { career: office });
      navigate("/office");
    },
  });

  if (existing.data?.career) {
    return <Navigate to="/office" replace />;
  }

  function submit(event: FormEvent) {
    event.preventDefault();
    if (!selectedProgram) return;
    create.mutate();
  }

  return (
    <div className="mx-auto min-h-screen max-w-3xl px-4 py-10">
      <form onSubmit={submit} className="rounded-md border border-brass/40 bg-paper px-8 py-8">
        <Link className="font-sans text-sm text-ink/60 underline decoration-brass/50" to="/home">
          Back
        </Link>
        <p className="mt-4 font-sans text-xs font-semibold uppercase tracking-[0.22em] text-brass">New career</p>
        <h1 className="mt-2 font-display text-4xl italic text-ink">Take a job in the Lakes Conference</h1>
        <label className="mt-6 block font-sans text-sm font-semibold" htmlFor="coach">
          Coach name
        </label>
        <input
          id="coach"
          value={coachName}
          onChange={(event) => setCoachName(event.target.value)}
          maxLength={40}
          className="mt-2 w-full border border-paper-dark bg-white px-3 py-2 font-sans outline-none focus:border-clay"
        />

        <fieldset className="mt-6">
          <legend className="font-sans text-sm font-semibold">Focus</legend>
          <div className="mt-3 grid gap-3 md:grid-cols-3">
            {FOCUSES.map((choice) => (
              <label
                key={choice.id}
                className={`cursor-pointer border px-3 py-3 ${focus === choice.id ? "border-clay bg-white" : "border-paper-dark"}`}
              >
                <input
                  className="sr-only"
                  type="radio"
                  name="focus"
                  checked={focus === choice.id}
                  onChange={() => setFocus(choice.id)}
                />
                <span className="block font-display text-xl">{choice.title}</span>
                <span className="mt-1 block font-sans text-sm leading-5 text-ink/75">{choice.detail}</span>
              </label>
            ))}
          </div>
        </fieldset>

        <fieldset className="mt-6">
          <legend className="font-sans text-sm font-semibold">School</legend>
          {schools.isLoading && <p className="mt-3 font-sans text-sm text-ink/70">Loading the conference…</p>}
          {schools.isError && (
            <p className="mt-3 font-sans text-sm text-clay">
              {schools.error instanceof Error ? schools.error.message : "The conference did not load."}
            </p>
          )}
          <div className="mt-3 grid gap-2 sm:grid-cols-2">
            {listed.map((school) => (
              <label
                key={school.id}
                className={`flex cursor-pointer items-center justify-between border px-3 py-2 font-sans ${selectedProgram === school.id ? "border-clay bg-white" : "border-paper-dark"}`}
              >
                <span>
                  <input
                    className="mr-2"
                    type="radio"
                    name="team"
                    checked={selectedProgram === school.id}
                    onChange={() => setProgramId(school.id)}
                  />
                  {school.name}
                  {severalConferences && <span className="mt-0.5 block text-xs text-ink/60">{school.conference}</span>}
                </span>
                <span className="text-sm text-brass">Prestige {school.prestige}</span>
              </label>
            ))}
          </div>
        </fieldset>

        {create.isError && (
          <p className="mt-4 font-sans text-sm text-clay">
            {create.error instanceof ApiError ? create.error.message : "The career could not be created."}
          </p>
        )}
        <button
          className="btn mt-6"
          type="submit"
          disabled={coachName.trim().length === 0 || selectedProgram.length === 0 || create.isPending}
        >
          {create.isPending ? "Hiring…" : "Take the job"}
        </button>
      </form>
    </div>
  );
}
