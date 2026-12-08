"use client";

import { FormEvent, useEffect, useState } from "react";
import { Trash2 } from "lucide-react";
import { CustomSelect } from "@/components/CustomSelect";
import { jeuApi } from "@/features/jeu/jeuApi";
import { EvenementDto, JeuDto } from "@/features/jeu/types";
import { RechercheJeuCatalogue } from "@/features/catalogue/RechercheJeuCatalogue";
import { JeuCatalogueDetailDto } from "@/features/catalogue/types";

export default function AdminJeuxPage() {
  const [jeux, setJeux] = useState<JeuDto[]>([]);
  const [evenements, setEvenements] = useState<EvenementDto[]>([]);
  const [titre, setTitre] = useState("");
  const [urlImage, setUrlImage] = useState("");
  const [urlBanniere, setUrlBanniere] = useState("");
  const [libelle, setLibelle] = useState("");
  const [baremeInputs, setBaremeInputs] = useState<
    Record<string, { evenementId: string; points: number }>
  >({});
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadAll = async () => {
    const [j, e] = await Promise.all([
      jeuApi.listGames(),
      jeuApi.listEvenements(),
    ]);
    setJeux(j);
    setEvenements(e);
  };

  useEffect(() => {
    void loadAll();
  }, []);

  const handleCreateGame = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setMessage(null);
    try {
      await jeuApi.createGame({ titre, urlImage, urlBanniere });
      setTitre("");
      setUrlImage("");
      setUrlBanniere("");
      setMessage("Jeu ajouté.");
      await loadAll();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Erreur création jeu.");
    }
  };

  const handleSelectCatalogue = (jeu: JeuCatalogueDetailDto) => {
    setTitre(jeu.titre);
    setUrlImage(jeu.urlImage ?? "");
    setUrlBanniere(jeu.urlBanniere ?? "");
    setError(null);
    setMessage(`« ${jeu.titre} » importé depuis le catalogue : vérifiez puis créez le jeu.`);
  };

  const handleDeleteGame = async (jeuId: string) => {
    setError(null);
    setMessage(null);
    try {
      await jeuApi.deleteGame(jeuId);
      setMessage("Jeu supprimé.");
      await loadAll();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Suppression impossible.");
    }
  };

  const handleCreateEvent = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setMessage(null);
    try {
      await jeuApi.createEvenement({ libelle });
      setLibelle("");
      setMessage("Évènement créé.");
      await loadAll();
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Erreur création évènement."
      );
    }
  };

  const handleDeleteEvent = async (evenementId: string) => {
    setError(null);
    try {
      await jeuApi.deleteEvenement(evenementId);
      await loadAll();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Suppression impossible.");
    }
  };

  const handleUpsertBareme = async (jeuId: string) => {
    const entry = baremeInputs[jeuId] ?? {
      evenementId: evenements[0]?.id ?? "",
      points: 3,
    };
    if (!entry.evenementId) return;
    setError(null);
    try {
      await jeuApi.upsertBareme(jeuId, entry.evenementId, Number(entry.points));
      setMessage("Barème mis à jour.");
      await loadAll();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Mise à jour impossible.");
    }
  };

  const handleDeleteBareme = async (jeuId: string, evenementId: string) => {
    setError(null);
    try {
      await jeuApi.deleteBareme(jeuId, evenementId);
      await loadAll();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Suppression impossible.");
    }
  };

  return (
    <div className="space-y-6 sm:space-y-8">
      <div className="glass-panel-strong p-5 sm:p-8">
        <p className="text-[11px] font-semibold tracking-[0.16em] uppercase text-[#000091]">
          Disciplines &amp; Règles
        </p>
        <h1 className="mt-2 text-2xl font-semibold text-[#11141A]">
          Jeux, évènements et barèmes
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

      {/* Formulaires Jeux + Évènements */}
      <div className="grid grid-cols-1 gap-4 sm:gap-6 lg:grid-cols-2">
        <form
          onSubmit={handleCreateGame}
          className="glass-panel-strong min-w-0 space-y-4 p-5 sm:p-6"
        >
          <h2 className="text-xs font-semibold tracking-widest uppercase text-[#5A6270]">
            Ajouter un jeu
          </h2>
          <RechercheJeuCatalogue onSelect={handleSelectCatalogue} />
          <input
            type="text"
            required
            value={titre}
            onChange={(e) => setTitre(e.target.value)}
            placeholder="Titre du jeu (ex. Counter-Strike 2)"
            className="w-full bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
          />
          <input
            type="url"
            required
            value={urlImage}
            onChange={(e) => setUrlImage(e.target.value)}
            placeholder="URL de l'image"
            className="w-full bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
          />
          <input
            type="url"
            value={urlBanniere}
            onChange={(e) => setUrlBanniere(e.target.value)}
            placeholder="URL de la bannière (optionnel)"
            className="w-full bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
          />
          {(urlImage || urlBanniere) && (
            <div className="flex gap-3">
              {urlImage && (
                <img
                  src={urlImage}
                  alt="Aperçu de l'image"
                  className="h-20 w-28 shrink-0 bg-[#ECEEF3] object-cover sm:w-36"
                />
              )}
              {urlBanniere && (
                <img
                  src={urlBanniere}
                  alt="Aperçu de la bannière"
                  className="h-20 min-w-0 flex-1 bg-[#ECEEF3] object-cover"
                />
              )}
            </div>
          )}
          <button
            type="submit"
            className="bg-[#11141A] px-5 py-3 text-xs font-semibold tracking-wider uppercase text-white hover:bg-[#000091]"
          >
            Créer le jeu
          </button>
        </form>

        <div className="glass-panel-strong min-w-0 space-y-4 p-5 sm:p-6">
          <h2 className="text-xs font-semibold tracking-widest uppercase text-[#5A6270]">
            Catalogue des évènements
          </h2>
          <form onSubmit={handleCreateEvent} className="flex gap-2">
            <input
              type="text"
              required
              value={libelle}
              onChange={(e) => setLibelle(e.target.value)}
              placeholder="Nouvel évènement (ex. Pentakill)"
              className="min-w-0 flex-1 bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
            />
            <button
              type="submit"
              className="bg-[#11141A] px-5 py-3 text-xs font-semibold tracking-wider uppercase text-white hover:bg-[#000091]"
            >
              Ajouter
            </button>
          </form>

          <div className="flex flex-wrap gap-2 pt-2">
            {evenements.map((ev) => (
              <div
                key={ev.id}
                className="flex items-center gap-2 bg-[#F3F4F7] px-3 py-2 text-xs text-[#11141A]"
              >
                <span>{ev.libelle}</span>
                <button
                  type="button"
                  onClick={() => void handleDeleteEvent(ev.id)}
                  className="flex items-center justify-center text-[#E1000F] hover:opacity-75"
                  aria-label="Supprimer l'évènement"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Liste des jeux et configuration des barèmes */}
      <div className="grid grid-cols-1 gap-4 sm:gap-6 md:grid-cols-2">
        {jeux.map((jeu) => {
          const input = baremeInputs[jeu.id] ?? {
            evenementId: evenements[0]?.id ?? "",
            points: 3,
          };

          return (
            <article
              key={jeu.id}
              className="glass-panel-strong flex min-w-0 flex-col overflow-hidden"
            >
              {jeu.urlImage ? (
                <div className="relative h-36 w-full overflow-hidden bg-[#11141A]">
                  <img
                    src={jeu.urlImage}
                    alt={jeu.titre}
                    className="h-full w-full object-cover"
                  />
                  <div
                    aria-hidden="true"
                    className="absolute inset-0 bg-gradient-to-t from-[#11141A]/80 via-[#11141A]/20 to-transparent"
                  />
                  <h3 className="absolute bottom-3.5 left-5 right-14 truncate text-lg font-semibold text-white">
                    {jeu.titre}
                  </h3>
                  <button
                    type="button"
                    onClick={() => void handleDeleteGame(jeu.id)}
                    className="absolute right-3 top-3 flex items-center justify-center bg-white/90 p-2 text-[#E1000F] hover:bg-[#E1000F] hover:text-white"
                    aria-label="Supprimer le jeu"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              ) : (
                <div className="flex items-center justify-between gap-3 bg-[#11141A] px-5 py-4 sm:px-6">
                  <h3 className="min-w-0 break-words text-lg font-semibold text-white">
                    {jeu.titre}
                  </h3>
                  <button
                    type="button"
                    onClick={() => void handleDeleteGame(jeu.id)}
                    className="flex shrink-0 items-center justify-center bg-white/90 p-2 text-[#E1000F] hover:bg-[#E1000F] hover:text-white"
                    aria-label="Supprimer le jeu"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              )}

              <div className="flex flex-1 flex-col justify-between space-y-5 p-5 sm:p-6">
              <div className="space-y-2">
                <p className="text-[10px] font-semibold tracking-widest uppercase text-[#5A6270]">
                  Barème configuré
                </p>
                {jeu.baremes.map((b) => (
                  <div
                    key={b.evenementId}
                    className="flex items-center justify-between gap-3 bg-[#F3F4F7] px-3.5 py-2 text-xs"
                  >
                    <span className="min-w-0 break-words">{b.libelle}</span>
                    <div className="flex items-center gap-3">
                      <span className="font-semibold text-[#000091]">
                        {b.points} pts
                      </span>
                      <button
                        type="button"
                        onClick={() =>
                          void handleDeleteBareme(jeu.id, b.evenementId)
                        }
                        className="flex items-center justify-center text-[#E1000F]"
                        aria-label="Supprimer la règle de barème"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>

              {evenements.length > 0 && (
                <div className="flex flex-wrap items-center gap-2 bg-[#F6F7FA] p-3">
                  <CustomSelect
                    size="sm"
                    variant="white"
                    className="w-full min-w-0 sm:w-auto sm:min-w-44 sm:flex-1"
                    value={input.evenementId}
                    onChange={(val) =>
                      setBaremeInputs((prev) => ({
                        ...prev,
                        [jeu.id]: { ...input, evenementId: val },
                      }))
                    }
                    options={evenements.map((ev) => ({
                      value: ev.id,
                      label: ev.libelle,
                    }))}
                  />
                  <input
                    type="number"
                    value={input.points}
                    onChange={(e) =>
                      setBaremeInputs((prev) => ({
                        ...prev,
                        [jeu.id]: {
                          ...input,
                          points: Number(e.target.value),
                        },
                      }))
                    }
                    className="w-20 flex-1 bg-white px-3 py-2 text-xs sm:flex-none text-[#11141A] focus:outline-none"
                  />
                  <button
                    type="button"
                    onClick={() => void handleUpsertBareme(jeu.id)}
                    className="bg-[#11141A] px-4 py-2 text-[11px] font-semibold uppercase tracking-wider text-white hover:bg-[#000091]"
                  >
                    Appliquer
                  </button>
                </div>
              )}
              </div>
            </article>
          );
        })}
      </div>
    </div>
  );
}
