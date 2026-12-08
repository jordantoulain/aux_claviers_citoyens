"use client";

import Link from "next/link";
import { useEffect, useRef, useState } from "react";
import { Loader2, Search } from "lucide-react";
import { useAuth } from "@/features/auth/AuthContext";
import { catalogueApi } from "./catalogueApi";
import {
  JeuCatalogueDetailDto,
  JeuCatalogueResultatDto,
  SourceCatalogueDto,
} from "./types";

const DELAI_SAISIE_MS = 400;
const LONGUEUR_MIN = 2;

interface Props {
  onSelect: (jeu: JeuCatalogueDetailDto) => void;
}

/**
 * Barre de recherche interrogeant l'API publique de jeux vidéo choisie
 * dans le profil de l'administrateur (Steam, RAWG ou IGDB).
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
  // Ignore les réponses d'une recherche dépassée par une saisie plus récente.
  const requeteCourante = useRef(0);

  useEffect(() => {
    catalogueApi
      .sources()
      .then(setSources)
      .catch(() => setSources([]));
  }, []);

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
        const res = await catalogueApi.rechercher(terme);
        if (id !== requeteCourante.current) return;
        setResultats(res);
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
  }, [query]);

  const handleSelect = async (resultat: JeuCatalogueResultatDto) => {
    setSelectionEnCours(resultat.idExterne);
    setErreur(null);
    try {
      const detail = await catalogueApi.details(resultat.idExterne);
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

  const sourceActive = sources.find((s) => s.code === user?.sourceCatalogue);
  const libelleSource = sourceActive?.libelle ?? user?.sourceCatalogue ?? "—";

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
          </ul>
        )}
      </div>

      <p className="text-[11px] text-[#5A6270]">
        Source : <span className="font-semibold">{libelleSource}</span> —
        modifiable dans{" "}
        <Link href="/profil" className="text-[#000091] underline">
          Mon profil
        </Link>
        .
      </p>
      {erreur && <p className="text-[11px] text-[#E1000F]">{erreur}</p>}
    </div>
  );
}
