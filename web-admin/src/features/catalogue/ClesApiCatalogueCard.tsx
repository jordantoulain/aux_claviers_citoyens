"use client";

import { FormEvent, useEffect, useState } from "react";
import { KeyRound } from "lucide-react";
import { catalogueApi } from "./catalogueApi";
import {
  CleApiChampDto,
  CleApiSourceDto,
  ClesApiCatalogueDto,
  SourceCatalogue,
} from "./types";

const INPUT =
  "w-full bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none disabled:opacity-50";
const BUTTON =
  "bg-[#11141A] px-5 py-3 text-xs font-semibold tracking-wider uppercase text-white hover:bg-[#000091] disabled:opacity-50";
const BUTTON_SECONDAIRE =
  "border border-[#11141A] px-5 py-3 text-xs font-semibold tracking-wider uppercase text-[#11141A] hover:border-[#E1000F] hover:text-[#E1000F] disabled:opacity-50";

function statut(champ: CleApiChampDto): string {
  if (!champ.configure) return "Non renseignée";
  const origine =
    champ.origine === "ADMINISTRATION"
      ? "saisie dans l'administration"
      : "variable d'environnement du serveur";
  return `Configurée (${origine})${champ.apercu ? ` · ${champ.apercu}` : ""}`;
}

const cleChamp = (source: SourceCatalogue, champ: string) => `${source}.${champ}`;

interface Props {
  /** Appelé après chaque modification, pour rafraîchir la disponibilité des sources. */
  onChange?: () => void;
}

/**
 * Saisie des clés API des bases de données de jeux (RAWG, IGDB). Les clés sont chiffrées
 * côté serveur et ne sont jamais renvoyées : seul un aperçu masqué est affiché.
 */
export function ClesApiCatalogueCard({ onChange }: Props) {
  const [etat, setEtat] = useState<ClesApiCatalogueDto | null>(null);
  const [valeurs, setValeurs] = useState<Record<string, string>>({});
  const [erreur, setErreur] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [envoi, setEnvoi] = useState<SourceCatalogue | null>(null);

  useEffect(() => {
    catalogueApi
      .cles()
      .then(setEtat)
      .catch((err) =>
        setErreur(
          err instanceof Error ? err.message : "Chargement des clés impossible."
        )
      );
  }, []);

  const executer = async (
    source: CleApiSourceDto,
    action: () => Promise<ClesApiCatalogueDto>,
    succes: string
  ) => {
    setErreur(null);
    setMessage(null);
    setEnvoi(source.source);
    try {
      setEtat(await action());
      setValeurs((v) => {
        const suivant = { ...v };
        source.champs.forEach((c) => delete suivant[cleChamp(source.source, c.champ)]);
        return suivant;
      });
      setMessage(succes);
      onChange?.();
    } catch (err) {
      setErreur(err instanceof Error ? err.message : "Opération impossible.");
    } finally {
      setEnvoi(null);
    }
  };

  const handleEnregistrer = (e: FormEvent, source: CleApiSourceDto) => {
    e.preventDefault();
    const saisies: Record<string, string> = {};
    source.champs.forEach((c) => {
      const valeur = (valeurs[cleChamp(source.source, c.champ)] ?? "").trim();
      if (valeur) saisies[c.champ] = valeur;
    });
    void executer(
      source,
      () => catalogueApi.enregistrerCles(source.source, saisies),
      `Clés ${source.libelle} enregistrées.`
    );
  };

  const handleSupprimer = (source: CleApiSourceDto) => {
    if (
      !window.confirm(
        `Supprimer les clés ${source.libelle} saisies dans l'administration ?`
      )
    )
      return;
    void executer(
      source,
      () => catalogueApi.supprimerCles(source.source),
      `Clés ${source.libelle} supprimées.`
    );
  };

  return (
    <section className="glass-panel-strong min-w-0 space-y-4 p-5 sm:p-6 md:col-span-2">
      <h2 className="flex items-center gap-2 text-xs font-semibold tracking-widest uppercase text-[#5A6270]">
        <KeyRound className="h-4 w-4" aria-hidden />
        Clés API des bases de données de jeux
      </h2>
      <p className="text-xs text-[#5A6270]">
        Steam et FreeToGame ne nécessitent pas de clé. Les clés saisies ici sont
        chiffrées sur le serveur, ne sont jamais réaffichées et remplacent les
        variables d&apos;environnement. Laissez un champ vide pour conserver la
        valeur actuelle.
      </p>

      {etat && !etat.saisiePossible && (
        <p className="bg-[#FFF1F2] px-4 py-2 text-xs text-[#E1000F]">
          Saisie indisponible : la variable APP_ENCRYPTION_KEY n&apos;est pas
          configurée sur le serveur.
        </p>
      )}
      {erreur && (
        <p className="bg-[#FFF1F2] px-4 py-2 text-xs text-[#E1000F]">{erreur}</p>
      )}
      {message && (
        <p className="bg-white px-4 py-2 text-xs text-[#000091]">{message}</p>
      )}
      {!etat && !erreur && <p className="text-xs text-[#5A6270]">Chargement…</p>}

      <div className="grid gap-4 md:grid-cols-2">
        {etat?.sources.map((source) => {
          const saisieAdmin = source.champs.some(
            (c) => c.origine === "ADMINISTRATION"
          );
          const rienSaisi = source.champs.every(
            (c) => !(valeurs[cleChamp(source.source, c.champ)] ?? "").trim()
          );
          return (
            <form
              key={source.source}
              onSubmit={(e) => handleEnregistrer(e, source)}
              className="space-y-3 bg-white/60 p-4"
            >
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h3 className="text-sm font-semibold text-[#11141A]">
                  {source.libelle}
                </h3>
                <span
                  className={`text-[10px] font-semibold tracking-wider uppercase ${
                    source.disponible ? "text-[#18753C]" : "text-[#E1000F]"
                  }`}
                >
                  {source.disponible ? "Disponible" : "Clé manquante"}
                </span>
              </div>
              {source.champs.map((champ) => {
                const id = `cle-${source.source}-${champ.champ}`;
                const cle = cleChamp(source.source, champ.champ);
                return (
                  <div key={champ.champ} className="space-y-1">
                    <label
                      htmlFor={id}
                      className="block text-xs font-medium text-[#11141A]"
                    >
                      {champ.libelle}
                    </label>
                    <input
                      id={id}
                      type="password"
                      autoComplete="off"
                      spellCheck={false}
                      maxLength={500}
                      disabled={!etat.saisiePossible}
                      placeholder={
                        champ.configure ? "Nouvelle valeur (facultatif)" : ""
                      }
                      value={valeurs[cle] ?? ""}
                      onChange={(e) =>
                        setValeurs((v) => ({ ...v, [cle]: e.target.value }))
                      }
                      className={INPUT}
                    />
                    <p className="text-[11px] text-[#5A6270]">{statut(champ)}</p>
                  </div>
                );
              })}
              <div className="flex flex-wrap gap-2">
                <button
                  type="submit"
                  disabled={!etat.saisiePossible || rienSaisi || envoi !== null}
                  className={BUTTON}
                >
                  Enregistrer
                </button>
                {saisieAdmin && (
                  <button
                    type="button"
                    onClick={() => handleSupprimer(source)}
                    disabled={envoi !== null}
                    className={BUTTON_SECONDAIRE}
                  >
                    Supprimer
                  </button>
                )}
              </div>
            </form>
          );
        })}
      </div>
    </section>
  );
}
