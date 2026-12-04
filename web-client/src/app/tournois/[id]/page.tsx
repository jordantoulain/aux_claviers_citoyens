import Link from "next/link";
import { matchApi } from "@/features/match/matchApi";
import { TournamentViewer } from "@/features/tournoi/components/TournamentViewer";
import { tournoiApi } from "@/features/tournoi/tournoiApi";

export const dynamic = "force-dynamic";

interface TournoiDetailPageProps {
  params: Promise<{ id: string }>;
  searchParams: Promise<{ view?: string }>;
}

export default async function TournoiDetailPage({
  params,
  searchParams,
}: TournoiDetailPageProps) {
  const { id } = await params;
  const { view } = await searchParams;
  const initialView = view === "tree" ? "tree" : "classic";

  try {
    const [tournoi, classement, matches] = await Promise.all([
      tournoiApi.getTournament(id),
      tournoiApi.getClassement(id),
      matchApi.listMatchesForTournament(id),
    ]);

    return (
      <TournamentViewer
        initialTournoi={tournoi}
        initialClassement={classement}
        initialMatches={matches}
        initialView={initialView}
      />
    );
  } catch {
    return (
      <div className="glass-panel-strong space-y-4 p-10">
        <h1 className="text-xl font-semibold text-[#11141A]">
          Tournoi introuvable
        </h1>
        <p className="text-sm text-[#5A6270]">
          Impossible de charger ce tournoi depuis l&apos;API.
        </p>
        <Link
          href="/tournois"
          className="inline-block bg-[#11141A] px-4 py-2.5 text-xs font-semibold uppercase tracking-wider text-white"
        >
          Retour aux tournois
        </Link>
      </div>
    );
  }
}
