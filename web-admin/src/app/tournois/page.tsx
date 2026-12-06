"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { Plus, Trash2 } from "lucide-react";
import { jeuApi } from "@/features/jeu/jeuApi";
import { JeuDto } from "@/features/jeu/types";
import { TournamentCreationWizard } from "@/features/tournoi/components/TournamentCreationWizard";
import { tournoiApi } from "@/features/tournoi/tournoiApi";
import { TournoiSummaryDto } from "@/features/tournoi/types";
import { TOURNAMENT_TEMPLATES } from "@/features/tournoi/utils/tournamentGenerator";

export default function AdminTournoisPage() {
  const [tournois, setTournois] = useState<TournoiSummaryDto[]>([]);
  const [jeux, setJeux] = useState<JeuDto[]>([]);
  const [showWizard, setShowWizard] = useState(false);
  const [feedback, setFeedback] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadAll = async () => {
    const [t, j] = await Promise.all([
      tournoiApi.listTournaments(),
      jeuApi.listGames(),
    ]);
    setTournois(t);
    setJeux(j);
    if (t.length === 0) {
      setShowWizard(true);
    }
  };

  useEffect(() => {
    void loadAll();
  }, []);

  const handleToggleStatut = async (t: TournoiSummaryDto) => {
    setError(null);
    try {
      await tournoiApi.updateTournament(t.id, { statut: !t.statut });
      await loadAll();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Mise à jour impossible.");
    }
  };

  const handleDelete = async (id: string) => {
    setError(null);
    setFeedback(null);
    try {
      await tournoiApi.deleteTournament(id);
      setFeedback("Tournoi supprimé.");
      await loadAll();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Suppression impossible.");
    }
  };

  return (
    <div className="space-y-8">
      <div className="glass-panel-strong flex flex-wrap items-center justify-between gap-4 p-8">
        <div>
          <p className="text-[11px] font-semibold tracking-[0.16em] uppercase text-[#000091]">
            Administration
          </p>
          <h1 className="mt-2 text-2xl font-semibold text-[#11141A]">
            Gestion des tournois
          </h1>
          <p className="mt-1 text-sm text-[#5A6270]">
            Créez un tournoi étape par étape ou pilotez vos compétitions
            existantes.
          </p>
        </div>

        <button
          type="button"
          onClick={() => setShowWizard((v) => !v)}
          className="flex items-center gap-2 bg-[#000091] px-5 py-3 text-xs font-semibold uppercase tracking-wider text-white hover:bg-[#11141A]"
        >
          <Plus className="h-4 w-4" />
          {showWizard ? "Masquer l'assistant" : "Nouveau tournoi"}
        </button>
      </div>

      {error && (
        <div className="bg-[#FFF1F2] px-5 py-3 text-xs font-medium text-[#E1000F]">
          {error}
        </div>
      )}
      {feedback && (
        <div className="bg-white px-5 py-3 text-xs font-medium text-[#000091]">
          {feedback}
        </div>
      )}

      {showWizard && (
        <TournamentCreationWizard
          jeux={jeux}
          templates={TOURNAMENT_TEMPLATES}
          onCreated={async (msg) => {
            setFeedback(msg);
            await loadAll();
          }}
          onClose={
            tournois.length > 0 ? () => setShowWizard(false) : undefined
          }
        />
      )}

      {/* Liste des tournois */}
      <div className="glass-panel-strong overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="bg-[#ECEEF3]/80 text-[11px] font-semibold tracking-wider uppercase text-[#5A6270]">
            <tr>
              <th className="px-6 py-4">Nom</th>
              <th className="px-6 py-4">Jeu</th>
              <th className="px-6 py-4">Dates</th>
              <th className="px-6 py-4">Capacité</th>
              <th className="px-6 py-4">Statut</th>
              <th className="px-6 py-4 text-right">Actions</th>
            </tr>
          </thead>
          <tbody>
            {tournois.length === 0 ? (
              <tr>
                <td
                  colSpan={6}
                  className="px-6 py-10 text-center text-sm text-[#5A6270]"
                >
                  Aucun tournoi pour le moment. Utilisez l&apos;assistant
                  ci-dessus pour lancer le premier.
                </td>
              </tr>
            ) : (
              tournois.map((t, idx) => (
                <tr
                  key={t.id}
                  className={idx % 2 === 0 ? "bg-white/80" : "bg-[#F6F7FA]/80"}
                >
                  <td className="px-6 py-4 font-semibold text-[#11141A]">
                    {t.nom}
                  </td>
                  <td className="px-6 py-4 text-[#49505C]">{t.jeu.titre}</td>
                  <td className="px-6 py-4 text-xs tabular-nums text-[#5A6270]">
                    {t.dateDebut ?? "—"} → {t.dateFin ?? "—"}
                  </td>
                  <td className="px-6 py-4 text-xs tabular-nums text-[#5A6270]">
                    {t.nbEquipes}
                  </td>
                  <td className="px-6 py-4">
                    <button
                      type="button"
                      onClick={() => void handleToggleStatut(t)}
                      className={`px-3 py-1 text-[10px] font-semibold uppercase tracking-widest ${
                        t.statut
                          ? "bg-[#000091] text-white"
                          : "bg-[#E9ECF2] text-[#49505C]"
                      }`}
                    >
                      {t.statut ? "Actif" : "Inactif"}
                    </button>
                  </td>
                  <td className="px-6 py-4">
                    <div className="flex justify-end gap-2">
                      <Link
                        href={`/tournois/${t.id}`}
                        className="bg-[#11141A] px-3.5 py-2 text-[11px] font-semibold uppercase tracking-wider text-white hover:bg-[#000091]"
                      >
                        Ouvrir la console
                      </Link>
                      <button
                        type="button"
                        onClick={() => void handleDelete(t.id)}
                        className="bg-[#F2F4F8] p-2 text-[#E1000F] hover:bg-[#E1000F] hover:text-white"
                        aria-label="Supprimer le tournoi"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
