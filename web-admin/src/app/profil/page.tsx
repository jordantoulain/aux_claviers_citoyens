"use client";

import { FormEvent, useEffect, useState } from "react";
import { useAuth } from "@/features/auth/AuthContext";
import { estAdmin } from "@/features/auth/acces";
import { DoubleAuthentificationCard } from "@/features/auth/DoubleAuthentificationCard";
import { PasswordRules } from "@/features/auth/PasswordRules";
import {
  PASSWORD_MAX_LENGTH,
  PASSWORD_MIN_LENGTH,
} from "@/features/auth/passwordPolicy";
import { utilisateurApi } from "@/features/utilisateur/utilisateurApi";
import { catalogueApi } from "@/features/catalogue/catalogueApi";
import { ClesApiCatalogueCard } from "@/features/catalogue/ClesApiCatalogueCard";
import {
  SourceCatalogue,
  SourceCatalogueDto,
} from "@/features/catalogue/types";

export default function ProfilPage() {
  const { user, refreshUser } = useAuth();
  const [email, setEmail] = useState(user?.email ?? "");
  const [nom, setNom] = useState(user?.nom ?? "");
  const [motDePasseActuel, setMotDePasseActuel] = useState("");
  const [nouveauMotDePasse, setNouveauMotDePasse] = useState("");
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [sources, setSources] = useState<SourceCatalogueDto[]>([]);
  const [source, setSource] = useState<SourceCatalogue>(
    user?.sourceCatalogue ?? "STEAM"
  );

  const admin = user ? estAdmin(user) : false;

  const chargerSources = () =>
    catalogueApi
      .sources()
      .then(setSources)
      .catch(() => setSources([]));

  useEffect(() => {
    if (admin) void chargerSources();
  }, [admin]);

  useEffect(() => {
    if (user?.sourceCatalogue) setSource(user.sourceCatalogue);
  }, [user?.sourceCatalogue]);

  if (!user) return null;

  const handleUpdateDetails = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setMessage(null);
    try {
      await utilisateurApi.updateDetails(user.id, { email, nom });
      await refreshUser();
      setMessage("Informations personnelles mises à jour.");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Mise à jour échouée.");
    }
  };

  const handleUpdateSource = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setMessage(null);
    try {
      await utilisateurApi.updateDetails(user.id, { sourceCatalogue: source });
      await refreshUser();
      setMessage("Source de recherche de jeux mise à jour.");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Mise à jour échouée.");
    }
  };

  const handleUpdatePassword = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setMessage(null);
    try {
      const res = await utilisateurApi.updatePassword(user.id, {
        motDePasseActuel,
        nouveauMotDePasse,
      });
      setMotDePasseActuel("");
      setNouveauMotDePasse("");
      setMessage(res.message);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Changement échoué.");
    }
  };

  return (
    <div className="space-y-6 sm:space-y-8">
      <div className="glass-panel-strong p-5 sm:p-8">
        <p className="text-[11px] font-semibold tracking-[0.16em] uppercase text-[#000091]">
          {admin ? "Compte administrateur" : "Compte jury"}
        </p>
        <h1 className="mt-2 text-2xl font-semibold text-[#11141A]">
          Mon profil
        </h1>
        <p className="mt-1 break-all text-xs text-[#5A6270]">ID : {user.id}</p>
      </div>

      {error && (
        <div className="bg-[#FFF1F2] px-5 py-3 text-xs font-medium text-[#E1000F]">
          {error}
        </div>
      )}
      {message && (
        <div className="bg-white px-5 py-3 text-xs font-medium text-[#000091]">
          {message}
        </div>
      )}

      <div className="grid grid-cols-1 gap-4 sm:gap-6 md:grid-cols-2">
        <form
          onSubmit={handleUpdateDetails}
          className="glass-panel-strong min-w-0 space-y-4 p-5 sm:p-6"
        >
          <h2 className="text-xs font-semibold tracking-widest uppercase text-[#5A6270]">
            Informations personnelles
          </h2>
          <input
            type="email"
            required
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="E-mail"
            className="w-full bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
          />
          <input
            type="text"
            maxLength={120}
            value={nom}
            onChange={(e) => setNom(e.target.value)}
            placeholder="Nom d'affichage"
            className="w-full bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
          />
          <button
            type="submit"
            className="bg-[#11141A] px-5 py-3 text-xs font-semibold tracking-wider uppercase text-white hover:bg-[#000091]"
          >
            Enregistrer
          </button>
        </form>

        <form
          onSubmit={handleUpdatePassword}
          className="glass-panel-strong min-w-0 space-y-4 p-5 sm:p-6"
        >
          <h2 className="text-xs font-semibold tracking-widest uppercase text-[#5A6270]">
            Sécurité — Mot de passe
          </h2>
          <input
            type="password"
            required
            maxLength={PASSWORD_MAX_LENGTH}
            autoComplete="current-password"
            value={motDePasseActuel}
            onChange={(e) => setMotDePasseActuel(e.target.value)}
            placeholder="Mot de passe actuel"
            className="w-full bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
          />
          <input
            type="password"
            required
            minLength={PASSWORD_MIN_LENGTH}
            maxLength={PASSWORD_MAX_LENGTH}
            autoComplete="new-password"
            value={nouveauMotDePasse}
            onChange={(e) => setNouveauMotDePasse(e.target.value)}
            placeholder="Nouveau mot de passe"
            className="w-full bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
          />
          <PasswordRules password={nouveauMotDePasse} />
          <button
            type="submit"
            className="bg-[#11141A] px-5 py-3 text-xs font-semibold tracking-wider uppercase text-white hover:bg-[#000091]"
          >
            Modifier le mot de passe
          </button>
        </form>

        <DoubleAuthentificationCard />

        {admin && (
          <form
            onSubmit={handleUpdateSource}
            className="glass-panel-strong min-w-0 space-y-4 p-5 sm:p-6 md:col-span-2"
          >
            <h2 className="text-xs font-semibold tracking-widest uppercase text-[#5A6270]">
              Source de recherche de jeux
            </h2>
            <p className="text-xs text-[#5A6270]">
              Base de données publique interrogée par la barre de recherche de la
              page Jeux pour récupérer le nom, l&apos;image et la bannière.
            </p>
            <select
              value={source}
              onChange={(e) => setSource(e.target.value as SourceCatalogue)}
              aria-label="Source de recherche de jeux"
              className="w-full bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
            >
              {sources.length === 0 && <option value={source}>{source}</option>}
              {sources.map((s) => (
                <option key={s.code} value={s.code} disabled={!s.disponible}>
                  {s.libelle}
                  {s.disponible ? "" : " — clé API manquante"}
                </option>
              ))}
            </select>
            <button
              type="submit"
              disabled={source === user.sourceCatalogue}
              className="bg-[#11141A] px-5 py-3 text-xs font-semibold tracking-wider uppercase text-white hover:bg-[#000091] disabled:opacity-50"
            >
              Enregistrer la source
            </button>
          </form>

        )}

        {admin && <ClesApiCatalogueCard onChange={() => void chargerSources()} />}
      </div>
    </div>
  );
}
