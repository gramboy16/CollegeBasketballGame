import { Navigate, Route, Routes } from "react-router-dom";
import type { ReactNode } from "react";
import { useAuth } from "./auth";
import { Shell } from "./Shell";
import { SignIn } from "./SignIn";
import { Home } from "./Home";
import { NewCareer } from "./NewCareer";
import { Office } from "./Office";
import { Roster } from "./Roster";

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
      </Route>
    </Routes>
  );
}
