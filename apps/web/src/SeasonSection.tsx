import { NavLink, Outlet, useOutletContext } from "react-router-dom";
import type { Office } from "./types";

export function SeasonSection() {
  const office = useOutletContext<Office>();
  return (
    <div>
      <nav className="mb-8 flex flex-wrap gap-x-6 gap-y-2 font-sans text-sm font-semibold">
        <Tab to="/season/standings">Standings</Tab>
        <Tab to="/season/leaders">Leaders</Tab>
        <Tab to="/season/scores">Scores</Tab>
      </nav>
      <Outlet context={office} />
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
