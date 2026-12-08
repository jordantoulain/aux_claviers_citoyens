"use client";

import { FormEvent, useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { Trash2 } from "lucide-react";
import { CustomSelect } from "@/components/CustomSelect";
import { useAuth } from "@/features/auth/AuthContext";
import { estAdmin } from "@/features/auth/acces";
import { equipeApi } from "@/features/equipe/equipeApi";
import { EquipeDto } from "@/features/equipe/types";
import { joueurApi } from "@/features/joueur/joueurApi";
import { JoueurDto } from "@/features/joueur/types";
import { tournoiApi } from "@/features/tournoi/tournoiApi";
import { TournoiSummaryDto } from "@/features/tournoi/types";

export default function AdminEquipesPage() {
  const { user } = useAuth();
  const admin = user ? estAdmin(user) : false;
  const tournoisAttribues = user?.tournoisAttribues;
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
    if (!user) return;
    Promise.all([tournoiApi.listTournaments(), joueurApi.listPlayers()]).then(
      async ([toutes, jList]) => {
        // Un jury ne gère que les tournois qui lui sont attribués
        const tList = admin
          ? toutes
          : toutes.filter((t) => tournoisAttribues?.includes(t.id));
        setTournois(tList);
        setJoueurs(jList);
        const demande = new URLSearchParams(window.location.search).get("tournoi");
        const initial = tList.find((t) => t.id === demande) ?? tList[0];
        if (initial) {
          setSelectedTournoiId(initial.id);
          await loadTeamsForTournoi(initial.id);
        }
      }
    );
  }, [user, admin, tournoisAttribues, loadTeamsForTournoi]);

  const handleSelectTournoi = async (tournoiId: string) => {
    setSelectedTournoiId(tournoiId);
    setError(null);
    setMessage(null);
    await loadTeamsForTournoi(tournoiId);
  };

  const assignedPlayerIds = new Set(
    equipes.flatMap((eq) => eq.joueurs.map((j) => j.id))
  );
  const availablePlayers = joueurs.filter((j) => !assignedPlayerIds.has(j.id));

  const handleCreate = async (e: FormEvent) => {
    e.preventDefault();
    if (!selectedTournoiId) return;
    const trimmedNom = nom.trim();
    if (!trimmedNom) {
      setError("Le nom de l'équipe est requis.");
      setMessage(null);
      return;
    }
    if (
      equipes.some(
        (eq) => eq.nom.trim().toLowerCase() === trimmedNom.toLowerCase()
      )
    ) {
      setError(`Une équipe porte déjà le nom « ${trimmedNom} » dans ce tournoi.`);
      setMessage(null);
      return;
    }
    setError(null);
    setMessage(null);
    try {
      await equipeApi.createTeam(selectedTournoiId, {
        nom: trimmedNom,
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
    const trimmedNom = (editNames[equipeId] ?? "").trim();
    if (!trimmedNom) {
      setError("Le nom de l'équipe ne peut pas être vide.");
      setMessage(null);
      return;
    }
    if (
      equipes.some(
        (eq) =>
          eq.id !== equipeId &&
          eq.nom.trim().toLowerCase() === trimmedNom.toLowerCase()
      )
    ) {
      setError(`Une équipe porte déjà le nom « ${trimmedNom} » dans ce tournoi.`);
      setMessage(null);
      return;
    }
    setError(null);
    setMessage(null);
    try {
      await equipeApi.updateTeam(selectedTournoiId, equipeId, {
        nom: trimmedNom,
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
    const picked = playerPick[equipeId];
    const joueurId = availablePlayers.some((j) => j.id === picked)
      ? picked
      : availablePlayers[0]?.id;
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
    <div className="space-y-6 sm:space-y-8">
      <div className="glass-panel-strong flex flex-wrap items-end justify-between gap-4 p-5 sm:p-8">
        <div>
          <p className="text-[11px] font-semibold tracking-[0.16em] uppercase text-[#000091]">
            Formations
          </p>
          <h1 className="mt-2 text-2xl font-semibold text-[#11141A]">
            Gestion des équipes
          </h1>
          <p className="mt-1 text-sm text-[#5A6270]">
            {admin
              ? "Chaque équipe est rattachée à un tournoi et regroupe des joueurs de la base."
              : "Inscrivez les équipes dans les tournois qui vous sont attribués et affectez-leur des joueurs de la base."}
          </p>
        </div>

        {tournois.length > 0 && (
          <CustomSelect
            value={selectedTournoiId}
            onChange={(val) => void handleSelectTournoi(val)}
            variant="muted"
            className="w-full sm:w-auto sm:min-w-64"
            options={tournois.map((t) => ({
              value: t.id,
              label: `${t.nom} (${t.jeu.titre})`,
            }))}
          />
        )}
      </div>

      {!admin && tournois.length === 0 && (
        <p className="glass-panel-strong p-5 text-sm text-[#5A6270]">
          Aucun tournoi ne vous est attribué pour le moment. Contactez un
          administrateur.
        </p>
      )}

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
          className="glass-panel-strong grid grid-cols-1 gap-3 p-5 sm:gap-4 sm:p-6 md:grid-cols-3"
        >
          <div className="flex flex-wrap items-center justify-between gap-2 md:col-span-3">
            <span className="text-xs font-semibold uppercase tracking-widest text-[#5A6270]">
              Inscrire une équipe dans {selectedTournoi.nom} ({equipes.length}{" "}
              / {selectedTournoi.nbEquipes})
            </span>
            {admin && (
              <Link
                href={`/tournois/${selectedTournoi.id}`}
                className="inline-flex min-h-11 items-center text-xs font-semibold uppercase tracking-wider text-[#000091]"
              >
                Console complète du tournoi →
              </Link>
            )}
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
          <div key={eq.id} className="glass-panel-strong min-w-0 space-y-4 p-4 sm:p-6">
            <div className="flex items-center justify-between gap-2">
              <div className="flex min-w-0 flex-1 items-center gap-2">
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
                  aria-label="Nom de l'équipe"
                  className="min-w-0 flex-1 bg-white px-3 py-2 text-sm font-semibold text-[#11141A] focus:outline-none"
                />
                <button
                  type="button"
                  onClick={() => void handleRename(eq.id)}
                  className="shrink-0 bg-[#11141A] px-3 py-2 text-[11px] font-semibold uppercase tracking-wider text-white hover:bg-[#000091]"
                >
                  Renommer
                </button>
              </div>
              <button
                type="button"
                onClick={() => void handleRemoveTeam(eq.id)}
                className="flex shrink-0 items-center justify-center bg-white p-2 text-[#E1000F] hover:bg-[#E1000F] hover:text-white"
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
                    aria-label={`Retirer ${j.tagname} de l'équipe`}
                  >
                    ×
                  </button>
                </span>
              ))}
            </div>

            {joueurs.length > 0 &&
              (availablePlayers.length > 0 ? (
                <div className="flex flex-wrap gap-2 sm:flex-nowrap">
                  <CustomSelect
                    size="sm"
                    variant="white"
                    className="w-full min-w-0 sm:flex-1"
                    value={
                      availablePlayers.some((j) => j.id === playerPick[eq.id])
                        ? playerPick[eq.id]
                        : availablePlayers[0].id
                    }
                    onChange={(val) =>
                      setPlayerPick((prev) => ({
                        ...prev,
                        [eq.id]: val,
                      }))
                    }
                    options={availablePlayers.map((j) => ({
                      value: j.id,
                      label: j.tagname,
                    }))}
                  />
                  <button
                    type="button"
                    onClick={() => void handleAddPlayer(eq.id)}
                    className="w-full shrink-0 bg-[#000091] px-3 py-2 text-[11px] font-semibold uppercase tracking-wider text-white sm:w-auto"
                  >
                    + Ajouter joueur
                  </button>
                </div>
              ) : (
                <p className="text-xs text-[#5A6270]">
                  Tous les joueurs disponibles sont déjà affectés à une équipe de
                  ce tournoi.
                </p>
              ))}
          </div>
        ))}
      </div>
    </div>
  );
}
