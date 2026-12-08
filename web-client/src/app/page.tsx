import Link from "next/link";
import { ArrowRight, GitBranch, LayoutList } from "lucide-react";
import { jeuApi } from "@/features/jeu/jeuApi";
import { JeuDto } from "@/features/jeu/types";
import { tournoiApi } from "@/features/tournoi/tournoiApi";
import { TournoiSummaryDto } from "@/features/tournoi/types";

export const dynamic = "force-dynamic";

export default async function HomePage() {
  let tournois: TournoiSummaryDto[] = [];
  let jeux: JeuDto[] = [];
  let apiError = false;

  try {
    [tournois, jeux] = await Promise.all([
      tournoiApi.listTournaments(),
      jeuApi.listGames(),
    ]);
  } catch {
    apiError = true;
  }

  const activeTournaments = tournois.filter((t) => t.statut);

  return (
    <div className="space-y-8 sm:space-y-12">
      {/* En-tête minimaliste */}
      <section className="glass-panel-strong p-5 sm:p-8 md:p-12">
        <div className="max-w-3xl space-y-4">
          <p className="text-[11px] font-semibold tracking-[0.18em] uppercase text-[#000091]">
            Commissariat au Numérique de Défense — E-Sport
          </p>
          <h1 className="text-2xl font-semibold tracking-tight text-[#11141A] sm:text-3xl md:text-4xl">
            Suivi des tournois en temps réel
          </h1>
          <p className="text-sm leading-relaxed text-[#5A6270]">
            Consultez l&apos;avancement des compétitions, les classements des
            équipes et l&apos;évolution des rencontres en vue classique ou en
            arbre d&apos;élimination.
          </p>

          <div className="flex flex-wrap gap-2 pt-2">
            <Link
              href="/tournois"
              className="inline-flex min-h-11 items-center gap-2 bg-[#11141A] px-5 py-3 text-xs font-semibold tracking-wider uppercase text-white hover:bg-[#000091]"
            >
              Explorer les tournois
              <ArrowRight className="h-3.5 w-3.5" />
            </Link>
            <Link
              href="/jeux"
              className="inline-flex min-h-11 items-center gap-2 bg-[#F2F4F8] px-5 py-3 text-xs font-semibold tracking-wider uppercase text-[#11141A] hover:bg-white"
            >
              Catalogue des jeux
            </Link>
          </div>
        </div>

        {/* Chiffres clés en contrastes de blanc */}
        <div className="mt-8 grid grid-cols-1 gap-3 sm:mt-10 sm:grid-cols-3">
          <div className="bg-white p-5">
            <p className="text-[11px] font-medium tracking-wider uppercase text-[#5A6270]">
              Tournois recensés
            </p>
            <p className="mt-2 text-3xl font-light tabular-nums text-[#11141A]">
              {tournois.length}
            </p>
          </div>
          <div className="bg-[#F6F7FA] p-5">
            <p className="text-[11px] font-medium tracking-wider uppercase text-[#5A6270]">
              Tournois actifs
            </p>
            <p className="mt-2 text-3xl font-light tabular-nums text-[#000091]">
              {activeTournaments.length}
            </p>
          </div>
          <div className="bg-white p-5">
            <p className="text-[11px] font-medium tracking-wider uppercase text-[#5A6270]">
              Jeux officiels
            </p>
            <p className="mt-2 text-3xl font-light tabular-nums text-[#11141A]">
              {jeux.length}
            </p>
          </div>
        </div>
      </section>

      {apiError && (
        <div className="bg-white p-6 text-sm text-[#E1000F]">
          L&apos;API Spring Boot est actuellement inaccessible. Vérifiez que le
          serveur est démarré puis rechargez la page.
        </div>
      )}

      {/* Tournois à la une */}
      <section className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h2 className="text-xs font-semibold tracking-[0.14em] uppercase text-[#5A6270]">
            Tournois en cours &amp; récents
          </h2>
          <Link
            href="/tournois"
            className="inline-flex min-h-11 items-center text-xs font-medium tracking-wider uppercase text-[#11141A] hover:text-[#000091]"
          >
            Tout afficher →
          </Link>
        </div>

        <div className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3">
          {tournois.length === 0 ? (
            <div className="glass-panel-strong col-span-full p-10 text-center text-sm text-[#5A6270]">
              Aucun tournoi disponible pour le moment.
            </div>
          ) : (
            tournois.slice(0, 6).map((t) => (
              <article
                key={t.id}
                className="glass-panel-strong flex min-w-0 flex-col justify-between p-5 transition-colors hover:bg-white sm:p-6"
              >
                <div className="space-y-3">
                  <div className="flex items-center justify-between gap-2">
                    <span className="bg-[#F2F4F8] px-2.5 py-1 text-[10px] font-semibold tracking-wider uppercase text-[#11141A]">
                      {t.jeu.titre}
                    </span>
                    <span
                      className={`px-2.5 py-1 text-[10px] font-semibold tracking-widest uppercase ${
                        t.statut
                          ? "bg-[#000091] text-white"
                          : "bg-[#E9ECF2] text-[#49505C]"
                      }`}
                    >
                      {t.statut ? "Actif" : "Inactif"}
                    </span>
                  </div>

                  <h3 className="break-words text-lg font-semibold text-[#11141A]">
                    {t.nom}
                  </h3>

                  <p className="text-xs text-[#5A6270]">
                    {t.dateDebut ?? "Date libre"} — {t.dateFin ?? "En continu"} ·{" "}
                    {t.nbEquipes} équipes max
                  </p>
                </div>

                <div className="mt-6 grid grid-cols-2 gap-1.5">
                  <Link
                    href={`/tournois/${t.id}?view=classic`}
                    className="flex min-h-11 items-center justify-center gap-1.5 bg-[#F2F4F8] py-2.5 text-[11px] font-semibold tracking-wider uppercase text-[#11141A] hover:bg-[#11141A] hover:text-white"
                  >
                    <LayoutList className="h-3.5 w-3.5" />
                    Vue classique
                  </Link>
                  <Link
                    href={`/tournois/${t.id}?view=tree`}
                    className="flex min-h-11 items-center justify-center gap-1.5 bg-[#11141A] py-2.5 text-[11px] font-semibold tracking-wider uppercase text-white hover:bg-[#000091]"
                  >
                    <GitBranch className="h-3.5 w-3.5" />
                    Vue arbre
                  </Link>
                </div>
              </article>
            ))
          )}
        </div>
      </section>

      {/* Grille des jeux */}
      <section className="space-y-4">
        <h2 className="text-xs font-semibold tracking-[0.14em] uppercase text-[#5A6270]">
          Jeux représentés
        </h2>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {jeux.map((jeu) => (
            <div
              key={jeu.id}
              className="glass-panel-strong flex h-24 items-stretch overflow-hidden"
            >
              {jeu.urlImage ? (
                <img
                  src={jeu.urlImage}
                  alt={jeu.titre}
                  className="h-full w-24 shrink-0 bg-[#11141A] object-cover sm:w-32"
                />
              ) : (
                <div className="flex h-full w-24 shrink-0 items-center sm:w-32 justify-center bg-[#11141A] text-xs font-semibold text-white">
                  {jeu.titre.slice(0, 2).toUpperCase()}
                </div>
              )}
              <div className="flex min-w-0 flex-col justify-center px-4 py-3 sm:px-5">
                <h3 className="truncate text-sm font-semibold text-[#11141A]">
                  {jeu.titre}
                </h3>
                <p className="mt-1 text-xs text-[#5A6270]">
                  {jeu.baremes.length} règle
                  {jeu.baremes.length > 1 ? "s" : ""} de barème
                </p>
              </div>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
