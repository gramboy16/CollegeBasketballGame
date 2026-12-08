import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useOutletContext } from "react-router-dom";
import { ApiError, api } from "./api";
import { lineupChemistry } from "./chemistry";
import { PlayerLink } from "./PlayerCard";
import type { Office, RosterPlayer } from "./types";

const SEGMENTS = 20;
const ON_FLOOR = 5;
const SEATS = ["PG", "SG", "SF", "PF", "C"] as const;
const SEAT_COLOR = ["#2f6f4e", "#3d6f8a", "#8a6430", "#c24d26", "#6b3a4a"];

type Matrix = {
  regulation: string[][];
  overtime: string[];
  garbage: string[];
};

type Draft = {
  signature: string;
  matrix: Matrix;
};

type Block =
  | { kind: "regulation"; index: number }
  | { kind: "overtime" }
  | { kind: "garbage" };

export function DepthChart() {
  const office = useOutletContext<Office>();
  const queryClient = useQueryClient();
  const matrix = useQuery({
    queryKey: ["rotation-matrix", office.id],
    queryFn: () => api.rotationMatrix(office.id),
  });
  const roster = useQuery({
    queryKey: ["roster", office.id],
    queryFn: () => api.roster(office.id),
    enabled: matrix.isSuccess,
  });
  const [draft, setDraft] = useState<Draft | null>(null);
  const [selected, setSelected] = useState<Block>({ kind: "regulation", index: 0 });
  const [armed, setArmed] = useState<number | null>(null);

  const save = useMutation({
    mutationFn: (next: Matrix) => api.saveRotationMatrix(office.id, office.version, next),
    onSuccess: (saved) => {
      queryClient.setQueryData(["rotation-matrix", office.id], saved);
      queryClient.invalidateQueries({ queryKey: ["roster", office.id] });
      queryClient.invalidateQueries({ queryKey: ["current"] });
      setDraft(null);
    },
  });

  if (matrix.isError || roster.isError) {
    const error = matrix.error ?? roster.error;
    return (
      <div>
        <p className="font-sans">{error instanceof Error ? error.message : "The rotation did not load."}</p>
        <button className="btn mt-4" onClick={() => { matrix.refetch(); roster.refetch(); }}>Try again</button>
      </div>
    );
  }
  if (!matrix.data || !roster.data) {
    return <p className="font-sans text-ink/70">Pulling the rotation…</p>;
  }

  const players = roster.data.players;
  const signature = JSON.stringify(matrix.data);
  const current = draft?.signature === signature ? draft.matrix : present(fromServer(matrix.data), players);
  const ready = current.regulation.every((segment) => segment.length === ON_FLOOR)
    && current.overtime.length === ON_FLOOR
    && current.garbage.length === ON_FLOOR;
  const lineup = blockLineup(current, selected);
  const seats = seatsOf(lineup, players);
  const chemistry = lineupChemistry(lineup, players, roster.data.pairs ?? []);

  function edit(next: Matrix) {
    setDraft({ signature, matrix: next });
  }

  function choose(block: Block) {
    setSelected(block);
    setArmed(null);
  }

  function swapSeat(index: number) {
    if (lineup.length !== ON_FLOOR || seats[index] === null) {
      return;
    }
    if (armed === null || armed === index) {
      setArmed(armed === index ? null : index);
      return;
    }
    edit(replaceBlock(current, selected, swap(lineup, armed, index)));
    setArmed(null);
  }

  return (
    <div>
      <h2 className="font-display text-2xl italic">Rotation</h2>
      <p className="mt-1 font-sans text-sm text-ink/70">
        Each block is two minutes and needs five players. The five seats run from point guard to center. Overtime and garbage do not count toward the 200.
      </p>
      <div className="mt-4 overflow-x-auto">
        <table className="border-collapse font-sans text-sm">
          <thead>
            <tr className="text-left text-xs uppercase tracking-wider text-ink/50">
              <th className="sticky left-0 bg-paper py-1 pr-3" />
              <th className="px-2 py-1" colSpan={10}>1st half</th>
              <th className="px-2 py-1" colSpan={10}>2nd half</th>
              <th className="px-2 py-1">OT</th>
              <th className="px-2 py-1">Garbage</th>
              <th className="px-2 py-1">Min</th>
            </tr>
            <tr className="border-b border-ink/20 text-xs text-ink/60">
              <th className="sticky left-0 z-10 bg-paper py-2 pr-3 text-left font-medium">Player</th>
              {current.regulation.map((segment, index) => (
                <BlockHeader
                  key={index}
                  label={clockLabel(index)}
                  count={segment.length}
                  shape={shape(segment, players)}
                  selected={selected.kind === "regulation" && selected.index === index}
                  onSelect={() => choose({ kind: "regulation", index })}
                />
              ))}
              <BlockHeader
                label="OT"
                count={current.overtime.length}
                shape={shape(current.overtime, players)}
                selected={selected.kind === "overtime"}
                onSelect={() => choose({ kind: "overtime" })}
              />
              <BlockHeader
                label="Garbage"
                count={current.garbage.length}
                shape={shape(current.garbage, players)}
                selected={selected.kind === "garbage"}
                onSelect={() => choose({ kind: "garbage" })}
              />
              <th className="px-2 py-2 text-center font-medium"> </th>
            </tr>
          </thead>
          <tbody>
            {players.map((player) => (
              <tr key={player.id} className="border-b border-paper-dark">
                <td className="sticky left-0 z-10 bg-paper py-1 pr-3 whitespace-nowrap">
                  <PlayerLink id={player.id} className="font-medium underline decoration-brass/40">{player.name}</PlayerLink>
                  <span className="ml-2 text-xs text-ink/45">{player.position}</span>
                </td>
                {current.regulation.map((segment, index) => (
                  <td key={index} className={cellClass(selected.kind === "regulation" && selected.index === index)}>
                    <Check
                      label={`${player.name} at ${clockLabel(index)}`}
                      checked={segment.includes(player.id)}
                      color={seatColor(segment, player.id)}
                      onChange={() => edit({
                        ...current,
                        regulation: current.regulation.map((line, lineIndex) => lineIndex === index ? toggle(line, player.id, players) : line),
                      })}
                    />
                  </td>
                ))}
                <td className={cellClass(selected.kind === "overtime")}>
                  <Check
                    label={`${player.name} overtime`}
                    checked={current.overtime.includes(player.id)}
                    color={seatColor(current.overtime, player.id)}
                    onChange={() => edit({ ...current, overtime: toggle(current.overtime, player.id, players) })}
                  />
                </td>
                <td className={cellClass(selected.kind === "garbage")}>
                  <Check
                    label={`${player.name} garbage time`}
                    checked={current.garbage.includes(player.id)}
                    color={seatColor(current.garbage, player.id)}
                    onChange={() => edit({ ...current, garbage: toggle(current.garbage, player.id, players) })}
                  />
                </td>
                <td className="px-2 text-center tabular-nums">{minutes(current, player)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <section className="mt-5" aria-label={blockTitle(selected)}>
        <h3 className="font-sans text-sm font-semibold">
          {blockTitle(selected)}
          <span className="ml-3 font-normal tracking-wide text-ink/50">{shape(lineup, players)}</span>
          {chemistry !== null && (
            <span className="ml-3 font-normal tabular-nums text-ink/70">Chemistry {chemistry.toFixed(1)}</span>
          )}
        </h3>
        <div className="mt-2 grid max-w-3xl grid-cols-5 gap-2">
          {SEATS.map((seat, index) => {
            const playerId = seats[index];
            const player = playerId ? players.find((candidate) => candidate.id === playerId) : undefined;
            return (
              <button
                key={seat}
                type="button"
                disabled={!player}
                aria-pressed={armed === index}
                onClick={() => swapSeat(index)}
                className={`border px-2 py-2 text-left font-sans disabled:opacity-50 ${armed === index ? "border-ink bg-paper-dark" : "border-ink/15 bg-paper"}`}
              >
                <span className="block text-[11px] font-semibold uppercase tracking-wider" style={{ color: SEAT_COLOR[index] }}>{seat}</span>
                <span className="mt-1 block text-sm font-medium">{player ? player.name : "Empty"}</span>
                {player && player.position !== seat && (
                  <span className="mt-1 block text-[11px] text-ink/50">Listed {player.position}</span>
                )}
              </button>
            );
          })}
        </div>
        <p className="mt-2 font-sans text-xs text-ink/55">Click two players to swap their positions for this block.</p>
      </section>
      <button className="btn mt-5" disabled={!ready || save.isPending} onClick={() => save.mutate(current)}>
        {save.isPending ? "Saving…" : "Save rotation"}
      </button>
      {!ready && <p className="mt-2 font-sans text-sm text-clay">Every block, overtime, and garbage needs five players.</p>}
      {save.isError && (
        <p className="mt-2 font-sans text-sm text-clay">
          {save.error instanceof ApiError ? save.error.message : "The rotation was not saved."}
        </p>
      )}
    </div>
  );
}

function BlockHeader({ label, count, shape, selected, onSelect }: { label: string; count: number; shape: string; selected: boolean; onSelect: () => void }) {
  return (
    <th className={cellClass(selected)}>
      <button type="button" aria-pressed={selected} title={shape} onClick={onSelect} className="px-1 py-2 text-center font-medium">
        <span className={count === ON_FLOOR ? "" : "text-clay"}>{label}</span>
        <span className={`block font-sans text-[10px] ${count === ON_FLOOR ? "" : "text-clay"}`}>{count}/{ON_FLOOR}</span>
        <span className="sr-only">{shape}</span>
      </button>
    </th>
  );
}

function Check({ label, checked, color, onChange }: { label: string; checked: boolean; color: string | null; onChange: () => void }) {
  return (
    <input
      aria-label={label}
      type="checkbox"
      checked={checked}
      onChange={onChange}
      style={checked && color ? { accentColor: color } : undefined}
      className="accent-clay"
    />
  );
}

function cellClass(selected: boolean) {
  return `px-1 text-center ${selected ? "bg-brass/15" : ""}`;
}

function fromServer(matrix: { regulation: string[][]; overtime: string[]; garbage: string[] }): Matrix {
  return {
    regulation: matrix.regulation.map((segment) => [...segment]),
    overtime: [...matrix.overtime],
    garbage: [...matrix.garbage],
  };
}

function present(matrix: Matrix, players: RosterPlayer[]): Matrix {
  const generated = fromMinutes(players);
  return {
    regulation: matrix.regulation.map((line, index) => arrange(line, generated.regulation[index], players)),
    overtime: arrange(matrix.overtime, generated.overtime, players),
    garbage: arrange(matrix.garbage, generated.garbage, players),
  };
}

function arrange(saved: string[], generated: string[] | undefined, players: RosterPlayer[]) {
  if (generated && (sameOrder(saved, generated) || sameOrder(saved, [...generated.slice(1), generated[0]]))) {
    return autoSeat(saved, players);
  }
  return [...saved];
}

function fromMinutes(players: RosterPlayer[]): Matrix {
  const ids = players.map((player) => player.id);
  const remaining = players.map((player) => Math.max(0, player.minutes));
  const regulation: string[][] = [];
  for (let segment = 0; segment < SEGMENTS; segment++) {
    const order = remaining
      .map((minutes, index) => ({ minutes, index }))
      .sort((left, right) => right.minutes - left.minutes || left.index - right.index);
    const five: string[] = [];
    for (let seat = 0; seat < ON_FLOOR; seat++) {
      const index = order[seat].index;
      five.push(ids[index]);
      remaining[index] = Math.max(0, remaining[index] - 2);
    }
    regulation.push(five);
  }
  const leaders = players
    .map((player, index) => ({ minutes: player.minutes, index }))
    .sort((left, right) => right.minutes - left.minutes || left.index - right.index)
    .slice(0, ON_FLOOR)
    .map((player) => ids[player.index]);
  return { regulation, overtime: [...leaders], garbage: [...leaders] };
}

function sameOrder(left: string[], right: string[] | undefined) {
  return !!right && left.length === right.length && left.every((id, index) => id === right[index]);
}

function toggle(lineup: string[], playerId: string, players: RosterPlayer[]) {
  if (lineup.includes(playerId)) {
    return autoSeat(lineup.filter((id) => id !== playerId), players);
  }
  if (lineup.length >= ON_FLOOR) {
    return lineup;
  }
  return autoSeat([...lineup, playerId], players);
}

function autoSeat(ids: string[], players: RosterPlayer[]) {
  return place(ids, players).filter((id): id is string => id !== null);
}

function seatsOf(ids: string[], players: RosterPlayer[]) {
  if (ids.length === ON_FLOOR) {
    return [...ids];
  }
  return place(ids, players);
}

function place(ids: string[], players: RosterPlayer[]): (string | null)[] {
  const listed = new Map(players.map((player) => [player.id, player.position]));
  const seats: (string | null)[] = [null, null, null, null, null];
  const ordered = [...ids].sort((left, right) => {
    const leftSeat = seatIndex(listed.get(left));
    const rightSeat = seatIndex(listed.get(right));
    if (leftSeat !== rightSeat) {
      return leftSeat - rightSeat;
    }
    return ids.indexOf(left) - ids.indexOf(right);
  });
  for (const id of ordered) {
    seats[nearestOpen(seats, seatIndex(listed.get(id)))] = id;
  }
  return seats;
}

function seatIndex(position: string | undefined) {
  const index = SEATS.indexOf(position as typeof SEATS[number]);
  return index === -1 ? SEATS.length : index;
}

function nearestOpen(seats: (string | null)[], desired: number) {
  if (desired >= 0 && desired < seats.length && seats[desired] === null) {
    return desired;
  }
  const start = desired < 0 || desired >= seats.length ? 0 : desired;
  for (let distance = 1; distance < seats.length; distance++) {
    const lower = start - distance;
    const higher = start + distance;
    if (lower >= 0 && seats[lower] === null) {
      return lower;
    }
    if (higher < seats.length && seats[higher] === null) {
      return higher;
    }
  }
  const fallback = seats.findIndex((seat) => seat === null);
  return fallback === -1 ? 0 : fallback;
}

function seatColor(lineup: string[], playerId: string) {
  if (lineup.length !== ON_FLOOR) {
    return null;
  }
  const seat = lineup.indexOf(playerId);
  return seat === -1 ? null : SEAT_COLOR[seat];
}

function shape(ids: string[], players: RosterPlayer[]) {
  const listed = new Map(players.map((player) => [player.id, player.position]));
  const rank: Record<string, number> = { G: 0, F: 1, C: 2 };
  return ids
    .map((id) => groupLetter(listed.get(id)))
    .sort((left, right) => rank[left] - rank[right])
    .join(" ");
}

function groupLetter(position: string | undefined) {
  if (position === "PG" || position === "SG") {
    return "G";
  }
  if (position === "SF" || position === "PF") {
    return "F";
  }
  return "C";
}

function swap(lineup: string[], left: number, right: number) {
  const next = [...lineup];
  const hold = next[left];
  next[left] = next[right];
  next[right] = hold;
  return next;
}

function blockLineup(matrix: Matrix, block: Block) {
  if (block.kind === "overtime") {
    return matrix.overtime;
  }
  if (block.kind === "garbage") {
    return matrix.garbage;
  }
  return matrix.regulation[block.index];
}

function replaceBlock(matrix: Matrix, block: Block, lineup: string[]): Matrix {
  if (block.kind === "overtime") {
    return { ...matrix, overtime: lineup };
  }
  if (block.kind === "garbage") {
    return { ...matrix, garbage: lineup };
  }
  return {
    ...matrix,
    regulation: matrix.regulation.map((segment, index) => index === block.index ? lineup : segment),
  };
}

function minutes(matrix: Matrix, player: RosterPlayer) {
  return matrix.regulation.filter((segment) => segment.includes(player.id)).length * 2;
}

function clockLabel(segment: number) {
  const remaining = 40 - segment * 2;
  return `${remaining}:00`;
}

function blockTitle(block: Block) {
  if (block.kind === "overtime") {
    return "Overtime lineup";
  }
  if (block.kind === "garbage") {
    return "Garbage lineup";
  }
  return `On the floor at ${clockLabel(block.index)}`;
}
