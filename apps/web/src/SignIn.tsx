import { FormEvent, useState } from "react";
import { Navigate, useNavigate } from "react-router-dom";
import { ApiError, api, clearUser, storeUser } from "./api";
import { useAuth } from "./auth";

export function SignIn() {
  const { user, signIn } = useAuth();
  const navigate = useNavigate();
  const [name, setName] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  if (user) {
    return <Navigate to="/home" replace />;
  }

  async function submit(event: FormEvent) {
    event.preventDefault();
    const trimmed = name.trim();
    if (!trimmed || pending) {
      return;
    }
    setPending(true);
    setError(null);
    storeUser(trimmed);
    try {
      await api.signIn();
      signIn(trimmed);
      navigate("/home");
    } catch (caught) {
      clearUser();
      setError(caught instanceof ApiError ? caught.message : "Sign-in did not reach the server.");
      setPending(false);
    }
  }

  return (
    <div className="mx-auto flex min-h-screen max-w-lg items-center px-4">
      <form onSubmit={submit} className="w-full rounded-md border border-brass/40 bg-paper px-8 py-8">
        <p className="font-sans text-xs font-semibold uppercase tracking-[0.22em] text-brass">The Program</p>
        <h1 className="mt-2 font-display text-4xl italic text-ink">Sign in</h1>
        <p className="mt-3 font-sans text-sm leading-6 text-ink/75">
          This desk is local. The name you enter is the account the server keeps.
        </p>
        <label className="mt-6 block font-sans text-sm font-semibold" htmlFor="name">
          Your name
        </label>
        <input
          id="name"
          value={name}
          onChange={(event) => setName(event.target.value)}
          maxLength={80}
          className="mt-2 w-full border border-paper-dark bg-white px-3 py-2 font-sans text-ink outline-none focus:border-clay"
          autoFocus
        />
        {error && <p className="mt-4 font-sans text-sm text-clay">{error}</p>}
        <button className="btn mt-6" type="submit" disabled={name.trim().length === 0 || pending}>
          {pending ? "Signing in…" : "Sign in"}
        </button>
      </form>
    </div>
  );
}
