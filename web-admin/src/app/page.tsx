"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { ArrowRight, Gamepad2, ShieldCheck, Trophy, Users } from "lucide-react";
import { useAuth } from "@/features/auth/AuthContext";
import { estAdmin } from "@/features/auth/acces";
import { jeuApi } from "@/features/jeu/jeuApi";
import { joueurApi } from "@/features/joueur/joueurApi";
import { tournoiApi } from "@/features/tournoi/tournoiApi";
import { TournoiSummaryDto } from "@/features/tournoi/types";

export default function DashboardPage() {
  const { user } = useAuth();
  if (!user) return null;
  return estAdmin(user) ? (
    <AdminDashboard />
  ) : (
    <JuryDashboard tournoisAttribues={user.tournoisAttribues} />
  );
}

/** Tableau de bord d'un jury : ses tournois attribués et l'accès à la gestion des équipes. */
function JuryDashboard({ tournoisAttribues }: { tournoisAttribues: string[] }) {
  const [tournois, setTournois] = useState<TournoiSummaryDto[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    tournoiApi
      .listTournaments()
      .then((t) => setTournois(t.filter((x) => tournoisAttribues.includes(x.id))))
      .finally(() => setLoading(false));
  }, [tournoisAttribues]);

  return (
    <div className="space-y-6 sm:space-y-10">
      <section className="glass-panel-strong p-5 sm:p-8">
        <p className="flex items-center gap-2 text-[11px] font-semibold tracking-[0.16em] uppercase text-[#000091]">
          <ShieldCheck className="h-4 w-4" aria-hidden />
          Espace jury
        </p>
        <h1 className="mt-2 text-2xl font-semibold text-[#11141A]">
          Mes tournois
        </h1>
        <p className="mt-1 text-sm text-[#5A6270]">
          Inscrivez les équipes et affectez-leur des joueurs sur les tournois
          qui vous sont attribués.
        </p>
      </section>

      <section className="glass-panel-strong space-y-4 p-5 sm:p-6">
        <h2 className="text-xs font-semibold tracking-widest uppercase text-[#5A6270]">
          Tournois attribués ({loading ? "—" : tournois.length})
        </h2>
        {!loading && tournois.length === 0 && (
          <p className="text-sm text-[#5A6270]">
            Aucun tournoi ne vous est attribué pour le moment. Contactez un
            administrateur.
          </p>
        )}
        <div className="space-y-1.5">
          {tournois.map((t) => (
            <Link
              key={t.id}
              href={`/equipes?tournoi=${t.id}`}
              className="flex flex-wrap items-center justify-between gap-3 bg-[#F4F6F9] px-4 py-3.5 hover:bg-white sm:gap-4 sm:px-5"
            >
              <div className="min-w-0">
                <p className="break-words text-sm font-semibold text-[#11141A]">{t.nom}</p>
                <p className="text-xs text-[#5A6270]">
                  {t.jeu.titre} · {t.nbEquipes} équipes max
                </p>
              </div>
              <span className="flex items-center gap-1 text-xs font-medium text-[#11141A]">
                Gérer les équipes <ArrowRight className="h-3.5 w-3.5" aria-hidden />
              </span>
            </Link>
          ))}
        </div>
      </section>
    </div>
  );
}

function AdminDashboard() {
  const [tournois, setTournois] = useState<TournoiSummaryDto[]>([]);
  const [jeuxCount, setJeuxCount] = useState(0);
  const [joueursCount, setJoueursCount] = useState(0);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      tournoiApi.listTournaments(),
      jeuApi.listGames(),
      joueurApi.listPlayers(),
    ])
      .then(([t, j, p]) => {
        setTournois(t);
        setJeuxCount(j.length);
        setJoueursCount(p.length);
      })
      .finally(() => setLoading(false));
  }, []);

  const activeCount = tournois.filter((t) => t.statut).length;

  return (
    <div className="space-y-6 sm:space-y-10">
      <section className="glass-panel-strong p-5 sm:p-8">
        <p className="text-[11px] font-semibold tracking-[0.16em] uppercase text-[#000091]">
          Back-office protégé
        </p>
        <h1 className="mt-2 text-2xl font-semibold text-[#11141A]">
          Tableau de bord d&apos;administration
        </h1>
        <p className="mt-1 text-sm text-[#5A6270]">
          Pilotez les tournois, les jeux et leurs barèmes, les équipes, les
          joueurs et les scores en direct.
        </p>

        <div className="mt-8 grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
          <div className="bg-white p-5">
            <p className="text-[11px] font-medium uppercase tracking-wider text-[#5A6270]">
              Tournois
            </p>
            <p className="mt-2 text-3xl font-light tabular-nums text-[#11141A]">
              {loading ? "—" : tournois.length}
            </p>
          </div>
          <div className="bg-[#F6F7FA] p-5">
            <p className="text-[11px] font-medium uppercase tracking-wider text-[#5A6270]">
              Actifs
            </p>
            <p className="mt-2 text-3xl font-light tabular-nums text-[#000091]">
              {loading ? "—" : activeCount}
            </p>
          </div>
          <div className="bg-white p-5">
            <p className="text-[11px] font-medium uppercase tracking-wider text-[#5A6270]">
              Jeux configurés
            </p>
            <p className="mt-2 text-3xl font-light tabular-nums text-[#11141A]">
              {loading ? "—" : jeuxCount}
            </p>
          </div>
          <div className="bg-[#F6F7FA] p-5">
            <p className="text-[11px] font-medium uppercase tracking-wider text-[#5A6270]">
              Joueurs enregistrés
            </p>
            <p className="mt-2 text-3xl font-light tabular-nums text-[#11141A]">
              {loading ? "—" : joueursCount}
            </p>
          </div>
        </div>
      </section>

      {/* Raccourcis rapides */}
      <section className="grid grid-cols-1 gap-4 md:grid-cols-3">
        <Link
          href="/tournois"
          className="glass-panel-strong flex items-center justify-between gap-4 p-5 hover:bg-white sm:p-6"
        >
          <div className="space-y-1">
            <Trophy className="h-5 w-5 text-[#000091]" />
            <h2 className="pt-2 text-sm font-semibold text-[#11141A]">
              Gérer les tournois
            </h2>
            <p className="text-xs text-[#5A6270]">
              Créer, configurer équipes, rounds, matchs et scores
            </p>
          </div>
          <ArrowRight className="h-4 w-4 text-[#5A6270]" />
        </Link>

        <Link
          href="/jeux"
          className="glass-panel-strong flex items-center justify-between gap-4 p-5 hover:bg-white sm:p-6"
        >
          <div className="space-y-1">
            <Gamepad2 className="h-5 w-5 text-[#000091]" />
            <h2 className="pt-2 text-sm font-semibold text-[#11141A]">
              Jeux, évènements &amp; barèmes
            </h2>
            <p className="text-xs text-[#5A6270]">
              Définir les jeux et les points associés aux évènements
            </p>
          </div>
          <ArrowRight className="h-4 w-4 text-[#5A6270]" />
        </Link>

        <Link
          href="/joueurs"
          className="glass-panel-strong flex items-center justify-between gap-4 p-5 hover:bg-white sm:p-6"
        >
          <div className="space-y-1">
            <Users className="h-5 w-5 text-[#000091]" />
            <h2 className="pt-2 text-sm font-semibold text-[#11141A]">
              Annuaire des joueurs
            </h2>
            <p className="text-xs text-[#5A6270]">
              Ajouter, modifier ou supprimer les athlètes
            </p>
          </div>
          <ArrowRight className="h-4 w-4 text-[#5A6270]" />
        </Link>
      </section>

      {/* Tournois récents */}
      <section className="glass-panel-strong space-y-4 p-5 sm:p-6">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h2 className="text-xs font-semibold tracking-widest uppercase text-[#5A6270]">
            Tournois récents
          </h2>
          <Link
            href="/tournois"
            className="flex min-h-11 items-center text-xs font-semibold uppercase tracking-wider text-[#11141A] hover:text-[#000091]"
          >
            Ouvrir la gestion →
          </Link>
        </div>

        <div className="space-y-1.5">
          {tournois.slice(0, 5).map((t) => (
            <Link
              key={t.id}
              href={`/tournois/${t.id}`}
              className="flex flex-wrap items-center justify-between gap-3 bg-[#F4F6F9] px-4 py-3.5 hover:bg-white sm:gap-4 sm:px-5"
            >
              <div className="min-w-0">
                <p className="break-words text-sm font-semibold text-[#11141A]">{t.nom}</p>
                <p className="text-xs text-[#5A6270]">
                  {t.jeu.titre} · {t.nbEquipes} équipes max
                </p>
              </div>
              <div className="flex items-center gap-3">
                <span
                  className={`px-2.5 py-1 text-[10px] font-semibold uppercase tracking-widest ${
                    t.statut
                      ? "bg-[#000091] text-white"
                      : "bg-[#E9ECF2] text-[#49505C]"
                  }`}
                >
                  {t.statut ? "Actif" : "Inactif"}
                </span>
                <span className="text-xs font-medium text-[#11141A]">
                  Administrer →
                </span>
              </div>
            </Link>
          ))}
        </div>
      </section>
    </div>
  );
}
