import { jeuApi } from "@/features/jeu/jeuApi";
import { JeuDto } from "@/features/jeu/types";
import { TournamentExplorer } from "@/features/tournoi/components/TournamentExplorer";
import { tournoiApi } from "@/features/tournoi/tournoiApi";
import { TournoiSummaryDto } from "@/features/tournoi/types";

export const dynamic = "force-dynamic";

export default async function TournoisPage() {
  let tournois: TournoiSummaryDto[] = [];
  let jeux: JeuDto[] = [];

  try {
    [tournois, jeux] = await Promise.all([
      tournoiApi.listTournaments(),
      jeuApi.listGames(),
    ]);
  } catch {
    // Rendu vide géré proprement
  }

  return (
    <div className="space-y-6 sm:space-y-8">
      <div className="glass-panel-strong p-5 sm:p-8">
        <p className="text-[11px] font-semibold tracking-[0.16em] uppercase text-[#000091]">
          Compétitions
        </p>
        <h1 className="mt-2 text-2xl font-semibold text-[#11141A]">
          Tous les tournois
        </h1>
        <p className="mt-1 text-sm text-[#5A6270]">
          Filtrez par jeu ou statut et ouvrez chaque tournoi en vue classique ou
          en arbre.
        </p>
      </div>

      <TournamentExplorer tournois={tournois} jeux={jeux} />
    </div>
  );
}
