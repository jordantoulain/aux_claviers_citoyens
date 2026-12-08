"use client";

import { FormEvent, useEffect, useState } from "react";
import { Pencil, Trash2 } from "lucide-react";
import { joueurApi } from "@/features/joueur/joueurApi";
import { JoueurDto } from "@/features/joueur/types";

export default function AdminJoueursPage() {
  const [joueurs, setJoueurs] = useState<JoueurDto[]>([]);
  const [tagname, setTagname] = useState("");
  const [urlAvatar, setUrlAvatar] = useState("");
  const [editingId, setEditingId] = useState<string | null>(null);
  const [editTagname, setEditTagname] = useState("");
  const [editAvatar, setEditAvatar] = useState("");
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadPlayers = async () => {
    setJoueurs(await joueurApi.listPlayers());
  };

  useEffect(() => {
    void loadPlayers();
  }, []);

  const handleCreate = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setMessage(null);
    try {
      await joueurApi.createPlayer({
        tagname,
        urlAvatar: urlAvatar.trim() || undefined,
      });
      setTagname("");
      setUrlAvatar("");
      setMessage("Joueur créé.");
      await loadPlayers();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Création impossible.");
    }
  };

  const handleSaveEdit = async (joueurId: string) => {
    setError(null);
    setMessage(null);
    try {
      await joueurApi.updatePlayer(joueurId, {
        tagname: editTagname,
        urlAvatar: editAvatar,
      });
      setEditingId(null);
      setMessage("Joueur mis à jour.");
      await loadPlayers();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Modification impossible.");
    }
  };

  const handleDelete = async (joueurId: string) => {
    setError(null);
    setMessage(null);
    try {
      await joueurApi.deletePlayer(joueurId);
      setMessage("Joueur supprimé.");
      await loadPlayers();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Suppression impossible.");
    }
  };

  return (
    <div className="space-y-6 sm:space-y-8">
      <div className="glass-panel-strong p-5 sm:p-8">
        <p className="text-[11px] font-semibold tracking-[0.16em] uppercase text-[#000091]">
          Athlètes
        </p>
        <h1 className="mt-2 text-2xl font-semibold text-[#11141A]">
          Gestion des joueurs
        </h1>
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

      <form
        onSubmit={handleCreate}
        className="glass-panel-strong grid grid-cols-1 gap-3 p-5 sm:gap-4 sm:p-6 md:grid-cols-3"
      >
        <input
          type="text"
          required
          value={tagname}
          onChange={(e) => setTagname(e.target.value)}
          placeholder="Tagname du joueur"
          className="bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
        />
        <input
          type="text"
          value={urlAvatar}
          onChange={(e) => setUrlAvatar(e.target.value)}
          placeholder="URL avatar (vide = générée par seed)"
          className="bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
        />
        <button
          type="submit"
          className="bg-[#11141A] px-5 py-3 text-xs font-semibold tracking-wider uppercase text-white hover:bg-[#000091]"
        >
          Ajouter le joueur
        </button>
      </form>

      <div className="grid grid-cols-1 gap-3 md:grid-cols-2 lg:grid-cols-3">
        {joueurs.map((j) => (
          <div key={j.id} className="glass-panel-strong min-w-0 space-y-3 p-4 sm:p-5">
            {editingId === j.id ? (
              <div className="space-y-2">
                <input
                  type="text"
                  value={editTagname}
                  onChange={(e) => setEditTagname(e.target.value)}
                  className="w-full bg-[#F3F4F7] px-3 py-2 text-sm text-[#11141A] focus:outline-none"
                />
                <input
                  type="text"
                  value={editAvatar}
                  onChange={(e) => setEditAvatar(e.target.value)}
                  placeholder="URL avatar"
                  className="w-full bg-[#F3F4F7] px-3 py-2 text-xs text-[#11141A] focus:outline-none"
                />
                <div className="flex gap-2">
                  <button
                    type="button"
                    onClick={() => void handleSaveEdit(j.id)}
                    className="bg-[#000091] px-3 py-1.5 text-xs font-semibold uppercase text-white"
                  >
                    Valider
                  </button>
                  <button
                    type="button"
                    onClick={() => setEditingId(null)}
                    className="bg-[#ECEEF3] px-3 py-1.5 text-xs font-medium text-[#11141A]"
                  >
                    Annuler
                  </button>
                </div>
              </div>
            ) : (
              <div className="flex items-center justify-between gap-3">
                <div className="flex min-w-0 items-center gap-3">
                  {j.urlAvatar ? (
                    <img
                      src={j.urlAvatar}
                      alt={j.tagname}
                      className="h-10 w-10 shrink-0 bg-[#F3F4F7] object-cover"
                    />
                  ) : (
                    <div className="flex h-10 w-10 shrink-0 items-center justify-center bg-[#ECEEF3] text-xs font-semibold">
                      {j.tagname.slice(0, 2).toUpperCase()}
                    </div>
                  )}
                  <div className="min-w-0">
                    <p className="truncate text-sm font-semibold text-[#11141A]">
                      {j.tagname}
                    </p>
                    <p className="text-[11px] text-[#737B89]">
                      {j.id.slice(0, 8)}
                    </p>
                  </div>
                </div>
                <div className="flex shrink-0 gap-1.5">
                  <button
                    type="button"
                    onClick={() => {
                      setEditingId(j.id);
                      setEditTagname(j.tagname);
                      setEditAvatar(j.urlAvatar ?? "");
                    }}
                    className="flex items-center justify-center bg-[#F2F4F8] p-2 text-[#11141A] hover:bg-white"
                    aria-label="Modifier le joueur"
                  >
                    <Pencil className="h-3.5 w-3.5" />
                  </button>
                  <button
                    type="button"
                    onClick={() => void handleDelete(j.id)}
                    className="flex items-center justify-center bg-[#F2F4F8] p-2 text-[#E1000F] hover:bg-[#E1000F] hover:text-white"
                    aria-label="Supprimer le joueur"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}
