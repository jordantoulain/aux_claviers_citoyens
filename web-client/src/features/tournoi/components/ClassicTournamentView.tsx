"use client";

import { useState } from "react";
import { EquipeDto } from "@/features/equipe/types";
import { MatchDto } from "@/features/match/types";
import { RoundSummaryDto } from "@/features/round/types";

interface ClassicTournamentViewProps {
  equipes: EquipeDto[];
  classement: EquipeDto[];
  rounds: RoundSummaryDto[];
  matches: MatchDto[];
}

type ClassicTab = "classement" | "matchs" | "participants";

export function ClassicTournamentView({
  equipes,
  classement,
  rounds,
  matches,
}: ClassicTournamentViewProps) {
  const [tab, setTab] = useState<ClassicTab>("classement");

  const matchesByRound = new Map<string, MatchDto[]>();
  for (const m of matches) {
    const list = matchesByRound.get(m.roundId) ?? [];
    list.push(m);
    matchesByRound.set(m.roundId, list);
  }

  return (
    <div className="space-y-6 sm:space-y-8">
      {/* Sous-navigation de la vue classique par contrastes de blanc */}
      <div className="grid grid-cols-3 gap-1 bg-white/45 p-1 sm:flex sm:flex-wrap">
        {(
          [
            { id: "classement", label: `Classement (${classement.length})` },
            { id: "matchs", label: `Matchs (${matches.length})` },
            { id: "participants", label: `Participants (${equipes.length})` },
          ] as const
        ).map((item) => (
          <button
            key={item.id}
            type="button"
            onClick={() => setTab(item.id)}
            className={`px-2 py-2.5 text-[11px] font-medium tracking-wider uppercase transition-colors sm:px-5 sm:text-xs ${
              tab === item.id
                ? "bg-white text-[#11141A]"
                : "bg-transparent text-[#5A6270] hover:bg-white/65 hover:text-[#11141A]"
            }`}
          >
            {item.label}
          </button>
        ))}
      </div>

      {tab === "classement" && (
        <div className="space-y-6 sm:space-y-8">
          {/* Podium Top 3 */}
          {classement.length > 0 && (
            <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
              {classement.slice(0, 3).map((team, idx) => (
                <div
                  key={team.id}
                  className={`min-w-0 p-5 transition-colors sm:p-6 ${
                    idx === 0
                      ? "bg-white"
                      : idx === 1
                        ? "glass-panel-strong"
                        : "glass-panel"
                  }`}
                >
                  <div className="flex items-start justify-between">
                    <span
                      style={
                        idx === 0
                          ? {
                              backgroundColor: "var(--theme-accent)",
                              color: "var(--theme-accent-ink)",
                            }
                          : undefined
                      }
                      className={`px-2.5 py-1 text-[11px] font-semibold tracking-widest uppercase ${
                        idx === 0 ? "" : "bg-[#E9ECF2] text-[#11141A]"
                      }`}
                    >
                      #{idx + 1}
                    </span>
                    <span className="text-2xl font-light tabular-nums text-[#11141A]">
                      {team.points}{" "}
                      <span className="text-xs uppercase tracking-wider text-[#5A6270]">
                        pts
                      </span>
                    </span>
                  </div>

                  <div className="mt-5 flex items-center gap-3">
                    {team.urlImage ? (
                      <img
                        src={team.urlImage}
                        alt={team.nom}
                        className="h-10 w-10 bg-[#F3F4F7] object-cover"
                      />
                    ) : (
                      <div className="flex h-10 w-10 items-center justify-center bg-[#E9ECF2] text-xs font-semibold text-[#11141A]">
                        {team.nom.slice(0, 2).toUpperCase()}
                      </div>
                    )}
                    <div className="min-w-0">
                      <h3 className="break-words text-base font-semibold text-[#11141A]">
                        {team.nom}
                      </h3>
                      <p className="text-xs text-[#5A6270]">
                        {team.joueurs.length} joueur
                        {team.joueurs.length > 1 ? "s" : ""}
                      </p>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}

          {/* Classement complet en cartes (mobile) */}
          <ol className="space-y-1.5 md:hidden">
            {classement.length === 0 ? (
              <li className="glass-panel-strong px-5 py-10 text-center text-sm text-[#5A6270]">
                Aucune équipe inscrite pour le moment.
              </li>
            ) : (
              classement.map((team, idx) => (
                <li
                  key={team.id}
                  className={`space-y-2 px-4 py-3 ${
                    idx % 2 === 0 ? "bg-white/75" : "bg-[#F6F7FA]/75"
                  }`}
                >
                  <div className="flex items-center gap-3">
                    <span className="w-6 shrink-0 font-semibold tabular-nums text-[#11141A]">
                      {idx + 1}
                    </span>
                    {team.urlImage ? (
                      <img
                        src={team.urlImage}
                        alt={team.nom}
                        className="h-8 w-8 shrink-0 bg-[#F3F4F7] object-cover"
                      />
                    ) : (
                      <div className="flex h-8 w-8 shrink-0 items-center justify-center bg-[#E9ECF2] text-[10px] font-semibold">
                        {team.nom.slice(0, 2).toUpperCase()}
                      </div>
                    )}
                    <span className="min-w-0 flex-1 break-words text-sm font-medium text-[#11141A]">
                      {team.nom}
                    </span>
                    <span className="shrink-0 text-base font-semibold tabular-nums text-[#11141A]">
                      {team.points}{" "}
                      <span className="text-[10px] font-medium uppercase text-[#5A6270]">
                        pts
                      </span>
                    </span>
                  </div>
                  {team.joueurs.length > 0 && (
                    <div className="flex flex-wrap gap-1.5 pl-9">
                      {team.joueurs.map((j) => (
                        <span
                          key={j.id}
                          className="bg-[#EEF0F5] px-2.5 py-1 text-xs text-[#313844]"
                        >
                          {j.tagname}
                        </span>
                      ))}
                    </div>
                  )}
                </li>
              ))
            )}
          </ol>

          {/* Tableau complet du classement (tablette et ordinateur) */}
          <div className="glass-panel-strong hidden overflow-x-auto md:block">
            <table className="w-full text-left text-sm">
              <thead className="bg-[#ECEEF3]/80 text-[11px] font-semibold tracking-wider uppercase text-[#5A6270]">
                <tr>
                  <th className="px-6 py-4">Place</th>
                  <th className="px-6 py-4">Équipe</th>
                  <th className="px-6 py-4">Membres</th>
                  <th className="px-6 py-4 text-right">Points tournoi</th>
                </tr>
              </thead>
              <tbody>
                {classement.length === 0 ? (
                  <tr>
                    <td
                      colSpan={4}
                      className="px-6 py-10 text-center text-sm text-[#5A6270]"
                    >
                      Aucune équipe inscrite pour le moment.
                    </td>
                  </tr>
                ) : (
                  classement.map((team, idx) => (
                    <tr
                      key={team.id}
                      className={
                        idx % 2 === 0 ? "bg-white/75" : "bg-[#F6F7FA]/75"
                      }
                    >
                      <td className="px-6 py-4 font-semibold tabular-nums text-[#11141A]">
                        {idx + 1}
                      </td>
                      <td className="px-6 py-4">
                        <div className="flex items-center gap-3">
                          {team.urlImage ? (
                            <img
                              src={team.urlImage}
                              alt={team.nom}
                              className="h-8 w-8 bg-[#F3F4F7] object-cover"
                            />
                          ) : (
                            <div className="flex h-8 w-8 items-center justify-center bg-[#E9ECF2] text-[10px] font-semibold">
                              {team.nom.slice(0, 2).toUpperCase()}
                            </div>
                          )}
                          <span className="font-medium text-[#11141A]">
                            {team.nom}
                          </span>
                        </div>
                      </td>
                      <td className="px-6 py-4">
                        <div className="flex flex-wrap gap-1.5">
                          {team.joueurs.length === 0 ? (
                            <span className="text-xs text-[#8A92A0]">
                              Aucun joueur
                            </span>
                          ) : (
                            team.joueurs.map((j) => (
                              <span
                                key={j.id}
                                className="bg-[#EEF0F5] px-2.5 py-1 text-xs text-[#313844]"
                              >
                                {j.tagname}
                              </span>
                            ))
                          )}
                        </div>
                      </td>
                      <td className="px-6 py-4 text-right text-base font-semibold tabular-nums text-[#11141A]">
                        {team.points}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === "matchs" && (
        <div className="space-y-6">
          {rounds.length === 0 ? (
            <div className="glass-panel-strong p-10 text-center text-sm text-[#5A6270]">
              Aucun round ni match configuré pour ce tournoi.
            </div>
          ) : (
            rounds.map((round) => {
              const roundMatches = (matchesByRound.get(round.id) ?? []).sort(
                (a, b) => a.numero - b.numero
              );
              return (
                <section key={round.id} className="space-y-3">
                  <div className="flex items-center justify-between bg-white/85 px-4 py-3 sm:px-6">
                    <h3 className="text-xs font-semibold tracking-widest uppercase text-[#11141A]">
                      Round {round.numero}
                    </h3>
                    <span className="text-xs text-[#5A6270]">
                      {roundMatches.length} match
                      {roundMatches.length > 1 ? "s" : ""}
                    </span>
                  </div>

                  {roundMatches.length === 0 ? (
                    <div className="glass-panel px-6 py-6 text-xs text-[#5A6270]">
                      Aucun match dans ce round.
                    </div>
                  ) : (
                    <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
                      {roundMatches.map((match) => {
                        const maxScore = Math.max(
                          ...match.participations.map((p) => p.score),
                          0
                        );
                        const hasLeader =
                          match.participations.filter(
                            (p) => p.score === maxScore
                          ).length === 1 && maxScore > 0;

                        return (
                          <div
                            key={match.id}
                            className="glass-panel-strong min-w-0 space-y-3 p-4 sm:p-5"
                          >
                            <div className="flex items-center justify-between text-[11px] font-medium tracking-wider uppercase text-[#5A6270]">
                              <span>Match #{match.numero}</span>
                              <span>
                                {match.participations.length} équipes
                              </span>
                            </div>

                            <div className="space-y-1.5">
                              {match.participations.map((p) => {
                                const isWinner =
                                  hasLeader && p.score === maxScore;
                                return (
                                  <div
                                    key={p.equipeId}
                                    style={
                                      isWinner
                                        ? {
                                            backgroundColor:
                                              "var(--theme-accent)",
                                            color: "var(--theme-accent-ink)",
                                          }
                                        : undefined
                                    }
                                    className={`flex items-center justify-between gap-3 px-4 py-2.5 ${
                                      isWinner
                                        ? ""
                                        : "bg-[#F3F4F7] text-[#11141A]"
                                    }`}
                                  >
                                    <span className="min-w-0 break-words text-sm font-medium">
                                      {p.equipeNom}
                                    </span>
                                    <span className="text-base font-semibold tabular-nums">
                                      {p.score}
                                    </span>
                                  </div>
                                );
                              })}
                            </div>
                          </div>
                        );
                      })}
                    </div>
                  )}
                </section>
              );
            })
          )}
        </div>
      )}

      {tab === "participants" && (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {equipes.length === 0 ? (
            <div className="glass-panel-strong col-span-full p-10 text-center text-sm text-[#5A6270]">
              Aucune équipe inscrite à ce tournoi.
            </div>
          ) : (
            equipes.map((team) => (
              <div key={team.id} className="glass-panel-strong min-w-0 space-y-4 p-5 sm:p-6">
                <div className="flex items-center justify-between gap-3">
                  <div className="flex min-w-0 items-center gap-3">
                    {team.urlImage ? (
                      <img
                        src={team.urlImage}
                        alt={team.nom}
                        className="h-11 w-11 shrink-0 bg-[#F3F4F7] object-cover"
                      />
                    ) : (
                      <div className="flex h-11 w-11 items-center justify-center bg-[#ECEEF3] text-xs font-semibold text-[#11141A]">
                        {team.nom.slice(0, 2).toUpperCase()}
                      </div>
                    )}
                    <div className="min-w-0">
                      <h3 className="break-words text-base font-semibold text-[#11141A]">
                        {team.nom}
                      </h3>
                      <p className="text-xs text-[#5A6270]">
                        {team.points} pts classement
                      </p>
                    </div>
                  </div>
                </div>

                <div className="space-y-1.5">
                  <p className="text-[11px] font-semibold tracking-wider uppercase text-[#5A6270]">
                    Effectif ({team.joueurs.length})
                  </p>
                  {team.joueurs.length === 0 ? (
                    <p className="bg-[#F3F4F7] px-3 py-2 text-xs text-[#7D8594]">
                      Aucun joueur assigné
                    </p>
                  ) : (
                    <div className="grid grid-cols-1 gap-1">
                      {team.joueurs.map((player) => (
                        <div
                          key={player.id}
                          className="flex items-center gap-2.5 bg-[#F4F6F9] px-3 py-2"
                        >
                          {player.urlAvatar ? (
                            <img
                              src={player.urlAvatar}
                              alt={player.tagname}
                              className="h-6 w-6 bg-white object-cover"
                            />
                          ) : (
                            <span className="flex h-6 w-6 items-center justify-center bg-white text-[10px] font-semibold">
                              {player.tagname.slice(0, 2).toUpperCase()}
                            </span>
                          )}
                          <span className="text-xs font-medium text-[#11141A]">
                            {player.tagname}
                          </span>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            ))
          )}
        </div>
      )}
    </div>
  );
}
