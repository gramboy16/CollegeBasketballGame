import { useEffect, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useOutletContext } from "react-router-dom";
import { ApiError, api } from "./api";
import type { Defense, GamePlan, Office as OfficeView } from "./types";

const DEFENSES: { id: Defense; label: string }[] = [
  { id: "DROP", label: "Drop" },
  { id: "PRESSURE", label: "Pressure" },
];

export function Strategy() {
  const seeded = useOutletContext<OfficeView>();
  const queryClient = useQueryClient();
  const career = useQuery({ queryKey: ["current"], queryFn: api.current });
  const office = career.data?.career ?? seeded;
  const [pace, setPace] = useState(office.gamePlan?.pace ?? 5);
  const [shotDiet, setShotDiet] = useState(office.gamePlan?.shotDiet ?? 5);
  const [defense, setDefense] = useState<Defense>(office.gamePlan?.defense ?? "DROP");

  useEffect(() => {
    if (!office.gamePlan) {
      return;
    }
    setPace(office.gamePlan.pace);
    setShotDiet(office.gamePlan.shotDiet);
    setDefense(office.gamePlan.defense);
  }, [office.gamePlan]);

  const plan: GamePlan = { pace, shotDiet, defense };
  const saved = office.gamePlan;
  const dirty = !saved || saved.pace !== pace || saved.shotDiet !== shotDiet || saved.defense !== defense;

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
        <Slider label="Pace" value={pace} onChange={setPace} />
        <Slider label="Shots" value={shotDiet} onChange={setShotDiet} />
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

function Slider({ label, value, onChange }: { label: string; value: number; onChange: (value: number) => void }) {
  return (
    <label className="block border border-brass/40 bg-paper px-3 py-3">
      <span className="font-sans text-xs font-semibold uppercase tracking-widest text-brass">{label}</span>
      <span className="ml-2 font-sans text-sm tabular-nums text-ink">{value}</span>
      <input
        className="mt-3 w-full accent-brass"
        type="range"
        min={1}
        max={10}
        step={1}
        value={value}
        aria-label={label}
        onChange={(event) => onChange(Number(event.target.value))}
      />
    </label>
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
