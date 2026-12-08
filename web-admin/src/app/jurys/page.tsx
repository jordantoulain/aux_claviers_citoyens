"use client";

import { FormEvent, useCallback, useEffect, useState } from "react";
import { ShieldCheck, ShieldOff, Trash2, X } from "lucide-react";
import { CustomCheckbox } from "@/components/CustomCheckbox";
import { CustomSelect } from "@/components/CustomSelect";
import { PasswordRules } from "@/features/auth/PasswordRules";
import {
  PASSWORD_MAX_LENGTH,
  PASSWORD_MIN_LENGTH,
} from "@/features/auth/passwordPolicy";
import { juryApi } from "@/features/jury/juryApi";
import { JuryDto } from "@/features/jury/types";
import { tournoiApi } from "@/features/tournoi/tournoiApi";
import { TournoiSummaryDto } from "@/features/tournoi/types";

const INPUT =
  "w-full min-h-11 bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none";

/**
 * Gestion des comptes jury (administrateurs) : création, attribution et retrait des tournois.
 */
export default function JurysPage() {
  const [jurys, setJurys] = useState<JuryDto[]>([]);
  const [tournois, setTournois] = useState<TournoiSummaryDto[]>([]);
  const [chargement, setChargement] = useState(true);
  const [email, setEmail] = useState("");
  const [nom, setNom] = useState("");
  const [motDePasse, setMotDePasse] = useState("");
  const [tournoiIds, setTournoiIds] = useState<string[]>([]);
  const [choixTournoi, setChoixTournoi] = useState<Record<string, string>>({});
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const charger = useCallback(async () => {
    const [j, t] = await Promise.all([juryApi.lister(), tournoiApi.listTournaments()]);
    setJurys(j);
    setTournois(t);
  }, []);

  useEffect(() => {
    charger()
      .catch((err) =>
        setError(err instanceof Error ? err.message : "Chargement impossible.")
      )
      .finally(() => setChargement(false));
  }, [charger]);

  const executer = async (action: () => Promise<string>) => {
    setError(null);
    setMessage(null);
    try {
      const succes = await action();
      await charger();
      setMessage(succes);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Opération impossible.");
    }
  };

  const handleCreer = (e: FormEvent) => {
    e.preventDefault();
    void executer(async () => {
      await juryApi.creer({
        email: email.trim(),
        motDePasse,
        nom: nom.trim() || undefined,
        tournoiIds,
      });
      setEmail("");
      setNom("");
      setMotDePasse("");
      setTournoiIds([]);
      return "Compte jury créé. Il configurera sa double authentification à sa première connexion.";
    });
  };

  const basculerTournoi = (id: string, coche: boolean) =>
    setTournoiIds((prev) => (coche ? [...prev, id] : prev.filter((t) => t !== id)));

  const handleAttribuer = (jury: JuryDto, disponibles: TournoiSummaryDto[]) => {
    const choisi = disponibles.some((t) => t.id === choixTournoi[jury.id])
      ? choixTournoi[jury.id]
      : disponibles[0]?.id;
    if (!choisi) return;
    void executer(async () => {
      await juryApi.attribuerTournoi(jury.id, choisi);
      return "Tournoi attribué au jury.";
    });
  };

  const handleRetirer = (jury: JuryDto, tournoiId: string) =>
    void executer(async () => {
      await juryApi.retirerTournoi(jury.id, tournoiId);
      return "Tournoi retiré au jury.";
    });

  const handleSupprimer = (jury: JuryDto) => {
    if (!window.confirm(`Supprimer définitivement le compte jury ${jury.email} ?`)) return;
    void executer(async () => {
      const res = await juryApi.supprimer(jury.id);
      return res.message;
    });
  };

  return (
    <div className="space-y-6 sm:space-y-8">
      <div className="glass-panel-strong p-5 sm:p-8">
        <p className="text-[11px] font-semibold tracking-[0.16em] uppercase text-[#000091]">
          Comptes
        </p>
        <h1 className="mt-2 text-2xl font-semibold text-[#11141A]">
          Gestion des jurys
        </h1>
        <p className="mt-1 text-sm text-[#5A6270]">
          Un jury inscrit les équipes et y affecte les joueurs, uniquement sur
          les tournois que vous lui attribuez. À sa première connexion, il doit
          configurer la double authentification.
        </p>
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
        onSubmit={handleCreer}
        className="glass-panel-strong grid grid-cols-1 gap-3 p-5 sm:gap-4 sm:p-6 md:grid-cols-2"
      >
        <h2 className="text-xs font-semibold tracking-widest uppercase text-[#5A6270] md:col-span-2">
          Créer un compte jury
        </h2>
        <input
          type="email"
          required
          maxLength={255}
          autoComplete="off"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          placeholder="Adresse e-mail"
          aria-label="Adresse e-mail du jury"
          className={INPUT}
        />
        <input
          type="text"
          maxLength={120}
          value={nom}
          onChange={(e) => setNom(e.target.value)}
          placeholder="Nom d'affichage (facultatif)"
          aria-label="Nom d'affichage du jury"
          className={INPUT}
        />
        <div className="space-y-3 md:col-span-2">
          <input
            type="password"
            required
            minLength={PASSWORD_MIN_LENGTH}
            maxLength={PASSWORD_MAX_LENGTH}
            autoComplete="new-password"
            value={motDePasse}
            onChange={(e) => setMotDePasse(e.target.value)}
            placeholder="Mot de passe initial"
            aria-label="Mot de passe initial du jury"
            className={INPUT}
          />
          <PasswordRules password={motDePasse} />
        </div>

        <fieldset className="space-y-2 md:col-span-2">
          <legend className="pb-2 text-xs font-semibold tracking-widest uppercase text-[#5A6270]">
            Tournois attribués
          </legend>
          {tournois.length === 0 ? (
            <p className="text-xs text-[#5A6270]">
              Aucun tournoi pour le moment : vous pourrez en attribuer plus tard.
            </p>
          ) : (
            <div className="grid grid-cols-1 gap-1.5 sm:grid-cols-2 lg:grid-cols-3">
              {tournois.map((t) => (
                <CustomCheckbox
                  key={t.id}
                  checked={tournoiIds.includes(t.id)}
                  onChange={(coche) => basculerTournoi(t.id, coche)}
                  label={`${t.nom} (${t.jeu.titre})`}
                  className="min-h-11 w-full"
                />
              ))}
            </div>
          )}
        </fieldset>

        <button
          type="submit"
          className="min-h-11 bg-[#11141A] px-5 py-3 text-xs font-semibold tracking-wider uppercase text-white hover:bg-[#000091] md:col-span-2 md:justify-self-start"
        >
          Créer le compte jury
        </button>
      </form>

      <section className="space-y-3">
        <h2 className="text-xs font-semibold tracking-widest uppercase text-[#5A6270]">
          Jurys ({jurys.length})
        </h2>

        {!chargement && jurys.length === 0 && (
          <p className="glass-panel-strong p-5 text-sm text-[#5A6270]">
            Aucun compte jury pour le moment.
          </p>
        )}

        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          {jurys.map((jury) => {
            const attribues = new Set(jury.tournois.map((t) => t.id));
            const disponibles = tournois.filter((t) => !attribues.has(t.id));
            return (
              <article
                key={jury.id}
                className="glass-panel-strong min-w-0 space-y-4 p-4 sm:p-6"
              >
                <div className="flex items-start justify-between gap-3">
                  <div className="min-w-0">
                    <p className="break-words text-sm font-semibold text-[#11141A]">
                      {jury.nom || jury.email}
                    </p>
                    {jury.nom && (
                      <p className="break-all text-xs text-[#5A6270]">{jury.email}</p>
                    )}
                    {jury.totpActive ? (
                      <span className="mt-2 inline-flex items-center gap-1.5 bg-[#E8F5EC] px-2.5 py-1 text-[11px] font-semibold text-[#18753C]">
                        <ShieldCheck className="h-3.5 w-3.5" aria-hidden />
                        Double authentification configurée
                      </span>
                    ) : (
                      <span className="mt-2 inline-flex items-center gap-1.5 bg-[#F3F4F7] px-2.5 py-1 text-[11px] font-semibold text-[#5A6270]">
                        <ShieldOff className="h-3.5 w-3.5" aria-hidden />
                        Première connexion en attente
                      </span>
                    )}
                  </div>
                  <button
                    type="button"
                    onClick={() => handleSupprimer(jury)}
                    className="flex h-11 w-11 shrink-0 items-center justify-center bg-white text-[#E1000F] hover:bg-[#E1000F] hover:text-white"
                    aria-label={`Supprimer le compte jury ${jury.email}`}
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>

                <div className="space-y-2">
                  <p className="text-[11px] font-semibold tracking-widest uppercase text-[#5A6270]">
                    Tournois attribués
                  </p>
                  {jury.tournois.length === 0 ? (
                    <p className="text-xs text-[#5A6270]">Aucun tournoi attribué.</p>
                  ) : (
                    <ul className="flex flex-wrap gap-1.5">
                      {jury.tournois.map((t) => (
                        <li
                          key={t.id}
                          className="inline-flex min-w-0 items-center bg-white pl-3 text-xs text-[#11141A]"
                        >
                          <span className="break-words">{t.nom}</span>
                          <button
                            type="button"
                            onClick={() => handleRetirer(jury, t.id)}
                            className="flex h-11 w-11 shrink-0 items-center justify-center text-[#E1000F] hover:bg-[#FFF1F2]"
                            aria-label={`Retirer le tournoi ${t.nom} au jury`}
                          >
                            <X className="h-4 w-4" />
                          </button>
                        </li>
                      ))}
                    </ul>
                  )}
                </div>

                {disponibles.length > 0 && (
                  <div className="flex flex-col gap-2 sm:flex-row">
                    <CustomSelect
                      variant="muted"
                      className="w-full min-w-0 sm:flex-1"
                      ariaLabel="Tournoi à attribuer"
                      value={
                        disponibles.some((t) => t.id === choixTournoi[jury.id])
                          ? choixTournoi[jury.id]
                          : disponibles[0].id
                      }
                      onChange={(val) =>
                        setChoixTournoi((prev) => ({ ...prev, [jury.id]: val }))
                      }
                      options={disponibles.map((t) => ({
                        value: t.id,
                        label: `${t.nom} (${t.jeu.titre})`,
                      }))}
                    />
                    <button
                      type="button"
                      onClick={() => handleAttribuer(jury, disponibles)}
                      className="min-h-11 shrink-0 bg-[#000091] px-4 text-[11px] font-semibold uppercase tracking-wider text-white hover:bg-[#11141A]"
                    >
                      Attribuer
                    </button>
                  </div>
                )}
              </article>
            );
          })}
        </div>
      </section>
    </div>
  );
}
