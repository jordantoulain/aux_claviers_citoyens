import { equipeApi } from "@/features/equipe/equipeApi";
import {
  TeamsDirectory,
  TeamWithTournament,
} from "@/features/equipe/components/TeamsDirectory";
import { tournoiApi } from "@/features/tournoi/tournoiApi";

export const dynamic = "force-dynamic";

export default async function EquipesPage() {
  let items: TeamWithTournament[] = [];

  try {
    const tournois = await tournoiApi.listTournaments();
    const teamsPerTournament = await Promise.all(
      tournois.map(async (tournoi) => {
        const equipes = await equipeApi.listTeamsForTournament(tournoi.id);
        return equipes.map((equipe) => ({ equipe, tournoi }));
      })
    );
    items = teamsPerTournament.flat();
  } catch {
    // Rendu vide
  }

  return (
    <div className="space-y-6 sm:space-y-8">
      <div className="glass-panel-strong p-5 sm:p-8">
        <p className="text-[11px] font-semibold tracking-[0.16em] uppercase text-[#000091]">
          Formations
        </p>
        <h1 className="mt-2 text-2xl font-semibold text-[#11141A]">
          Équipes engagées
        </h1>
        <p className="mt-1 text-sm text-[#5A6270]">
          Consultez l&apos;ensemble des équipes rattachées aux tournois, leurs
          points de classement et la composition de leurs effectifs.
        </p>
      </div>

      <TeamsDirectory items={items} />
    </div>
  );
}
