"use client";

import { FormEvent, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { authApi } from "@/features/auth/authApi";
import { ApiError } from "@/lib/api-client";
import { useAuth } from "@/features/auth/AuthContext";

export default function LoginPage() {
  const router = useRouter();
  const { setUser } = useAuth();
  const [email, setEmail] = useState("");
  const [motDePasse, setMotDePasse] = useState("");
  const [code, setCode] = useState("");
  const [etapeTotp, setEtapeTotp] = useState(false);
  const [codeSecours, setCodeSecours] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const result = await authApi.login({ email, motDePasse });
      if ("totpRequis" in result) {
        // Mot de passe correct : la double authentification est requise
        setMotDePasse("");
        setEtapeTotp(true);
        return;
      }
      setUser(result);
      router.replace("/");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Échec de connexion.");
    } finally {
      setSubmitting(false);
    }
  };

  const handleSubmitCode = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const user = await authApi.loginTotp(code.trim());
      setUser(user);
      router.replace("/");
    } catch (err) {
      setCode("");
      if (err instanceof ApiError && err.status === 401) {
        setError("Code invalide ou expiré. Réessayez, ou reconnectez-vous si l'étape a expiré.");
      } else {
        setError(err instanceof Error ? err.message : "Échec de la vérification.");
      }
    } finally {
      setSubmitting(false);
    }
  };

  const recommencer = () => {
    setEtapeTotp(false);
    setCode("");
    setCodeSecours(false);
    setError(null);
  };

  return (
    <div className="glass-panel-strong w-full max-w-md p-6 sm:p-8 md:p-10">
      <div className="mb-8 space-y-2">
        <p className="text-[11px] font-semibold tracking-[0.16em] uppercase text-[#000091]">
          Administration — CND
        </p>
        <h1 className="text-2xl font-semibold text-[#11141A]">Connexion</h1>
        <p className="text-xs text-[#5A6270]">
          Authentifiez-vous pour gérer les tournois, jeux, équipes et scores.
        </p>
      </div>

      {error && (
        <div className="mb-5 bg-[#FFF1F2] px-4 py-3 text-xs font-medium text-[#E1000F]">
          {error}
        </div>
      )}

      {etapeTotp ? (
        <form onSubmit={handleSubmitCode} className="space-y-4">
          <div className="space-y-1.5">
            <label
              htmlFor="code-totp"
              className="block text-[11px] font-semibold tracking-wider uppercase text-[#5A6270]"
            >
              {codeSecours ? "Code de secours" : "Code de vérification"}
            </label>
            <p className="text-xs text-[#5A6270]">
              {codeSecours
                ? "Saisissez l'un de vos codes de secours (format XXXXX-XXXXX). Chaque code n'est utilisable qu'une fois."
                : "Saisissez le code à 6 chiffres affiché par votre application d'authentification."}
            </p>
            <input
              id="code-totp"
              type="text"
              required
              autoFocus
              autoComplete="one-time-code"
              inputMode={codeSecours ? "text" : "numeric"}
              pattern={codeSecours ? undefined : "[0-9]{6}"}
              maxLength={codeSecours ? 11 : 6}
              value={code}
              onChange={(e) => setCode(e.target.value)}
              placeholder={codeSecours ? "XXXXX-XXXXX" : "123456"}
              className="w-full bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none tracking-[0.3em]"
            />
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="w-full bg-[#11141A] py-3.5 text-xs font-semibold tracking-widest uppercase text-white hover:bg-[#000091] disabled:opacity-50"
          >
            {submitting ? "Vérification..." : "Vérifier"}
          </button>

          <div className="flex flex-wrap justify-between gap-2 text-xs">
            <button
              type="button"
              onClick={() => {
                setCodeSecours(!codeSecours);
                setCode("");
              }}
              className="min-h-11 font-semibold text-[#000091] hover:underline"
            >
              {codeSecours ? "Utiliser l'application" : "Utiliser un code de secours"}
            </button>
            <button
              type="button"
              onClick={recommencer}
              className="min-h-11 text-[#5A6270] hover:underline"
            >
              Retour
            </button>
          </div>
        </form>
      ) : (
      <form onSubmit={handleSubmit} className="space-y-4">
        <div className="space-y-1.5">
          <label className="block text-[11px] font-semibold tracking-wider uppercase text-[#5A6270]">
            Adresse e-mail
          </label>
          <input
            type="email"
            required
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="admin@cnd.defense.gouv.fr"
            className="w-full bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
          />
        </div>

        <div className="space-y-1.5">
          <label className="block text-[11px] font-semibold tracking-wider uppercase text-[#5A6270]">
            Mot de passe
          </label>
          <input
            type="password"
            required
            maxLength={128}
            autoComplete="current-password"
            value={motDePasse}
            onChange={(e) => setMotDePasse(e.target.value)}
            placeholder="Votre mot de passe"
            className="w-full bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
          />
        </div>

        <button
          type="submit"
          disabled={submitting}
          className="w-full bg-[#11141A] py-3.5 text-xs font-semibold tracking-widest uppercase text-white hover:bg-[#000091] disabled:opacity-50"
        >
          {submitting ? "Connexion..." : "Se connecter"}
        </button>
      </form>
      )}

      <p className="mt-6 text-center text-xs text-[#5A6270]">
        Pas encore de compte ?{" "}
        <Link
          href="/register"
          className="inline-flex min-h-11 items-center font-semibold text-[#11141A] hover:text-[#000091]"
        >
          Créer un compte administrateur
        </Link>
      </p>
    </div>
  );
}
