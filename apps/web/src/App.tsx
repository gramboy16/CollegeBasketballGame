import { Navigate, Route, Routes } from "react-router-dom";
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

function RequireUser({ children }: { children: ReactNode }) {
  const { user } = useAuth();
  if (!user) {
    return <Navigate to="/" replace />;
  }
  return children;
}

export function App() {
  return (
    <Routes>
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
        <Route path="/roster" element={<Roster />} />
        <Route path="/strategy" element={<Strategy />} />
        <Route path="/standings" element={<Standings />} />
        <Route path="/teams" element={<Teams />} />
        <Route path="/teams/:teamId" element={<TeamPage />} />
        <Route path="/leaders" element={<Leaders />} />
        <Route path="/scores" element={<Scores />} />
        <Route path="/scores/:gameId" element={<Score />} />
      </Route>
    </Routes>
  );
}
