import { jeuApi } from "@/features/jeu/jeuApi";
import { JeuDto } from "@/features/jeu/types";

export const dynamic = "force-dynamic";

export default async function JeuxPage() {
  let jeux: JeuDto[] = [];
  try {
    jeux = await jeuApi.listGames();
  } catch {
    // Rendu vide
  }

  return (
    <div className="space-y-6 sm:space-y-8">
      <div className="glass-panel-strong p-5 sm:p-8">
        <p className="text-[11px] font-semibold tracking-[0.16em] uppercase text-[#000091]">
          Disciplines
        </p>
        <h1 className="mt-2 text-2xl font-semibold text-[#11141A]">
          Jeux &amp; barèmes de points
        </h1>
        <p className="mt-1 text-sm text-[#5A6270]">
          Liste des jeux pris en charge et des règles d&apos;attribution de
          points associées.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-5 md:grid-cols-2 lg:grid-cols-3">
        {jeux.length === 0 ? (
          <div className="glass-panel-strong col-span-full p-10 text-center text-sm text-[#5A6270]">
            Aucun jeu enregistré.
          </div>
        ) : (
          jeux.map((jeu) => (
            <article
              key={jeu.id}
              className="glass-panel-strong flex flex-col overflow-hidden"
            >
              {(jeu.urlImage || jeu.urlBanniere) ? (
                <div className="relative h-48 w-full overflow-hidden bg-[#11141A]">
                  <img
                    src={jeu.urlImage ?? jeu.urlBanniere ?? undefined}
                    alt={jeu.titre}
                    className="h-full w-full object-cover"
                  />
                  <div
                    aria-hidden="true"
                    className="absolute inset-0 bg-gradient-to-t from-[#11141A]/75 via-[#11141A]/15 to-transparent"
                  />
                  <h2 className="absolute bottom-4 left-5 right-5 break-words text-lg sm:left-6 sm:right-6 font-semibold text-white">
                    {jeu.titre}
                  </h2>
                </div>
              ) : (
                <div className="bg-[#11141A] px-5 py-8 sm:px-6">
                  <h2 className="text-lg font-semibold text-white">
                    {jeu.titre}
                  </h2>
                </div>
              )}

              <div className="flex flex-1 flex-col justify-between p-5 sm:p-6">
                <div className="space-y-1.5">
                  <p className="text-[10px] font-semibold tracking-widest uppercase text-[#5A6270]">
                    Barème officiel
                  </p>
                  {jeu.baremes.length === 0 ? (
                    <p className="bg-[#F3F4F7] px-3 py-2 text-xs text-[#737B89]">
                      Aucun barème configuré
                    </p>
                  ) : (
                    jeu.baremes.map((b) => (
                      <div
                        key={b.evenementId}
                        className="flex items-center justify-between bg-[#F3F4F7] px-3 py-2 text-xs"
                      >
                        <span className="text-[#11141A]">{b.libelle}</span>
                        <span className="font-semibold tabular-nums text-[#000091]">
                          {b.points >= 0 ? `+${b.points}` : b.points} pts
                        </span>
                      </div>
                    ))
                  )}
                </div>
              </div>
            </article>
          ))
        )}
      </div>
    </div>
  );
}
