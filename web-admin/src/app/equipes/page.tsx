"use client";

import { FormEvent, useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { Trash2 } from "lucide-react";
import { equipeApi } from "@/features/equipe/equipeApi";
import { EquipeDto } from "@/features/equipe/types";
import { joueurApi } from "@/features/joueur/joueurApi";
import { JoueurDto } from "@/features/joueur/types";
import { tournoiApi } from "@/features/tournoi/tournoiApi";
import { TournoiSummaryDto } from "@/features/tournoi/types";

export default function AdminEquipesPage() {
  const [tournois, setTournois] = useState<TournoiSummaryDto[]>([]);
  const [selectedTournoiId, setSelectedTournoiId] = useState("");
  const [equipes, setEquipes] = useState<EquipeDto[]>([]);
  const [joueurs, setJoueurs] = useState<JoueurDto[]>([]);
  const [nom, setNom] = useState("");
  const [urlImage, setUrlImage] = useState("");
  const [playerPick, setPlayerPick] = useState<Record<string, string>>({});
  const [editNames, setEditNames] = useState<Record<string, string>>({});
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadTeamsForTournoi = useCallback(async (tournoiId: string) => {
    if (!tournoiId) {
      setEquipes([]);
      return;
    }
    const list = await equipeApi.listTeams(tournoiId);
    setEquipes(list);
    const names: Record<string, string> = {};
    for (const eq of list) names[eq.id] = eq.nom;
    setEditNames(names);
  }, []);

  useEffect(() => {
    Promise.all([tournoiApi.listTournaments(), joueurApi.listPlayers()]).then(
      async ([tList, jList]) => {
        setTournois(tList);
        setJoueurs(jList);
        if (tList.length > 0) {
          setSelectedTournoiId(tList[0].id);
          await loadTeamsForTournoi(tList[0].id);
        }
      }
    );
  }, [loadTeamsForTournoi]);

  const handleSelectTournoi = async (tournoiId: string) => {
    setSelectedTournoiId(tournoiId);
    setError(null);
    setMessage(null);
    await loadTeamsForTournoi(tournoiId);
  };

  const handleCreate = async (e: FormEvent) => {
    e.preventDefault();
    if (!selectedTournoiId) return;
    setError(null);
    setMessage(null);
    try {
      await equipeApi.createTeam(selectedTournoiId, {
        nom,
        urlImage: urlImage.trim() || undefined,
      });
      setNom("");
      setUrlImage("");
      setMessage("Équipe créée dans le tournoi.");
      await loadTeamsForTournoi(selectedTournoiId);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Création impossible.");
    }
  };

  const handleRename = async (equipeId: string) => {
    if (!selectedTournoiId) return;
    setError(null);
    setMessage(null);
    try {
      await equipeApi.updateTeam(selectedTournoiId, equipeId, {
        nom: editNames[equipeId],
      });
      setMessage("Équipe mise à jour.");
      await loadTeamsForTournoi(selectedTournoiId);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Mise à jour impossible.");
    }
  };

  const handleRemoveTeam = async (equipeId: string) => {
    if (!selectedTournoiId) return;
    setError(null);
    setMessage(null);
    try {
      await equipeApi.removeTeam(selectedTournoiId, equipeId);
      setMessage("Équipe retirée du tournoi.");
      await loadTeamsForTournoi(selectedTournoiId);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Suppression impossible.");
    }
  };

  const handleAddPlayer = async (equipeId: string) => {
    const joueurId = playerPick[equipeId] ?? joueurs[0]?.id;
    if (!selectedTournoiId || !joueurId) return;
    setError(null);
    try {
      await equipeApi.addPlayer(selectedTournoiId, equipeId, joueurId);
      setMessage("Joueur ajouté à l'équipe.");
      await loadTeamsForTournoi(selectedTournoiId);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Ajout impossible.");
    }
  };

  const handleRemovePlayer = async (equipeId: string, joueurId: string) => {
    if (!selectedTournoiId) return;
    setError(null);
    try {
      await equipeApi.removePlayer(selectedTournoiId, equipeId, joueurId);
      setMessage("Joueur retiré de l'équipe.");
      await loadTeamsForTournoi(selectedTournoiId);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Retrait impossible.");
    }
  };

  const selectedTournoi = tournois.find((t) => t.id === selectedTournoiId);

  return (
    <div className="space-y-8">
      <div className="glass-panel-strong flex flex-wrap items-end justify-between gap-4 p-8">
        <div>
          <p className="text-[11px] font-semibold tracking-[0.16em] uppercase text-[#000091]">
            Formations
          </p>
          <h1 className="mt-2 text-2xl font-semibold text-[#11141A]">
            Gestion des équipes
          </h1>
          <p className="mt-1 text-sm text-[#5A6270]">
            Chaque équipe est rattachée à un tournoi et regroupe des joueurs de
            la base.
          </p>
        </div>

        <select
          value={selectedTournoiId}
          onChange={(e) => void handleSelectTournoi(e.target.value)}
          className="bg-[#F3F4F7] px-4 py-3 text-sm font-medium text-[#11141A] focus:bg-white focus:outline-none"
        >
          {tournois.map((t) => (
            <option key={t.id} value={t.id}>
              {t.nom} ({t.jeu.titre})
            </option>
          ))}
        </select>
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

      {selectedTournoi && (
        <form
          onSubmit={handleCreate}
          className="glass-panel-strong grid grid-cols-1 gap-4 p-6 md:grid-cols-3"
        >
          <div className="md:col-span-3 flex items-center justify-between">
            <span className="text-xs font-semibold uppercase tracking-widest text-[#5A6270]">
              Inscrire une équipe dans {selectedTournoi.nom} ({equipes.length}{" "}
              / {selectedTournoi.nbEquipes})
            </span>
            <Link
              href={`/tournois/${selectedTournoi.id}`}
              className="text-xs font-semibold uppercase tracking-wider text-[#000091]"
            >
              Console complète du tournoi →
            </Link>
          </div>
          <input
            type="text"
            required
            value={nom}
            onChange={(e) => setNom(e.target.value)}
            placeholder="Nom de l'équipe"
            className="bg-[#F3F4F7] px-4 py-3 text-sm focus:bg-white focus:outline-none"
          />
          <input
            type="text"
            value={urlImage}
            onChange={(e) => setUrlImage(e.target.value)}
            placeholder="URL du logo (vide = générée par seed)"
            className="bg-[#F3F4F7] px-4 py-3 text-sm focus:bg-white focus:outline-none"
          />
          <button
            type="submit"
            className="bg-[#11141A] px-5 py-3 text-xs font-semibold uppercase tracking-wider text-white hover:bg-[#000091]"
          >
            Créer l&apos;équipe
          </button>
        </form>
      )}

      <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
        {equipes.map((eq) => (
          <div key={eq.id} className="glass-panel-strong space-y-4 p-6">
            <div className="flex items-center justify-between gap-2">
              <div className="flex flex-1 items-center gap-2">
                {eq.urlImage && (
                  <img
                    src={eq.urlImage}
                    alt={eq.nom}
                    className="h-9 w-9 shrink-0 bg-[#F3F4F7] object-cover"
                  />
                )}
                <input
                  type="text"
                  value={editNames[eq.id] ?? eq.nom}
                  onChange={(e) =>
                    setEditNames((prev) => ({
                      ...prev,
                      [eq.id]: e.target.value,
                    }))
                  }
                  className="flex-1 bg-white px-3 py-2 text-sm font-semibold text-[#11141A] focus:outline-none"
                />
                <button
                  type="button"
                  onClick={() => void handleRename(eq.id)}
                  className="bg-[#11141A] px-3 py-2 text-[11px] font-semibold uppercase tracking-wider text-white hover:bg-[#000091]"
                >
                  Renommer
                </button>
              </div>
              <button
                type="button"
                onClick={() => void handleRemoveTeam(eq.id)}
                className="bg-white p-2 text-[#E1000F] hover:bg-[#E1000F] hover:text-white"
                aria-label="Retirer l'équipe"
              >
                <Trash2 className="h-4 w-4" />
              </button>
            </div>

            <p className="text-xs font-medium text-[#000091]">
              {eq.points} points de classement
            </p>

            <div className="flex flex-wrap gap-1.5">
              {eq.joueurs.map((j) => (
                <span
                  key={j.id}
                  className="inline-flex items-center gap-2 bg-white px-2.5 py-1 text-xs"
                >
                  {j.tagname}
                  <button
                    type="button"
                    onClick={() => void handleRemovePlayer(eq.id, j.id)}
                    className="text-[#E1000F]"
                  >
                    ×
                  </button>
                </span>
              ))}
            </div>

            {joueurs.length > 0 && (
              <div className="flex gap-2">
                <select
                  value={playerPick[eq.id] ?? joueurs[0].id}
                  onChange={(e) =>
                    setPlayerPick((prev) => ({
                      ...prev,
                      [eq.id]: e.target.value,
                    }))
                  }
                  className="flex-1 bg-white px-3 py-2 text-xs focus:outline-none"
                >
                  {joueurs.map((j) => (
                    <option key={j.id} value={j.id}>
                      {j.tagname}
                    </option>
                  ))}
                </select>
                <button
                  type="button"
                  onClick={() => void handleAddPlayer(eq.id)}
                  className="bg-[#000091] px-3 py-2 text-[11px] font-semibold uppercase tracking-wider text-white"
                >
                  + Ajouter joueur
                </button>
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}
