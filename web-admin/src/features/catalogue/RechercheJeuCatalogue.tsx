"use client";

import Link from "next/link";
import { useEffect, useRef, useState } from "react";
import { ArrowLeftRight, Loader2, Search } from "lucide-react";
import { useAuth } from "@/features/auth/AuthContext";
import { catalogueApi } from "./catalogueApi";
import {
  JeuCatalogueDetailDto,
  JeuCatalogueResultatDto,
  SourceCatalogue,
  SourceCatalogueDto,
} from "./types";

const DELAI_SAISIE_MS = 400;
const LONGUEUR_MIN = 2;

/**
 * Steam et FreeToGame ont des catalogues complémentaires (Valorant ou League of Legends
 * ne sont pas sur Steam) : chacune sert de source de repli à l'autre.
 */
const SOURCE_ALTERNATIVE: Partial<Record<SourceCatalogue, SourceCatalogue>> = {
  STEAM: "FREETOGAME",
  FREETOGAME: "STEAM",
};

interface Props {
  onSelect: (jeu: JeuCatalogueDetailDto) => void;
}

/**
 * Barre de recherche interrogeant l'API publique de jeux vidéo choisie
 * dans le profil de l'administrateur (Steam, FreeToGame, RAWG ou IGDB).
 * Avec Steam ou FreeToGame, l'autre source est proposée (bouton « Voir sur … ») et
 * interrogée automatiquement si la première ne trouve aucun jeu.
 */
export function RechercheJeuCatalogue({ onSelect }: Props) {
  const { user } = useAuth();
  const [sources, setSources] = useState<SourceCatalogueDto[]>([]);
  const [query, setQuery] = useState("");
  const [resultats, setResultats] = useState<JeuCatalogueResultatDto[]>([]);
  const [chargement, setChargement] = useState(false);
  const [selectionEnCours, setSelectionEnCours] = useState<string | null>(null);
  const [erreur, setErreur] = useState<string | null>(null);
  const [ouvert, setOuvert] = useState(false);
  // Source des résultats affichés (celle du profil, ou la source alternative)
  const [sourceResultats, setSourceResultats] = useState<SourceCatalogue | null>(null);
  // Vrai si la source alternative a été interrogée faute de résultat dans celle du profil
  const [repli, setRepli] = useState(false);
  // Ignore les réponses d'une recherche dépassée par une saisie plus récente.
  const requeteCourante = useRef(0);

  useEffect(() => {
    catalogueApi
      .sources()
      .then(setSources)
      .catch(() => setSources([]));
  }, []);

  const sourceProfil = user?.sourceCatalogue ?? null;
  const estDisponible = (code: SourceCatalogue | undefined) =>
    !!code && sources.some((s) => s.code === code && s.disponible);
  const alternative =
    sourceProfil && estDisponible(SOURCE_ALTERNATIVE[sourceProfil])
      ? SOURCE_ALTERNATIVE[sourceProfil]!
      : null;
  const libelleDe = (code: SourceCatalogue | null) =>
    sources.find((s) => s.code === code)?.libelle ?? code ?? "—";

  /** Recherche dans une source précise (bouton « Voir sur … »). */
  const rechercherSur = async (source: SourceCatalogue) => {
    const terme = query.trim();
    if (terme.length < LONGUEUR_MIN) return;
    const id = ++requeteCourante.current;
    setChargement(true);
    setErreur(null);
    try {
      const res = await catalogueApi.rechercher(terme, source);
      if (id !== requeteCourante.current) return;
      setResultats(res);
      setSourceResultats(source);
      setRepli(false);
      setOuvert(true);
    } catch (err) {
      if (id !== requeteCourante.current) return;
      setErreur(err instanceof Error ? err.message : "Recherche impossible.");
    } finally {
      if (id === requeteCourante.current) setChargement(false);
    }
  };

  useEffect(() => {
    const terme = query.trim();
    if (terme.length < LONGUEUR_MIN) {
      requeteCourante.current += 1;
      setResultats([]);
      setChargement(false);
      return;
    }
    const id = ++requeteCourante.current;
    const timer = setTimeout(async () => {
      setChargement(true);
      setErreur(null);
      try {
        let res = await catalogueApi.rechercher(terme);
        let source = sourceProfil;
        let viaRepli = false;
        if (res.length === 0 && alternative) {
          // Jeu absent de la source du profil : on affiche les résultats de l'autre
          const resAlternative = await catalogueApi
            .rechercher(terme, alternative)
            .catch(() => [] as JeuCatalogueResultatDto[]);
          if (resAlternative.length > 0) {
            res = resAlternative;
            source = alternative;
            viaRepli = true;
          }
        }
        if (id !== requeteCourante.current) return;
        setResultats(res);
        setSourceResultats(source);
        setRepli(viaRepli);
        setOuvert(true);
      } catch (err) {
        if (id !== requeteCourante.current) return;
        setResultats([]);
        setErreur(err instanceof Error ? err.message : "Recherche impossible.");
      } finally {
        if (id === requeteCourante.current) setChargement(false);
      }
    }, DELAI_SAISIE_MS);
    return () => clearTimeout(timer);
  }, [query, sourceProfil, alternative]);

  const handleSelect = async (resultat: JeuCatalogueResultatDto) => {
    setSelectionEnCours(resultat.idExterne);
    setErreur(null);
    try {
      const detail = await catalogueApi.details(
        resultat.idExterne,
        sourceResultats && sourceResultats !== sourceProfil
          ? sourceResultats
          : undefined
      );
      onSelect(detail);
      setOuvert(false);
      setQuery("");
      setResultats([]);
    } catch (err) {
      setErreur(
        err instanceof Error ? err.message : "Impossible de charger ce jeu."
      );
    } finally {
      setSelectionEnCours(null);
    }
  };

  const libelleSource = libelleDe(sourceProfil);
  // Bouton de bascule entre Steam et FreeToGame
  const autreSource =
    alternative && sourceResultats
      ? sourceResultats === sourceProfil
        ? alternative
        : sourceProfil
      : null;

  return (
    <div className="space-y-2">
      <div className="relative">
        <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#737B89]" />
        <input
          type="search"
          value={query}
          maxLength={100}
          onChange={(e) => setQuery(e.target.value)}
          onFocus={() => resultats.length > 0 && setOuvert(true)}
          placeholder={`Rechercher un jeu sur ${libelleSource}…`}
          aria-label="Rechercher un jeu dans le catalogue"
          className="w-full bg-[#F3F4F7] py-3 pl-10 pr-10 text-sm text-[#11141A] focus:bg-white focus:outline-none"
        />
        {chargement && (
          <Loader2 className="absolute right-3 top-1/2 h-4 w-4 -translate-y-1/2 animate-spin text-[#000091]" />
        )}

        {ouvert && query.trim().length >= LONGUEUR_MIN && !chargement && (
          <ul className="absolute z-20 mt-1 max-h-80 w-full overflow-y-auto bg-white shadow-lg">
            {repli && (
              <li className="bg-[#F3F4F7] px-4 py-2 text-[11px] text-[#5A6270]">
                Aucun résultat sur {libelleDe(sourceProfil)} : résultats de{" "}
                <span className="font-semibold">{libelleDe(sourceResultats)}</span>.
              </li>
            )}
            {resultats.length === 0 ? (
              <li className="px-4 py-3 text-xs text-[#5A6270]">
                Aucun jeu trouvé.
              </li>
            ) : (
              resultats.map((r) => (
                <li key={r.idExterne}>
                  <button
                    type="button"
                    disabled={selectionEnCours !== null}
                    onClick={() => void handleSelect(r)}
                    className="flex w-full items-center gap-3 px-3 py-2 text-left text-sm text-[#11141A] hover:bg-[#F3F4F7] disabled:opacity-60"
                  >
                    {r.urlVignette ? (
                      <img
                        src={r.urlVignette}
                        alt=""
                        className="h-9 w-16 shrink-0 bg-[#ECEEF3] object-cover"
                      />
                    ) : (
                      <span className="h-9 w-16 shrink-0 bg-[#ECEEF3]" />
                    )}
                    <span className="flex-1 truncate">{r.titre}</span>
                    {selectionEnCours === r.idExterne && (
                      <Loader2 className="h-4 w-4 animate-spin text-[#000091]" />
                    )}
                  </button>
                </li>
              ))
            )}
            {autreSource && (
              <li className="sticky bottom-0 border-t border-[#ECEEF3] bg-white">
                <button
                  type="button"
                  disabled={selectionEnCours !== null}
                  onClick={() => void rechercherSur(autreSource)}
                  className="flex w-full items-center justify-center gap-2 px-3 py-2 text-xs font-semibold tracking-wider uppercase text-[#000091] hover:bg-[#F3F4F7] disabled:opacity-60"
                >
                  <ArrowLeftRight className="h-3.5 w-3.5" aria-hidden />
                  Voir sur {libelleDe(autreSource)}
                </button>
              </li>
            )}
          </ul>
        )}
      </div>

      <p className="text-[11px] text-[#5A6270]">
        Source : <span className="font-semibold">{libelleSource}</span> —
        modifiable dans{" "}
        <Link href="/profil" className="inline-flex min-h-11 items-center text-[#000091] underline lg:min-h-0">
          Mon profil
        </Link>
        .
      </p>
      {erreur && <p className="text-[11px] text-[#E1000F]">{erreur}</p>}
    </div>
  );
}
