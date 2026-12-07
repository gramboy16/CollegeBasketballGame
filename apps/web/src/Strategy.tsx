import { useEffect, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useOutletContext } from "react-router-dom";
import { ApiError, api } from "./api";
import type { Defense, GamePlan, Office as OfficeView, Pace, ShotProfile } from "./types";

const PACES: { id: Pace; label: string }[] = [
  { id: "SLOW", label: "Slow" },
  { id: "NEUTRAL", label: "Neutral" },
  { id: "FAST", label: "Fast" },
];

const SHOTS: { id: ShotProfile; label: string }[] = [
  { id: "RIM", label: "Rim" },
  { id: "BALANCED", label: "Balanced" },
  { id: "THREE", label: "Threes" },
];

const DEFENSES: { id: Defense; label: string }[] = [
  { id: "DROP", label: "Drop" },
  { id: "PRESSURE", label: "Pressure" },
];

export function Strategy() {
  const seeded = useOutletContext<OfficeView>();
  const queryClient = useQueryClient();
  const career = useQuery({ queryKey: ["current"], queryFn: api.current });
  const office = career.data?.career ?? seeded;
  const [pace, setPace] = useState<Pace>(office.gamePlan?.pace ?? "NEUTRAL");
  const [shotProfile, setShotProfile] = useState<ShotProfile>(office.gamePlan?.shotProfile ?? "BALANCED");
  const [defense, setDefense] = useState<Defense>(office.gamePlan?.defense ?? "DROP");

  useEffect(() => {
    if (!office.gamePlan) {
      return;
    }
    setPace(office.gamePlan.pace);
    setShotProfile(office.gamePlan.shotProfile);
    setDefense(office.gamePlan.defense);
  }, [office.gamePlan]);

  const plan: GamePlan = { pace, shotProfile, defense };
  const saved = office.gamePlan;
  const dirty =
    !saved || saved.pace !== pace || saved.shotProfile !== shotProfile || saved.defense !== defense;

  const savePlan = useMutation({
    mutationFn: () => api.savePlan(office.id, office.version, plan),
    onSuccess: (next) => {
      queryClient.setQueryData(["current"], { career: next });
    },
  });

  return (
    <div>
      <h2 className="font-display text-2xl italic">Strategy</h2>
      <p className="mt-1 font-sans text-sm text-ink/70">
        This plan belongs to {office.teamName}. It stays in place for every game until you change it.
        {office.focus === "TACTICIAN"
          ? " Your tactician focus makes the plan 85% of the shot mix instead of 70%."
          : " The plan is 70% of the shot mix. The roster supplies the rest."}
      </p>
      <div className="mt-4 grid gap-4 md:grid-cols-3">
        <Choice label="Pace" options={PACES} value={pace} onChange={setPace} />
        <Choice label="Shots" options={SHOTS} value={shotProfile} onChange={setShotProfile} />
        <Choice label="Defense" options={DEFENSES} value={defense} onChange={setDefense} />
      </div>
      <button className="btn mt-5" disabled={!dirty || savePlan.isPending} onClick={() => savePlan.mutate()}>
        {savePlan.isPending ? "Saving…" : dirty ? "Save plan" : "Plan saved"}
      </button>
      {savePlan.isError && (
        <p className="mt-3 font-sans text-sm text-clay">
          {savePlan.error instanceof ApiError ? savePlan.error.message : "That change did not go through."}
        </p>
      )}
    </div>
  );
}

function Choice<T extends string>({
  label,
  options,
  value,
  onChange,
}: {
  label: string;
  options: { id: T; label: string }[];
  value: T;
  onChange: (value: T) => void;
}) {
  return (
    <fieldset>
      <legend className="font-sans text-xs font-semibold uppercase tracking-widest text-brass">{label}</legend>
      <div className="mt-2 flex flex-wrap gap-2">
        {options.map((option) => (
          <label
            key={option.id}
            className={`cursor-pointer border px-3 py-1 font-sans text-sm ${value === option.id ? "border-clay bg-white text-clay" : "border-paper-dark"}`}
          >
            <input
              className="sr-only"
              type="radio"
              name={label}
              checked={value === option.id}
              onChange={() => onChange(option.id)}
            />
            {option.label}
          </label>
        ))}
      </div>
    </fieldset>
  );
}
