"use client";

import { FormEvent, useEffect, useState } from "react";
import Link from "next/link";
import { Trash2 } from "lucide-react";
import { jeuApi } from "@/features/jeu/jeuApi";
import { JeuDto } from "@/features/jeu/types";
import { tournoiApi } from "@/features/tournoi/tournoiApi";
import { TournoiSummaryDto } from "@/features/tournoi/types";

export default function AdminTournoisPage() {
  const [tournois, setTournois] = useState<TournoiSummaryDto[]>([]);
  const [jeux, setJeux] = useState<JeuDto[]>([]);
  const [nom, setNom] = useState("");
  const [jeuId, setJeuId] = useState("");
  const [nbEquipes, setNbEquipes] = useState(4);
  const [statut, setStatut] = useState(true);
  const [dateDebut, setDateDebut] = useState("");
  const [dateFin, setDateFin] = useState("");
  const [feedback, setFeedback] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadAll = async () => {
    const [t, j] = await Promise.all([
      tournoiApi.listTournaments(),
      jeuApi.listGames(),
    ]);
    setTournois(t);
    setJeux(j);
    if (!jeuId && j.length > 0) setJeuId(j[0].id);
  };

  useEffect(() => {
    void loadAll();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleCreate = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setFeedback(null);
    try {
      await tournoiApi.createTournament({
        nom,
        jeuId,
        nbEquipes: Number(nbEquipes),
        statut,
        dateDebut: dateDebut.trim() || undefined,
        dateFin: dateFin.trim() || undefined,
      });
      setNom("");
      setDateDebut("");
      setDateFin("");
      setFeedback("Tournoi créé avec succès.");
      await loadAll();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Erreur lors de la création.");
    }
  };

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
      <div className="glass-panel-strong p-8">
        <p className="text-[11px] font-semibold tracking-[0.16em] uppercase text-[#000091]">
          Administration
        </p>
        <h1 className="mt-2 text-2xl font-semibold text-[#11141A]">
          Gestion des tournois
        </h1>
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

      {/* Création de tournoi */}
      <form
        onSubmit={handleCreate}
        className="glass-panel-strong grid grid-cols-1 gap-4 p-6 md:grid-cols-3"
      >
        <div className="md:col-span-3">
          <h2 className="text-xs font-semibold tracking-widest uppercase text-[#5A6270]">
            Créer un nouveau tournoi
          </h2>
        </div>

        <input
          type="text"
          required
          value={nom}
          onChange={(e) => setNom(e.target.value)}
          placeholder="Nom du tournoi"
          className="bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
        />

        <select
          required
          value={jeuId}
          onChange={(e) => setJeuId(e.target.value)}
          className="bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
        >
          {jeux.map((j) => (
            <option key={j.id} value={j.id}>
              {j.titre}
            </option>
          ))}
        </select>

        <input
          type="number"
          min={2}
          required
          value={nbEquipes}
          onChange={(e) => setNbEquipes(Number(e.target.value))}
          placeholder="Nombre d'équipes (>= 2)"
          className="bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
        />

        <input
          type="text"
          value={dateDebut}
          onChange={(e) => setDateDebut(e.target.value)}
          placeholder="Date début (DD/MM/YYYY)"
          className="bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
        />

        <input
          type="text"
          value={dateFin}
          onChange={(e) => setDateFin(e.target.value)}
          placeholder="Date fin (DD/MM/YYYY)"
          className="bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
        />

        <div className="flex items-center justify-between gap-4 bg-[#F3F4F7] px-4 py-3">
          <label className="flex items-center gap-2 text-xs font-medium text-[#11141A]">
            <input
              type="checkbox"
              checked={statut}
              onChange={(e) => setStatut(e.target.checked)}
            />
            Tournoi actif
          </label>
          <button
            type="submit"
            className="bg-[#11141A] px-5 py-2 text-xs font-semibold tracking-wider uppercase text-white hover:bg-[#000091]"
          >
            Créer
          </button>
        </div>
      </form>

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
            {tournois.map((t, idx) => (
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
                      Gérer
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
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
