"use client";

import { useState } from "react";
import { MatchDto } from "@/features/match/types";
import { RoundSummaryDto } from "@/features/round/types";

interface BracketTreeViewProps {
  rounds: RoundSummaryDto[];
  matches: MatchDto[];
  nbEquipes: number;
}

function getRoundTitle(
  roundNumber: number,
  totalRounds: number,
  matchCount: number
): string {
  if (totalRounds > 1 && roundNumber === totalRounds && matchCount === 1) {
    return `Round ${roundNumber} — Finale`;
  }
  if (totalRounds > 2 && roundNumber === totalRounds - 1 && matchCount === 2) {
    return `Round ${roundNumber} — Demi-finales`;
  }
  return `Round ${roundNumber}`;
}

export function BracketTreeView({
  rounds,
  matches,
  nbEquipes,
}: BracketTreeViewProps) {
  const [selectedTeamId, setSelectedTeamId] = useState<string | null>(null);

  const sortedRounds = [...rounds].sort((a, b) => a.numero - b.numero);
  const matchesByRound = new Map<string, MatchDto[]>();
  for (const m of matches) {
    const list = matchesByRound.get(m.roundId) ?? [];
    list.push(m);
    matchesByRound.set(m.roundId, list);
  }

  // Calcul du nombre théorique de rounds pour un arbre d'élimination (ex: 4 équipes -> 2 rounds)
  const expectedRounds = Math.max(
    sortedRounds.length,
    Math.ceil(Math.log2(Math.max(nbEquipes, 2)))
  );

  if (sortedRounds.length === 0) {
    return (
      <div className="glass-panel-strong p-12 text-center text-sm text-[#5A6270]">
        Aucun round créé pour ce tournoi. La vue en arbre s&apos;affichera dès
        qu&apos;un round et ses matchs seront configurés.
      </div>
    );
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3 bg-white/75 px-5 py-3 text-xs text-[#5A6270]">
        <span>
          Cliquez sur une équipe pour suivre son parcours dans l&apos;arbre du
          tournoi.
        </span>
        {selectedTeamId && (
          <button
            type="button"
            onClick={() => setSelectedTeamId(null)}
            className="min-h-11 bg-[#11141A] px-3 py-1.5 text-[11px] font-medium uppercase tracking-wider text-white lg:min-h-0"
          >
            Réinitialiser le focus
          </button>
        )}
      </div>

      {/* Arbre horizontal par colonnes de rounds */}
      <div className="glass-panel overflow-x-auto p-4 sm:p-6 md:p-8">
        <div className="flex min-w-max items-stretch gap-10">
          {Array.from({ length: expectedRounds }).map((_, colIdx) => {
            const round = sortedRounds[colIdx];
            const roundMatches = round
              ? (matchesByRound.get(round.id) ?? []).sort(
                  (a, b) => a.numero - b.numero
                )
              : [];

            // Nombre de slots estimés dans cette colonne pour alignement en arbre binaire
            const firstRoundCount = Math.max(
              (matchesByRound.get(sortedRounds[0]?.id ?? "") ?? []).length,
              Math.ceil(nbEquipes / 2),
              1
            );
            const fallbackMatchSlots = Math.max(
              1,
              Math.ceil(firstRoundCount / Math.pow(2, colIdx))
            );
            const displayCount = Math.max(
              roundMatches.length,
              round ? 0 : fallbackMatchSlots
            );

            return (
              <div
                key={round ? round.id : `pending-${colIdx}`}
                className="flex w-72 flex-col"
              >
                {/* En-tête de colonne de round */}
                <div className="mb-6 bg-white px-4 py-3">
                  <p
                    className="text-[10px] font-semibold tracking-[0.14em] uppercase"
                    style={{ color: "var(--theme-accent)" }}
                  >
                    Étape {colIdx + 1}
                  </p>
                  <h3 className="mt-0.5 text-sm font-semibold text-[#11141A]">
                    {round
                      ? getRoundTitle(
                          round.numero,
                          expectedRounds,
                          roundMatches.length
                        )
                      : `Round ${colIdx + 1} (à venir)`}
                  </h3>
                </div>

                {/* Matchs centrés verticalement selon le niveau de l'arbre */}
                <div className="flex flex-1 flex-col justify-around gap-6">
                  {round && roundMatches.length === 0 && (
                    <div className="bg-white/55 px-4 py-6 text-center text-xs text-[#6B7280]">
                      Aucun match planifié dans ce round.
                    </div>
                  )}

                  {round
                    ? roundMatches.map((match, matchIdx) => {
                        const maxScore = Math.max(
                          ...match.participations.map((p) => p.score),
                          0
                        );
                        const hasUniqueWinner =
                          match.participations.filter(
                            (p) => p.score === maxScore
                          ).length === 1 && maxScore > 0;
                        const hasNextColumn = colIdx < expectedRounds - 1;

                        return (
                          <div
                            key={match.id}
                            className="relative flex items-center"
                          >
                            {/* Connecteur entrant depuis le round précédent */}
                            {colIdx > 0 && (
                              <span
                                aria-hidden="true"
                                className="absolute -left-5 top-1/2 h-[2px] w-5 bg-[#CBD2DE]"
                              />
                            )}

                            {/* Carte Match épurée sans arrondi ni bordure */}
                            <div className="w-full bg-white p-3.5 transition-colors">
                              <div className="mb-2 flex items-center justify-between text-[10px] font-semibold tracking-wider uppercase text-[#737B89]">
                                <span>Match #{match.numero}</span>
                                <span>
                                  {match.participations.length} participants
                                </span>
                              </div>

                              <div className="space-y-1">
                                {match.participations.map((p) => {
                                  const isWinner =
                                    hasUniqueWinner && p.score === maxScore;
                                  const isSelected =
                                    selectedTeamId === p.equipeId;
                                  const isDimmed =
                                    selectedTeamId !== null && !isSelected;

                                  return (
                                    <button
                                      key={p.equipeId}
                                      type="button"
                                      onClick={() =>
                                        setSelectedTeamId(
                                          isSelected ? null : p.equipeId
                                        )
                                      }
                                      style={
                                        isSelected
                                          ? {
                                              backgroundColor:
                                                "var(--theme-accent)",
                                              color: "var(--theme-accent-ink)",
                                            }
                                          : undefined
                                      }
                                      className={`flex w-full items-center justify-between px-3 py-2 text-left transition-colors ${
                                        isSelected
                                          ? ""
                                          : isWinner
                                            ? "bg-[#11141A] text-white"
                                            : "bg-[#F3F4F7] text-[#11141A] hover:bg-[#E7E9EF]"
                                      } ${isDimmed ? "opacity-45" : "opacity-100"}`}
                                    >
                                      <span className="truncate pr-2 text-xs font-medium">
                                        {p.equipeNom}
                                      </span>
                                      <span
                                        className={`px-2 py-0.5 text-xs font-semibold tabular-nums ${
                                          isSelected || isWinner
                                            ? "bg-white/15 text-white"
                                            : "bg-white text-[#11141A]"
                                        }`}
                                      >
                                        {p.score}
                                      </span>
                                    </button>
                                  );
                                })}
                              </div>
                            </div>

                            {/* Connecteur sortant vers le round suivant */}
                            {hasNextColumn && (
                              <>
                                <span
                                  aria-hidden="true"
                                  className="absolute -right-5 top-1/2 h-[2px] w-5 bg-[#CBD2DE]"
                                />
                                {matchIdx % 2 === 0 &&
                                  matchIdx + 1 < roundMatches.length && (
                                    <span
                                      aria-hidden="true"
                                      className="absolute -right-5 top-1/2 h-[calc(50%+1.5rem)] w-[2px] bg-[#CBD2DE]"
                                    />
                                  )}
                                {matchIdx % 2 === 1 && (
                                  <span
                                    aria-hidden="true"
                                    className="absolute -right-5 bottom-1/2 h-[calc(50%+1.5rem)] w-[2px] bg-[#CBD2DE]"
                                  />
                                )}
                              </>
                            )}
                          </div>
                        );
                      })
                    : Array.from({ length: displayCount }).map((_, slotIdx) => (
                        <div
                          key={`slot-${colIdx}-${slotIdx}`}
                          className="relative flex items-center"
                        >
                          {colIdx > 0 && (
                            <span
                              aria-hidden="true"
                              className="absolute -left-5 top-1/2 h-[2px] w-5 bg-[#DCE1EA]"
                            />
                          )}
                          <div className="w-full bg-white/50 p-3.5">
                            <p className="text-[10px] font-semibold tracking-wider uppercase text-[#8A92A0]">
                              Match à venir
                            </p>
                            <div className="mt-2 space-y-1">
                              <div className="bg-white/70 px-3 py-2 text-xs text-[#8A92A0]">
                                En attente de qualification
                              </div>
                              <div className="bg-white/70 px-3 py-2 text-xs text-[#8A92A0]">
                                En attente de qualification
                              </div>
                            </div>
                          </div>
                        </div>
                      ))}
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}
