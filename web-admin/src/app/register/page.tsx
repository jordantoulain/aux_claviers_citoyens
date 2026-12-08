"use client";

import { FormEvent, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { authApi } from "@/features/auth/authApi";
import { useAuth } from "@/features/auth/AuthContext";
import { PasswordRules } from "@/features/auth/PasswordRules";
import {
  PASSWORD_MAX_LENGTH,
  PASSWORD_MIN_LENGTH,
} from "@/features/auth/passwordPolicy";

export default function RegisterPage() {
  const router = useRouter();
  const { setUser } = useAuth();
  const [email, setEmail] = useState("");
  const [nom, setNom] = useState("");
  const [motDePasse, setMotDePasse] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await authApi.register({
        email,
        motDePasse,
        nom: nom.trim() || undefined,
      });
      // Premier compte : la session est ouverte sur le nouveau compte.
      // Administrateur connecté : il conserve sa propre session.
      const current = await authApi.me();
      setUser(current);
      router.replace("/");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Inscription impossible.");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="glass-panel-strong w-full max-w-md p-6 sm:p-8 md:p-10">
      <div className="mb-8 space-y-2">
        <p className="text-[11px] font-semibold tracking-[0.16em] uppercase text-[#000091]">
          Administration — CND
        </p>
        <h1 className="text-2xl font-semibold text-[#11141A]">Inscription</h1>
        <p className="text-xs text-[#5A6270]">
          Réservé aux administrateurs connectés (ou à la création du tout
          premier compte).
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
            Nom d&apos;affichage (optionnel)
          </label>
          <input
            type="text"
            maxLength={120}
            value={nom}
            onChange={(e) => setNom(e.target.value)}
            placeholder="Capitaine Durand"
            className="w-full bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
          />
        </div>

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
            minLength={PASSWORD_MIN_LENGTH}
            maxLength={PASSWORD_MAX_LENGTH}
            autoComplete="new-password"
            value={motDePasse}
            onChange={(e) => setMotDePasse(e.target.value)}
            placeholder="12 caractères minimum"
            className="w-full bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
          />
          <PasswordRules password={motDePasse} />
        </div>

        <button
          type="submit"
          disabled={submitting}
          className="w-full bg-[#11141A] py-3.5 text-xs font-semibold tracking-widest uppercase text-white hover:bg-[#000091] disabled:opacity-50"
        >
          {submitting ? "Création..." : "Créer le compte"}
        </button>
      </form>

      <p className="mt-6 text-center text-xs text-[#5A6270]">
        Déjà inscrit ?{" "}
        <Link
          href="/login"
          className="inline-flex min-h-11 items-center font-semibold text-[#11141A] hover:text-[#000091]"
        >
          Se connecter
        </Link>
      </p>
    </div>
  );
}
