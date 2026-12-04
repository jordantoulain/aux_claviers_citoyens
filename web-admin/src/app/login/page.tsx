"use client";

import { FormEvent, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { authApi } from "@/features/auth/authApi";
import { useAuth } from "@/features/auth/AuthContext";

export default function LoginPage() {
  const router = useRouter();
  const { setUser } = useAuth();
  const [email, setEmail] = useState("");
  const [motDePasse, setMotDePasse] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const user = await authApi.login({ email, motDePasse });
      setUser(user);
      router.replace("/");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Échec de connexion.");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="glass-panel-strong w-full max-w-md p-8 md:p-10">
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
            minLength={8}
            maxLength={48}
            value={motDePasse}
            onChange={(e) => setMotDePasse(e.target.value)}
            placeholder="8 à 48 caractères"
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

      <p className="mt-6 text-center text-xs text-[#5A6270]">
        Pas encore de compte ?{" "}
        <Link
          href="/register"
          className="font-semibold text-[#11141A] hover:text-[#000091]"
        >
          Créer un compte administrateur
        </Link>
      </p>
    </div>
  );
}
