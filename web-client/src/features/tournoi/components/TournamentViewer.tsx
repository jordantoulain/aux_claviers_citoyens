"use client";

import { useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { GitBranch, LayoutList, RefreshCw } from "lucide-react";
import { EquipeDto } from "@/features/equipe/types";
import { MatchDto } from "@/features/match/types";
import { matchApi } from "@/features/match/matchApi";
import { tournoiApi } from "@/features/tournoi/tournoiApi";
import { TournoiDetailDto } from "@/features/tournoi/types";
import { ClassicTournamentView } from "./ClassicTournamentView";
import { BracketTreeView } from "./BracketTreeView";

interface TournamentViewerProps {
  initialTournoi: TournoiDetailDto;
  initialClassement: EquipeDto[];
  initialMatches: MatchDto[];
  initialView?: "classic" | "tree";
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
    <div className="space-y-8">
      {/* Fil d'ariane épuré */}
      <div className="flex items-center gap-2 text-xs font-medium tracking-wider uppercase text-[#5A6270]">
        <Link href="/tournois" className="hover:text-[#11141A]">
          Tournois
        </Link>
        <span>/</span>
        <span className="text-[#11141A]">{tournoi.nom}</span>
      </div>

      {/* En-tête du tournoi + Switcher des deux vues */}
      <section className="glass-panel-strong p-8">
        <div className="flex flex-col gap-6 lg:flex-row lg:items-end lg:justify-between">
          <div className="space-y-3">
            <div className="flex flex-wrap items-center gap-2">
              <span
                className={`px-3 py-1 text-[11px] font-semibold tracking-widest uppercase ${
                  tournoi.statut
                    ? "bg-[#000091] text-white"
                    : "bg-[#E9ECF2] text-[#49505C]"
                }`}
              >
                {tournoi.statut ? "En cours" : "Inactif / Terminé"}
              </span>
              <span className="bg-[#F2F4F8] px-3 py-1 text-[11px] font-medium tracking-wider uppercase text-[#11141A]">
                {tournoi.jeu.titre}
              </span>
            </div>

            <h1 className="text-3xl font-semibold tracking-tight text-[#11141A]">
              {tournoi.nom}
            </h1>

            <div className="flex flex-wrap gap-6 text-xs text-[#5A6270]">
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
            <div className="flex bg-[#ECEEF3] p-1">
              <button
                type="button"
                onClick={() => switchView("classic")}
                className={`flex items-center gap-2 px-4 py-2.5 text-xs font-semibold tracking-wider uppercase transition-colors ${
                  view === "classic"
                    ? "bg-[#11141A] text-white"
                    : "bg-transparent text-[#49505C] hover:bg-white/70 hover:text-[#11141A]"
                }`}
              >
                <LayoutList className="h-3.5 w-3.5" />
                Vue classique
              </button>
              <button
                type="button"
                onClick={() => switchView("tree")}
                className={`flex items-center gap-2 px-4 py-2.5 text-xs font-semibold tracking-wider uppercase transition-colors ${
                  view === "tree"
                    ? "bg-[#11141A] text-white"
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
