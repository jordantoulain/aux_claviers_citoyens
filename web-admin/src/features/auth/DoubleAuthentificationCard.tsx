"use client";

import { FormEvent, useState } from "react";
import { ShieldCheck, ShieldOff } from "lucide-react";
import { useAuth } from "./AuthContext";
import { totpApi } from "./totpApi";
import { TotpInitialisationDto } from "./types";

const INPUT =
  "w-full bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none";
const BUTTON =
  "bg-[#11141A] px-5 py-3 text-xs font-semibold tracking-wider uppercase text-white hover:bg-[#000091] disabled:opacity-50";

type Etape = "repos" | "motDePasse" | "scan" | "codes";

/**
 * Activation, désactivation et codes de secours de la double authentification (TOTP).
 *
 * En mode enrôlement (première connexion, TOTP obligatoire), l'activation démarre directement
 * et ne peut pas être annulée. Lorsque le TOTP est obligatoire, il ne peut pas être désactivé.
 */
export function DoubleAuthentificationCard({
  enrolement = false,
}: {
  enrolement?: boolean;
}) {
  const { user, refreshUser } = useAuth();
  const [etape, setEtape] = useState<Etape>(enrolement ? "motDePasse" : "repos");
  const [motDePasse, setMotDePasse] = useState("");
  const [code, setCode] = useState("");
  const [init, setInit] = useState<TotpInitialisationDto | null>(null);
  const [codesSecours, setCodesSecours] = useState<string[]>([]);
  const [erreur, setErreur] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [envoi, setEnvoi] = useState(false);

  if (!user) return null;
  const desactivable = !user.totpObligatoire;

  const executer = async (action: () => Promise<void>) => {
    setErreur(null);
    setMessage(null);
    setEnvoi(true);
    try {
      await action();
    } catch (err) {
      setErreur(err instanceof Error ? err.message : "Opération impossible.");
    } finally {
      setEnvoi(false);
    }
  };

  const handleInitialiser = (e: FormEvent) => {
    e.preventDefault();
    void executer(async () => {
      setInit(await totpApi.initialiser(motDePasse));
      setMotDePasse("");
      setCode("");
      setEtape("scan");
    });
  };

  const handleActiver = (e: FormEvent) => {
    e.preventDefault();
    void executer(async () => {
      const res = await totpApi.activer(code.trim());
      setCodesSecours(res.codesSecours);
      setInit(null);
      setCode("");
      setEtape("codes");
    });
  };

  const handleDesactiver = (e: FormEvent) => {
    e.preventDefault();
    void executer(async () => {
      const res = await totpApi.desactiver(motDePasse, code.trim());
      setMotDePasse("");
      setCode("");
      await refreshUser();
      setMessage(res.message);
    });
  };

  const handleRegenerer = () => {
    void executer(async () => {
      const res = await totpApi.regenererCodesSecours(code.trim());
      setCodesSecours(res.codesSecours);
      setCode("");
      setEtape("codes");
    });
  };

  const terminer = async () => {
    setCodesSecours([]);
    setEtape("repos");
    await refreshUser();
  };

  const annuler = () => {
    setEtape(enrolement ? "motDePasse" : "repos");
    setInit(null);
    setMotDePasse("");
    setCode("");
    setErreur(null);
  };

  return (
    <section className="glass-panel-strong min-w-0 space-y-4 p-5 sm:p-6 md:col-span-2">
      <div className="flex flex-wrap items-center justify-between gap-2 sm:gap-4">
        <h2 className="text-xs font-semibold tracking-widest uppercase text-[#5A6270]">
          Double authentification (TOTP)
        </h2>
        {user.totpActive ? (
          <span className="flex items-center gap-1.5 bg-[#E8F5EC] px-2.5 py-1 text-[11px] font-semibold text-[#18753C]">
            <ShieldCheck className="h-3.5 w-3.5" aria-hidden /> Activée
          </span>
        ) : (
          <span className="flex items-center gap-1.5 bg-[#F3F4F7] px-2.5 py-1 text-[11px] font-semibold text-[#5A6270]">
            <ShieldOff className="h-3.5 w-3.5" aria-hidden /> Désactivée
          </span>
        )}
      </div>

      {erreur && (
        <p className="bg-[#FFF1F2] px-4 py-2 text-xs text-[#E1000F]">{erreur}</p>
      )}
      {message && (
        <p className="bg-white px-4 py-2 text-xs text-[#000091]">{message}</p>
      )}

      {etape === "codes" && (
        <div className="space-y-3">
          <p className="text-xs text-[#11141A]">
            Conservez ces <strong>codes de secours</strong> en lieu sûr (gestionnaire
            de mots de passe, impression). Chacun permet une connexion si vous
            perdez votre téléphone. Ils ne seront plus affichés.
          </p>
          <ul className="grid grid-cols-2 gap-2 font-mono text-sm sm:grid-cols-5">
            {codesSecours.map((c) => (
              <li key={c} className="bg-[#F3F4F7] px-3 py-2 text-center">
                {c}
              </li>
            ))}
          </ul>
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => void navigator.clipboard?.writeText(codesSecours.join("\n"))}
              className="bg-[#F3F4F7] px-4 py-3 text-xs font-semibold uppercase tracking-wider text-[#11141A] hover:bg-[#ECEEF3]"
            >
              Copier
            </button>
            <button type="button" onClick={() => void terminer()} className={BUTTON}>
              J&apos;ai conservé mes codes
            </button>
          </div>
        </div>
      )}

      {etape !== "codes" && !user.totpActive && (
        <>
          <p className="text-xs text-[#5A6270]">
            {user.totpObligatoire && "La double authentification est obligatoire. "}
            Ajoute un code à usage unique, généré par une application
            d&apos;authentification (FreeOTP, Aegis, Google Authenticator,
            Microsoft Authenticator…), en plus du mot de passe.
          </p>

          {etape === "repos" && (
            <button type="button" onClick={() => setEtape("motDePasse")} className={BUTTON}>
              Activer la double authentification
            </button>
          )}

          {etape === "motDePasse" && (
            <form onSubmit={handleInitialiser} className="flex flex-wrap gap-2">
              <input
                type="password"
                required
                maxLength={128}
                autoComplete="current-password"
                value={motDePasse}
                onChange={(e) => setMotDePasse(e.target.value)}
                placeholder="Confirmez votre mot de passe"
                className={`${INPUT} min-w-0 flex-1`}
              />
              <button type="submit" disabled={envoi} className={BUTTON}>
                Continuer
              </button>
              {!enrolement && (
                <button type="button" onClick={annuler} className="min-h-11 px-3 text-xs text-[#5A6270] hover:underline">
                  Annuler
                </button>
              )}
            </form>
          )}

          {etape === "scan" && init && (
            <form onSubmit={handleActiver} className="flex flex-col gap-4 sm:flex-row">
              <img
                src={init.qrCode}
                alt="QR code à scanner avec l'application d'authentification"
                className="h-48 w-48 shrink-0 bg-white p-2"
              />
              <div className="min-w-0 flex-1 space-y-3">
                <ol className="list-decimal space-y-1 pl-4 text-xs text-[#11141A]">
                  <li>Scannez le QR code avec votre application d&apos;authentification.</li>
                  <li>
                    Ou saisissez la clé manuellement :{" "}
                    <code className="break-all bg-[#F3F4F7] px-1.5 py-0.5 font-mono">
                      {init.secret}
                    </code>
                  </li>
                  <li>Entrez le code à 6 chiffres affiché pour confirmer.</li>
                </ol>
                <input
                  type="text"
                  required
                  inputMode="numeric"
                  autoComplete="one-time-code"
                  pattern="[0-9]{6}"
                  maxLength={6}
                  value={code}
                  onChange={(e) => setCode(e.target.value)}
                  placeholder="123456"
                  aria-label="Code de vérification"
                  className={`${INPUT} tracking-[0.3em]`}
                />
                <div className="flex flex-wrap gap-2">
                  <button type="submit" disabled={envoi} className={BUTTON}>
                    Activer
                  </button>
                  <button type="button" onClick={annuler} className="min-h-11 px-3 text-xs text-[#5A6270] hover:underline">
                    {enrolement ? "Recommencer" : "Annuler"}
                  </button>
                </div>
              </div>
            </form>
          )}
        </>
      )}

      {etape !== "codes" && user.totpActive && (
        <form
          onSubmit={(e) => {
            if (desactivable) {
              handleDesactiver(e);
            } else {
              e.preventDefault();
            }
          }}
          className="space-y-3"
        >
          <p className="text-xs text-[#5A6270]">
            {desactivable
              ? "Un code est demandé à chaque connexion. Pour désactiver la double authentification ou générer de nouveaux codes de secours, saisissez le code actuel de votre application."
              : "Un code est demandé à chaque connexion. La double authentification est obligatoire pour tous les comptes : elle ne peut pas être désactivée. Pour générer de nouveaux codes de secours, saisissez le code actuel de votre application."}
          </p>
          <div className="flex flex-wrap gap-2">
            <input
              type="text"
              required
              autoComplete="one-time-code"
              maxLength={11}
              value={code}
              onChange={(e) => setCode(e.target.value)}
              placeholder="Code (6 chiffres) ou code de secours"
              aria-label="Code de vérification"
              className={`${INPUT} min-w-0 flex-1`}
            />
            {desactivable && (
              <input
                type="password"
                maxLength={128}
                autoComplete="current-password"
                value={motDePasse}
                onChange={(e) => setMotDePasse(e.target.value)}
                placeholder="Mot de passe (pour désactiver)"
                className={`${INPUT} min-w-0 flex-1`}
              />
            )}
          </div>
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              disabled={envoi || code.trim().length !== 6}
              onClick={handleRegenerer}
              className="bg-[#F3F4F7] px-5 py-3 text-xs font-semibold uppercase tracking-wider text-[#11141A] hover:bg-[#ECEEF3] disabled:opacity-50"
            >
              Nouveaux codes de secours
            </button>
            {desactivable && (
              <button
                type="submit"
                disabled={envoi || motDePasse.length === 0}
                className="bg-[#E1000F] px-5 py-3 text-xs font-semibold uppercase tracking-wider text-white hover:opacity-90 disabled:opacity-50"
              >
                Désactiver
              </button>
            )}
          </div>
        </form>
      )}
    </section>
  );
}
