"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { GitBranch, LayoutList, RefreshCw } from "lucide-react";
import { EquipeDto } from "@/features/equipe/types";
import { MatchDto } from "@/features/match/types";
import { matchApi } from "@/features/match/matchApi";
import { tournoiApi } from "@/features/tournoi/tournoiApi";
import { TournoiDetailDto } from "@/features/tournoi/types";
import {
  AdaptiveThemePalette,
  buildFallbackPaletteForTitle,
  extractDominantPalette,
} from "@/features/tournoi/utils/extractDominantColor";
import { ClassicTournamentView } from "./ClassicTournamentView";
import { BracketTreeView } from "./BracketTreeView";

interface TournamentViewerProps {
  initialTournoi: TournoiDetailDto;
  initialClassement: EquipeDto[];
  initialMatches: MatchDto[];
  initialView?: "classic" | "tree";
}

function applyRootThemeVariables(palette: AdaptiveThemePalette) {
  const root = document.documentElement.style;
  root.setProperty("--theme-accent", palette.accent);
  root.setProperty("--theme-accent-ink", palette.accentInk);
  root.setProperty("--theme-accent-soft", palette.accentSoft);
  root.setProperty("--theme-secondary", palette.secondary);
  root.setProperty("--theme-orb-1", palette.orb1);
  root.setProperty("--theme-orb-2", palette.orb2);
  root.setProperty("--theme-orb-3", palette.secondary);
}

function resetRootThemeVariables() {
  const root = document.documentElement.style;
  root.removeProperty("--theme-accent");
  root.removeProperty("--theme-accent-ink");
  root.removeProperty("--theme-accent-soft");
  root.removeProperty("--theme-secondary");
  root.removeProperty("--theme-orb-1");
  root.removeProperty("--theme-orb-2");
  root.removeProperty("--theme-orb-3");
}

export function TournamentViewer({
  initialTournoi,
  initialClassement,
  initialMatches,
  initialView = "classic",
}: TournamentViewerProps) {
  const router = useRouter();
  const [view, setView] = useState<"classic" | "tree">(initialView);
  const [tournoi, setTournoi] = useState<TournoiDetailDto>(initialTournoi);
  const [classement, setClassement] = useState<EquipeDto[]>(initialClassement);
  const [matches, setMatches] = useState<MatchDto[]>(initialMatches);
  const [refreshing, setRefreshing] = useState(false);
  const [palette, setPalette] = useState<AdaptiveThemePalette>(() =>
    buildFallbackPaletteForTitle(initialTournoi.jeu.titre)
  );

  const bannerImage = tournoi.jeu.urlBanniere ?? tournoi.jeu.urlImage;

  useEffect(() => {
    let active = true;
    const initial = buildFallbackPaletteForTitle(tournoi.jeu.titre);
    setPalette(initial);
    applyRootThemeVariables(initial);

    extractDominantPalette(bannerImage, tournoi.jeu.titre).then(
      (extracted) => {
        if (!active) return;
        setPalette(extracted);
        applyRootThemeVariables(extracted);
      }
    );

    return () => {
      active = false;
      resetRootThemeVariables();
    };
  }, [bannerImage, tournoi.jeu.titre]);

  const switchView = (nextView: "classic" | "tree") => {
    setView(nextView);
    router.replace(`/tournois/${tournoi.id}?view=${nextView}`, {
      scroll: false,
    });
  };

  const refreshData = async () => {
    setRefreshing(true);
    try {
      const [freshTournoi, freshClassement, freshMatches] = await Promise.all([
        tournoiApi.getTournament(tournoi.id),
        tournoiApi.getClassement(tournoi.id),
        matchApi.listMatchesForTournament(tournoi.id),
      ]);
      setTournoi(freshTournoi);
      setClassement(freshClassement);
      setMatches(freshMatches);
    } finally {
      setRefreshing(false);
    }
  };

  return (
    <div className="space-y-6 sm:space-y-8">
      {/* Fil d'ariane épuré */}
      <div className="flex min-w-0 items-center gap-2 text-xs font-medium tracking-wider uppercase text-[#5A6270]">
        <Link href="/tournois" className="inline-flex min-h-11 shrink-0 items-center hover:text-[#11141A]">
          Tournois
        </Link>
        <span>/</span>
        <span className="truncate text-[#11141A]">{tournoi.nom}</span>
      </div>

      {/* En-tête du tournoi avec thème adaptatif issu de la couverture du jeu */}
      <section className="glass-panel-strong relative overflow-hidden">
        {/* Liseré d'accent dynamique du tournoi */}
        <div
          aria-hidden="true"
          className="h-1.5 w-full transition-colors duration-500"
          style={{
            background: `linear-gradient(90deg, transparent 0%, ${palette.accent} 100%)`,
          }}
        />

        {/* Fond discret de la bannière du jeu en pleine hauteur */}
        {bannerImage && (
          <div
            aria-hidden="true"
            className="pointer-events-none absolute inset-y-0 right-0 w-2/3 opacity-[0.22]"
            style={{
              backgroundImage: `url(${bannerImage})`,
              backgroundSize: "cover",
              backgroundPosition: "center",
              maskImage: "linear-gradient(to left, black 0%, transparent 100%)",
              WebkitMaskImage:
                "linear-gradient(to left, black 0%, transparent 100%)",
            }}
          />
        )}

        <div className="relative flex flex-col gap-6 p-5 sm:p-8 lg:flex-row lg:items-end lg:justify-between">
          <div className="min-w-0 space-y-3">
            <div className="flex flex-wrap items-center gap-2">
              <span
                className="px-3 py-1 text-[11px] font-semibold tracking-widest uppercase transition-colors duration-500"
                style={
                  tournoi.statut
                    ? {
                        backgroundColor: palette.accent,
                        color: palette.accentInk,
                      }
                    : {
                        backgroundColor: "#E9ECF2",
                        color: "#49505C",
                      }
                }
              >
                {tournoi.statut ? "En cours" : "Inactif / Terminé"}
              </span>
              <span className="bg-white/90 px-3 py-1 text-[11px] font-medium tracking-wider uppercase text-[#11141A]">
                {tournoi.jeu.titre}
              </span>
            </div>

            <h1 className="break-words text-2xl font-semibold tracking-tight text-[#11141A] sm:text-3xl">
              {tournoi.nom}
            </h1>

            <div className="flex flex-wrap gap-x-6 gap-y-2 text-xs text-[#5A6270]">
              <span>
                Capacité :{" "}
                <strong className="font-semibold text-[#11141A]">
                  {tournoi.equipes.length} / {tournoi.nbEquipes} équipes
                </strong>
              </span>
              {tournoi.dateDebut && (
                <span>
                  Début :{" "}
                  <strong className="font-semibold text-[#11141A]">
                    {tournoi.dateDebut}
                  </strong>
                </span>
              )}
              {tournoi.dateFin && (
                <span>
                  Fin :{" "}
                  <strong className="font-semibold text-[#11141A]">
                    {tournoi.dateFin}
                  </strong>
                </span>
              )}
            </div>
          </div>

          {/* Sélecteur Vue Classique / Vue en Arbre */}
          <div className="flex flex-wrap items-center gap-2">
            <div className="flex w-full bg-[#ECEEF3] p-1 sm:w-auto">
              <button
                type="button"
                onClick={() => switchView("classic")}
                style={
                  view === "classic"
                    ? {
                        backgroundColor: palette.accent,
                        color: palette.accentInk,
                      }
                    : undefined
                }
                className={`flex flex-1 items-center justify-center gap-2 px-3 py-2.5 text-xs font-semibold tracking-wider uppercase transition-colors sm:flex-none sm:px-4 ${
                  view === "classic"
                    ? ""
                    : "bg-transparent text-[#49505C] hover:bg-white/70 hover:text-[#11141A]"
                }`}
              >
                <LayoutList className="h-3.5 w-3.5" />
                Vue classique
              </button>
              <button
                type="button"
                onClick={() => switchView("tree")}
                style={
                  view === "tree"
                    ? {
                        backgroundColor: palette.accent,
                        color: palette.accentInk,
                      }
                    : undefined
                }
                className={`flex flex-1 items-center justify-center gap-2 px-3 py-2.5 text-xs font-semibold tracking-wider uppercase transition-colors sm:flex-none sm:px-4 ${
                  view === "tree"
                    ? ""
                    : "bg-transparent text-[#49505C] hover:bg-white/70 hover:text-[#11141A]"
                }`}
              >
                <GitBranch className="h-3.5 w-3.5" />
                Vue en arbre
              </button>
            </div>

            <button
              type="button"
              onClick={refreshData}
              disabled={refreshing}
              className="flex items-center gap-2 bg-white px-4 py-2.5 text-xs font-medium tracking-wider uppercase text-[#11141A] hover:bg-[#E9ECF2] disabled:opacity-50"
            >
              <RefreshCw
                className={`h-3.5 w-3.5 ${refreshing ? "animate-spin" : ""}`}
              />
              Actualiser
            </button>
          </div>
        </div>
      </section>

      {view === "classic" ? (
        <ClassicTournamentView
          equipes={tournoi.equipes}
          classement={classement}
          rounds={tournoi.rounds}
          matches={matches}
        />
      ) : (
        <BracketTreeView
          rounds={tournoi.rounds}
          matches={matches}
          nbEquipes={tournoi.nbEquipes}
        />
      )}
    </div>
  );
}
