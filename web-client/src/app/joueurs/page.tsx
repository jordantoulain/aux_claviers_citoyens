import { joueurApi } from "@/features/joueur/joueurApi";
import { JoueurDto } from "@/features/joueur/types";

export const dynamic = "force-dynamic";

export default async function JoueursPage() {
  let joueurs: JoueurDto[] = [];
  try {
    joueurs = await joueurApi.listPlayers();
  } catch {
    // Rendu vide
  }

  return (
    <div className="space-y-6 sm:space-y-8">
      <div className="glass-panel-strong p-5 sm:p-8">
        <p className="text-[11px] font-semibold tracking-[0.16em] uppercase text-[#000091]">
          Athlètes
        </p>
        <h1 className="mt-2 text-2xl font-semibold text-[#11141A]">
          Joueurs inscrits
        </h1>
        <p className="mt-1 text-sm text-[#5A6270]">
          Annuaire des joueurs conservés dans le système et mobilisables sur
          les tournois.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-4">
        {joueurs.length === 0 ? (
          <div className="glass-panel-strong col-span-full p-10 text-center text-sm text-[#5A6270]">
            Aucun joueur enregistré.
          </div>
        ) : (
          joueurs.map((j) => (
            <div
              key={j.id}
              className="glass-panel-strong flex items-center gap-3.5 p-5"
            >
              {j.urlAvatar ? (
                <img
                  src={j.urlAvatar}
                  alt={j.tagname}
                  className="h-11 w-11 bg-[#F3F4F7] object-cover"
                />
              ) : (
                <div className="flex h-11 w-11 items-center justify-center bg-[#ECEEF3] text-xs font-semibold text-[#11141A]">
                  {j.tagname.slice(0, 2).toUpperCase()}
                </div>
              )}
              <div className="min-w-0">
                <p className="truncate text-sm font-semibold text-[#11141A]">
                  {j.tagname}
                </p>
                <p className="truncate text-[11px] text-[#737B89]">
                  ID {j.id.slice(0, 8)}
                </p>
              </div>
            </div>
          ))
        )}
      </div>
    </div>
  );
}
