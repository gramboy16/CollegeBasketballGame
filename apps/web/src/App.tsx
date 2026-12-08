import { Navigate, Route, Routes, useLocation, useParams, type Location } from "react-router-dom";
import type { ReactNode } from "react";
import { useAuth } from "./auth";
import { Shell } from "./Shell";
import { SignIn } from "./SignIn";
import { Home } from "./Home";
import { NewCareer } from "./NewCareer";
import { Office } from "./Office";
import { Roster } from "./Roster";
import { Strategy } from "./Strategy";
import { Standings } from "./Standings";
import { Teams } from "./Teams";
import { TeamPage } from "./TeamPage";
import { Leaders } from "./Leaders";
import { Scores } from "./Scores";
import { Score } from "./Score";
import { PlayerCard } from "./PlayerCard";
import { TeamSection } from "./TeamSection";
import { SeasonSection } from "./SeasonSection";
import { DepthChart } from "./DepthChart";
import { CalendarPage } from "./CalendarPage";

function RequireUser({ children }: { children: ReactNode }) {
  const { user } = useAuth();
  if (!user) {
    return <Navigate to="/" replace />;
  }
  return children;
}

export function App() {
  const location = useLocation();
  const background = playerBackground(location);
  return (
    <>
    <Routes location={background ?? location}>
      <Route path="/" element={<SignIn />} />
      <Route
        path="/home"
        element={
          <RequireUser>
            <Home />
          </RequireUser>
        }
      />
      <Route
        path="/new"
        element={
          <RequireUser>
            <NewCareer />
          </RequireUser>
        }
      />
      <Route
        element={
          <RequireUser>
            <Shell />
          </RequireUser>
        }
      >
        <Route path="/office" element={<Office />} />
        <Route path="/team" element={<TeamSection />}>
          <Route index element={<Navigate to="/team/roster" replace />} />
          <Route path="roster" element={<Roster />} />
          <Route path="depth" element={<DepthChart />} />
          <Route path="strategy" element={<Strategy />} />
        </Route>
        <Route path="/season" element={<SeasonSection />}>
          <Route index element={<Navigate to="/season/standings" replace />} />
          <Route path="standings" element={<Standings />} />
          <Route path="leaders" element={<Leaders />} />
          <Route path="scores" element={<Scores />} />
          <Route path="scores/:gameId" element={<Score />} />
        </Route>
        <Route path="/calendar" element={<CalendarPage />} />
        <Route path="/teams" element={<Teams />} />
        <Route path="/teams/:teamId" element={<TeamPage />} />
        <Route path="/roster" element={<Navigate to="/team/roster" replace />} />
        <Route path="/strategy" element={<Navigate to="/team/strategy" replace />} />
        <Route path="/standings" element={<Navigate to="/season/standings" replace />} />
        <Route path="/leaders" element={<Navigate to="/season/leaders" replace />} />
        <Route path="/scores" element={<Navigate to="/season/scores" replace />} />
        <Route path="/scores/:gameId" element={<ScoreRedirect />} />
      </Route>
    </Routes>
    {background && (
      <Routes>
        <Route
          path="/players/:playerId"
          element={
            <RequireUser>
              <PlayerCard />
            </RequireUser>
          }
        />
      </Routes>
    )}
    </>
  );
}

function ScoreRedirect() {
  const { gameId } = useParams();
  return <Navigate to={`/season/scores/${gameId}`} replace />;
}

function playerBackground(location: Location): Location | undefined {
  if (!location.pathname.startsWith("/players/")) {
    return undefined;
  }
  const state = location.state as { background?: Location } | null;
  return (
    state?.background ?? {
      pathname: "/team/roster",
      search: "",
      hash: "",
      state: null,
      key: "player-card",
    }
  );
}
