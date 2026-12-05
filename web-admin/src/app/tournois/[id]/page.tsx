"use client";

import { FormEvent, useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { Plus, Trash2 } from "lucide-react";
import { equipeApi } from "@/features/equipe/equipeApi";
import { jeuApi } from "@/features/jeu/jeuApi";
import { JeuDto } from "@/features/jeu/types";
import { joueurApi } from "@/features/joueur/joueurApi";
import { JoueurDto } from "@/features/joueur/types";
import { matchApi } from "@/features/match/matchApi";
import { MatchDto } from "@/features/match/types";
import { roundApi } from "@/features/round/roundApi";
import { tournoiApi } from "@/features/tournoi/tournoiApi";
import { TournoiDetailDto } from "@/features/tournoi/types";

export default function AdminTournoiDetailPage() {
  const { id } = useParams<{ id: string }>();
  const [tournoi, setTournoi] = useState<TournoiDetailDto | null>(null);
  const [matches, setMatches] = useState<MatchDto[]>([]);
  const [allPlayers, setAllPlayers] = useState<JoueurDto[]>([]);
  const [allGames, setAllGames] = useState<JeuDto[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  // Edition tournoi
  const [editNom, setEditNom] = useState("");
  const [editJeuId, setEditJeuId] = useState("");
  const [editNbEquipes, setEditNbEquipes] = useState(2);
  const [editStatut, setEditStatut] = useState(true);
  const [editDebut, setEditDebut] = useState("");
  const [editFin, setEditFin] = useState("");

  // Equipe
  const [teamName, setTeamName] = useState("");
  const [teamImg, setTeamImg] = useState("");
  const [selectedPlayerByTeam, setSelectedPlayerByTeam] = useState<
    Record<string, string>
  >({});
  const [selectedEventByTeam, setSelectedEventByTeam] = useState<
    Record<string, string>
  >({});

  // Rounds & Matchs
  const [roundNum, setRoundNum] = useState(1);
  const [matchRoundId, setMatchRoundId] = useState("");
  const [matchNum, setMatchNum] = useState(1);
  const [matchEquipeIds, setMatchEquipeIds] = useState<string[]>([]);
  const [scoreDrafts, setScoreDrafts] = useState<Record<string, number>>({});

  const loadAll = useCallback(async () => {
    try {
      const [t, m, p, g] = await Promise.all([
        tournoiApi.getTournament(id),
        matchApi.listMatchesForTournament(id),
        joueurApi.listPlayers(),
        jeuApi.listGames(),
      ]);
      setTournoi(t);
      setMatches(m);
      setAllPlayers(p);
      setAllGames(g);

      setEditNom(t.nom);
      setEditJeuId(t.jeu.id);
      setEditNbEquipes(t.nbEquipes);
      setEditStatut(t.statut);
      setEditDebut(t.dateDebut ?? "");
      setEditFin(t.dateFin ?? "");

      if (t.rounds.length > 0 && !matchRoundId) {
        setMatchRoundId(t.rounds[0].id);
      }
      setRoundNum((t.rounds[t.rounds.length - 1]?.numero ?? 0) + 1);

      const drafts: Record<string, number> = {};
      for (const match of m) {
        for (const part of match.participations) {
          drafts[`${match.id}:${part.equipeId}`] = part.score;
        }
      }
      setScoreDrafts(drafts);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Chargement impossible.");
    }
  }, [id, matchRoundId]);

  useEffect(() => {
    void loadAll();
  }, [loadAll]);

  const notify = (msg: string) => {
    setError(null);
    setMessage(msg);
  };

  const fail = (err: unknown) => {
    setMessage(null);
    setError(err instanceof Error ? err.message : "Opération impossible.");
  };

  if (!tournoi) {
    return (
      <div className="glass-panel-strong p-8 text-sm text-[#5A6270]">
        {error ?? "Chargement du tournoi..."}
      </div>
    );
  }

  const currentGame = allGames.find((g) => g.id === tournoi.jeu.id);
  const gameBaremes = currentGame?.baremes ?? [];

  const handleUpdateTournoi = async (e: FormEvent) => {
    e.preventDefault();
    try {
      await tournoiApi.updateTournament(tournoi.id, {
        nom: editNom,
        jeuId: editJeuId,
        nbEquipes: Number(editNbEquipes),
        statut: editStatut,
        dateDebut: editDebut.trim() || undefined,
        dateFin: editFin.trim() || undefined,
      });
      notify("Tournoi mis à jour.");
      await loadAll();
    } catch (err) {
      fail(err);
    }
  };

  const handleCreateTeam = async (e: FormEvent) => {
    e.preventDefault();
    try {
      await equipeApi.createTeam(tournoi.id, {
        nom: teamName,
        urlImage: teamImg.trim() || undefined,
      });
      setTeamName("");
      setTeamImg("");
      notify("Équipe inscrite.");
      await loadAll();
    } catch (err) {
      fail(err);
    }
  };

  const handleRemoveTeam = async (equipeId: string) => {
    try {
      await equipeApi.removeTeam(tournoi.id, equipeId);
      notify("Équipe retirée.");
      await loadAll();
    } catch (err) {
      fail(err);
    }
  };

  const handleAddPlayer = async (equipeId: string) => {
    const joueurId = selectedPlayerByTeam[equipeId] ?? allPlayers[0]?.id;
    if (!joueurId) return;
    try {
      await equipeApi.addPlayer(tournoi.id, equipeId, joueurId);
      notify("Joueur ajouté à l'équipe.");
      await loadAll();
    } catch (err) {
      fail(err);
    }
  };

  const handleRemovePlayer = async (equipeId: string, joueurId: string) => {
    try {
      await equipeApi.removePlayer(tournoi.id, equipeId, joueurId);
      notify("Joueur retiré de l'équipe.");
      await loadAll();
    } catch (err) {
      fail(err);
    }
  };

  const handleAwardPoints = async (equipeId: string) => {
    const evenementId =
      selectedEventByTeam[equipeId] ?? gameBaremes[0]?.evenementId;
    if (!evenementId) return;
    try {
      await equipeApi.awardEventPoints(tournoi.id, equipeId, evenementId);
      notify("Points de classement attribués.");
      await loadAll();
    } catch (err) {
      fail(err);
    }
  };

  const handleCreateRound = async (e: FormEvent) => {
    e.preventDefault();
    try {
      const updated = await roundApi.createRounds(tournoi.id, [
        { numero: Number(roundNum) },
      ]);
      const lastRound = updated.rounds[updated.rounds.length - 1];
      if (lastRound) setMatchRoundId(lastRound.id);
      notify("Round créé.");
      await loadAll();
    } catch (err) {
      fail(err);
    }
  };

  const handleDeleteRound = async (roundId: string) => {
    try {
      await roundApi.deleteRound(tournoi.id, roundId);
      notify("Round supprimé.");
      await loadAll();
    } catch (err) {
      fail(err);
    }
  };

  const toggleMatchTeam = (equipeId: string) => {
    setMatchEquipeIds((prev) =>
      prev.includes(equipeId)
        ? prev.filter((x) => x !== equipeId)
        : [...prev, equipeId]
    );
  };

  const handleCreateMatch = async (e: FormEvent) => {
    e.preventDefault();
    if (!matchRoundId) return;
    try {
      await matchApi.createMatchInRound(matchRoundId, {
        numero: Number(matchNum),
        equipeIds: matchEquipeIds,
      });
      setMatchEquipeIds([]);
      setMatchNum((n) => n + 1);
      notify("Match créé.");
      await loadAll();
    } catch (err) {
      fail(err);
    }
  };

  const handleDeleteMatch = async (roundId: string, matchId: string) => {
    try {
      await matchApi.deleteMatchInRound(roundId, matchId);
      notify("Match supprimé.");
      await loadAll();
    } catch (err) {
      fail(err);
    }
  };

  const handleUpdateScore = async (matchId: string, equipeId: string) => {
    const score = scoreDrafts[`${matchId}:${equipeId}`] ?? 0;
    try {
      await matchApi.updateMatchScore(tournoi.id, matchId, equipeId, score);
      notify("Score du match enregistré.");
      await loadAll();
    } catch (err) {
      fail(err);
    }
  };

  return (
    <div className="space-y-8">
      <div className="flex items-center gap-2 text-xs font-medium tracking-wider uppercase text-[#5A6270]">
        <Link href="/tournois" className="hover:text-[#11141A]">
          Tournois
        </Link>
        <span>/</span>
        <span className="text-[#11141A]">{tournoi.nom}</span>
      </div>

      {error && (
        <div className="bg-[#FFF1F2] px-5 py-3 text-xs font-medium text-[#E1000F]">
          {error}
        </div>
      )}
      {message && (
        <div className="bg-white px-5 py-3 text-xs font-medium text-[#000091]">
          {message}
        </div>
      )}

      {/* Paramètres généraux du tournoi */}
      <form
        onSubmit={handleUpdateTournoi}
        className="glass-panel-strong grid grid-cols-1 gap-4 p-6 md:grid-cols-3"
      >
        <div className="md:col-span-3">
          <h1 className="text-xl font-semibold text-[#11141A]">
            Configuration du tournoi
          </h1>
        </div>
        <input
          type="text"
          required
          value={editNom}
          onChange={(e) => setEditNom(e.target.value)}
          className="bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
        />
        <select
          value={editJeuId}
          onChange={(e) => setEditJeuId(e.target.value)}
          className="bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
        >
          {allGames.map((g) => (
            <option key={g.id} value={g.id}>
              {g.titre}
            </option>
          ))}
        </select>
        <input
          type="number"
          min={2}
          value={editNbEquipes}
          onChange={(e) => setEditNbEquipes(Number(e.target.value))}
          className="bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
        />
        <input
          type="text"
          value={editDebut}
          onChange={(e) => setEditDebut(e.target.value)}
          placeholder="DD/MM/YYYY"
          className="bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
        />
        <input
          type="text"
          value={editFin}
          onChange={(e) => setEditFin(e.target.value)}
          placeholder="DD/MM/YYYY"
          className="bg-[#F3F4F7] px-4 py-3 text-sm text-[#11141A] focus:bg-white focus:outline-none"
        />
        <div className="flex items-center justify-between bg-[#F3F4F7] px-4 py-3">
          <label className="flex items-center gap-2 text-xs font-medium">
            <input
              type="checkbox"
              checked={editStatut}
              onChange={(e) => setEditStatut(e.target.checked)}
            />
            Actif
          </label>
          <button
            type="submit"
            className="bg-[#11141A] px-4 py-2 text-xs font-semibold uppercase tracking-wider text-white hover:bg-[#000091]"
          >
            Mettre à jour
          </button>
        </div>
      </form>

      {/* Équipes & Joueurs */}
      <section className="glass-panel-strong space-y-6 p-6">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h2 className="text-sm font-semibold uppercase tracking-wider text-[#11141A]">
            Équipes inscrites ({tournoi.equipes.length} / {tournoi.nbEquipes})
          </h2>
        </div>

        <form
          onSubmit={handleCreateTeam}
          className="grid grid-cols-1 gap-3 md:grid-cols-3"
        >
          <input
            type="text"
            required
            value={teamName}
            onChange={(e) => setTeamName(e.target.value)}
            placeholder="Nom de la nouvelle équipe"
            className="bg-[#F3F4F7] px-4 py-3 text-sm focus:bg-white focus:outline-none"
          />
          <input
            type="text"
            value={teamImg}
            onChange={(e) => setTeamImg(e.target.value)}
            placeholder="URL du logo (vide = générée par seed)"
            className="bg-[#F3F4F7] px-4 py-3 text-sm focus:bg-white focus:outline-none"
          />
          <button
            type="submit"
            className="flex items-center justify-center gap-2 bg-[#11141A] px-5 py-3 text-xs font-semibold uppercase tracking-wider text-white hover:bg-[#000091]"
          >
            <Plus className="h-3.5 w-3.5" />
            Inscrire l&apos;équipe
          </button>
        </form>

        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          {tournoi.equipes.map((team) => (
            <div key={team.id} className="bg-white p-5 space-y-4">
              <div className="flex items-start justify-between gap-3">
                <div className="flex items-center gap-3">
                  {team.urlImage && (
                    <img
                      src={team.urlImage}
                      alt={team.nom}
                      className="h-10 w-10 shrink-0 bg-[#F3F4F7] object-cover"
                    />
                  )}
                  <div>
                    <h3 className="text-base font-semibold text-[#11141A]">
                      {team.nom}
                    </h3>
                    <p className="text-xs font-medium text-[#000091]">
                      {team.points} pts classement
                    </p>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => void handleRemoveTeam(team.id)}
                  className="bg-[#F2F4F8] p-2 text-[#E1000F] hover:bg-[#E1000F] hover:text-white"
                  aria-label="Retirer l'équipe"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>

              {/* Joueurs de l'équipe */}
              <div className="space-y-2">
                <div className="flex flex-wrap gap-1.5">
                  {team.joueurs.map((p) => (
                    <span
                      key={p.id}
                      className="inline-flex items-center gap-2 bg-[#F3F4F7] px-2.5 py-1 text-xs"
                    >
                      {p.tagname}
                      <button
                        type="button"
                        onClick={() => void handleRemovePlayer(team.id, p.id)}
                        className="text-[#E1000F]"
                      >
                        ×
                      </button>
                    </span>
                  ))}
                </div>

                {allPlayers.length > 0 && (
                  <div className="flex gap-2">
                    <select
                      value={selectedPlayerByTeam[team.id] ?? allPlayers[0].id}
                      onChange={(e) =>
                        setSelectedPlayerByTeam((prev) => ({
                          ...prev,
                          [team.id]: e.target.value,
                        }))
                      }
                      className="flex-1 bg-[#F3F4F7] px-3 py-2 text-xs focus:outline-none"
                    >
                      {allPlayers.map((p) => (
                        <option key={p.id} value={p.id}>
                          {p.tagname}
                        </option>
                      ))}
                    </select>
                    <button
                      type="button"
                      onClick={() => void handleAddPlayer(team.id)}
                      className="bg-[#11141A] px-3 py-2 text-[11px] font-semibold uppercase tracking-wider text-white hover:bg-[#000091]"
                    >
                      + Joueur
                    </button>
                  </div>
                )}
              </div>

              {/* Attribution de points via barème */}
              {gameBaremes.length > 0 && (
                <div className="flex gap-2 bg-[#F6F7FA] p-2.5">
                  <select
                    value={
                      selectedEventByTeam[team.id] ??
                      gameBaremes[0].evenementId
                    }
                    onChange={(e) =>
                      setSelectedEventByTeam((prev) => ({
                        ...prev,
                        [team.id]: e.target.value,
                      }))
                    }
                    className="flex-1 bg-white px-2.5 py-1.5 text-xs focus:outline-none"
                  >
                    {gameBaremes.map((b) => (
                      <option key={b.evenementId} value={b.evenementId}>
                        {b.libelle} ({b.points >= 0 ? `+${b.points}` : b.points}{" "}
                        pts)
                      </option>
                    ))}
                  </select>
                  <button
                    type="button"
                    onClick={() => void handleAwardPoints(team.id)}
                    className="bg-[#000091] px-3 py-1.5 text-[11px] font-semibold uppercase tracking-wider text-white"
                  >
                    Attribuer
                  </button>
                </div>
              )}
            </div>
          ))}
        </div>
      </section>

      {/* Rounds & Matchs & Scores en direct */}
      <section className="glass-panel-strong space-y-6 p-6">
        <h2 className="text-sm font-semibold uppercase tracking-wider text-[#11141A]">
          Rounds, Matchs &amp; Scores en direct
        </h2>

        <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
          {/* Créer un round */}
          <form onSubmit={handleCreateRound} className="bg-white p-5 space-y-3">
            <h3 className="text-xs font-semibold uppercase tracking-wider text-[#5A6270]">
              Ajouter un round
            </h3>
            <div className="flex gap-2">
              <input
                type="number"
                min={1}
                required
                value={roundNum}
                onChange={(e) => setRoundNum(Number(e.target.value))}
                className="w-28 bg-[#F3F4F7] px-3 py-2.5 text-sm focus:outline-none"
              />
              <button
                type="submit"
                className="bg-[#11141A] px-4 py-2.5 text-xs font-semibold uppercase tracking-wider text-white hover:bg-[#000091]"
              >
                Créer le round
              </button>
            </div>
            <div className="flex flex-wrap gap-2 pt-2">
              {tournoi.rounds.map((r) => (
                <div
                  key={r.id}
                  className="flex items-center gap-2 bg-[#F3F4F7] px-3 py-1.5 text-xs"
                >
                  <span className="font-semibold">Round {r.numero}</span>
                  <button
                    type="button"
                    onClick={() => void handleDeleteRound(r.id)}
                    className="text-[#E1000F]"
                  >
                    ×
                  </button>
                </div>
              ))}
            </div>
          </form>

          {/* Créer un match */}
          <form onSubmit={handleCreateMatch} className="bg-white p-5 space-y-3">
            <h3 className="text-xs font-semibold uppercase tracking-wider text-[#5A6270]">
              Créer un match dans un round
            </h3>
            <div className="grid grid-cols-2 gap-2">
              <select
                value={matchRoundId}
                onChange={(e) => setMatchRoundId(e.target.value)}
                className="bg-[#F3F4F7] px-3 py-2.5 text-xs focus:outline-none"
              >
                {tournoi.rounds.map((r) => (
                  <option key={r.id} value={r.id}>
                    Round {r.numero}
                  </option>
                ))}
              </select>
              <input
                type="number"
                min={1}
                required
                value={matchNum}
                onChange={(e) => setMatchNum(Number(e.target.value))}
                placeholder="N° match"
                className="bg-[#F3F4F7] px-3 py-2.5 text-xs focus:outline-none"
              />
            </div>

            <div className="flex flex-wrap gap-1.5">
              {tournoi.equipes.map((t) => {
                const selected = matchEquipeIds.includes(t.id);
                return (
                  <button
                    key={t.id}
                    type="button"
                    onClick={() => toggleMatchTeam(t.id)}
                    className={`px-3 py-1.5 text-xs font-medium ${
                      selected
                        ? "bg-[#000091] text-white"
                        : "bg-[#F3F4F7] text-[#11141A]"
                    }`}
                  >
                    {t.nom}
                  </button>
                );
              })}
            </div>

            <button
              type="submit"
              disabled={tournoi.rounds.length === 0 || matchEquipeIds.length < 2}
              className="bg-[#11141A] px-4 py-2.5 text-xs font-semibold uppercase tracking-wider text-white hover:bg-[#000091] disabled:opacity-40"
            >
              Créer le match (2+ équipes)
            </button>
          </form>
        </div>

        {/* Saisie des scores en direct */}
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          {matches.map((match) => {
            const roundObj = tournoi.rounds.find((r) => r.id === match.roundId);
            return (
              <div key={match.id} className="bg-white p-5 space-y-3">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-semibold uppercase tracking-wider text-[#5A6270]">
                    Round {roundObj?.numero ?? "?"} — Match #{match.numero}
                  </span>
                  <button
                    type="button"
                    onClick={() =>
                      void handleDeleteMatch(match.roundId, match.id)
                    }
                    className="text-[#E1000F]"
                    aria-label="Supprimer le match"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>

                <div className="space-y-2">
                  {match.participations.map((p) => {
                    const key = `${match.id}:${p.equipeId}`;
                    return (
                      <div
                        key={p.equipeId}
                        className="flex items-center justify-between gap-2 bg-[#F3F4F7] px-3 py-2"
                      >
                        <span className="text-xs font-semibold text-[#11141A]">
                          {p.equipeNom}
                        </span>
                        <div className="flex items-center gap-1.5">
                          <input
                            type="number"
                            min={0}
                            value={scoreDrafts[key] ?? p.score}
                            onChange={(e) =>
                              setScoreDrafts((prev) => ({
                                ...prev,
                                [key]: Number(e.target.value),
                              }))
                            }
                            className="w-16 bg-white px-2 py-1 text-center text-xs font-semibold tabular-nums focus:outline-none"
                          />
                          <button
                            type="button"
                            onClick={() =>
                              void handleUpdateScore(match.id, p.equipeId)
                            }
                            className="bg-[#11141A] px-3 py-1 text-[10px] font-semibold uppercase tracking-wider text-white hover:bg-[#000091]"
                          >
                            OK
                          </button>
                        </div>
                      </div>
                    );
                  })}
                </div>
              </div>
            );
          })}
        </div>
      </section>
    </div>
  );
}
