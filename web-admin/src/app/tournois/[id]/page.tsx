"use client";

import { FormEvent, useCallback, useEffect, useRef, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import {
  ArrowRight,
  Check,
  ChevronDown,
  ChevronUp,
  ListOrdered,
  Play,
  Plus,
  Settings,
  Swords,
  Trash2,
  Trophy,
  Users,
} from "lucide-react";
import { CustomCheckbox } from "@/components/CustomCheckbox";
import { CustomDatePicker } from "@/components/CustomDatePicker";
import { CustomSelect } from "@/components/CustomSelect";
import { equipeApi } from "@/features/equipe/equipeApi";
import { EquipeDto } from "@/features/equipe/types";
import { jeuApi } from "@/features/jeu/jeuApi";
import { JeuDto } from "@/features/jeu/types";
import { joueurApi } from "@/features/joueur/joueurApi";
import { JoueurDto } from "@/features/joueur/types";
import { matchApi } from "@/features/match/matchApi";
import { MatchDto } from "@/features/match/types";
import { roundApi } from "@/features/round/roundApi";
import { TournamentTemplateGenerator } from "@/features/tournoi/components/TournamentTemplateGenerator";
import { tournoiApi } from "@/features/tournoi/tournoiApi";
import {
  TournoiDetailDto,
  TournoiTemplateType,
} from "@/features/tournoi/types";
import { frToIsoDate, isoToFrDate } from "@/features/tournoi/utils/dateFormat";
import {
  TOURNAMENT_TEMPLATES,
  generateNextTournamentRound,
} from "@/features/tournoi/utils/tournamentGenerator";

type AdminStep = 1 | 2 | 3 | 4;

export default function AdminTournoiDetailPage() {
  const { id } = useParams<{ id: string }>();
  const [tournoi, setTournoi] = useState<TournoiDetailDto | null>(null);
  const [matches, setMatches] = useState<MatchDto[]>([]);
  const [allPlayers, setAllPlayers] = useState<JoueurDto[]>([]);
  const [allGames, setAllGames] = useState<JeuDto[]>([]);
  const [selectedTemplate, setSelectedTemplate] =
    useState<TournoiTemplateType>("SINGLE_ELIMINATION");
  const [selectedBestOf, setSelectedBestOf] = useState<number | undefined>(
    undefined
  );
  const [champion, setChampion] = useState<EquipeDto | null>(null);

  const [activeStep, setActiveStep] = useState<AdminStep>(1);
  const initialStepSet = useRef(false);
  const [activeRoundId, setActiveRoundId] = useState<string>("ALL");
  const [showManualMode, setShowManualMode] = useState(false);

  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  // Edition tournoi (Étape 4)
  const [editNom, setEditNom] = useState("");
  const [editJeuId, setEditJeuId] = useState("");
  const [editNbEquipes, setEditNbEquipes] = useState(2);
  const [editStatut, setEditStatut] = useState(true);
  const [editDebutIso, setEditDebutIso] = useState("");
  const [editFinIso, setEditFinIso] = useState("");

  // Équipe (Étape 1)
  const [teamName, setTeamName] = useState("");
  const [teamImg, setTeamImg] = useState("");
  const [selectedPlayerByTeam, setSelectedPlayerByTeam] = useState<
    Record<string, string>
  >({});

  // Barème (Étape 4)
  const [selectedEventByTeam, setSelectedEventByTeam] = useState<
    Record<string, string>
  >({});

  // Rounds & Matchs manuels (accordéon avancé Étape 2)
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
      setEditDebutIso(frToIsoDate(t.dateDebut));
      setEditFinIso(frToIsoDate(t.dateFin));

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

      if (!initialStepSet.current) {
        initialStepSet.current = true;
        if (t.rounds.length > 0) {
          setActiveStep(3);
          setActiveRoundId(t.rounds[t.rounds.length - 1].id);
        } else if (t.equipes.length >= 2) {
          setActiveStep(2);
        } else {
          setActiveStep(1);
        }
      }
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
  const currentTemplateInfo = TOURNAMENT_TEMPLATES.find(
    (t) => t.type === selectedTemplate
  );
  const sortedEquipesByPoints = [...tournoi.equipes].sort(
    (a, b) => b.points - a.points || a.nom.localeCompare(b.nom)
  );
  const assignedPlayerIds = new Set(
    tournoi.equipes.flatMap((eq) => eq.joueurs.map((p) => p.id))
  );
  const availablePlayers = allPlayers.filter(
    (p) => !assignedPlayerIds.has(p.id)
  );

  const handleToggleStatut = async () => {
    try {
      await tournoiApi.updateTournament(tournoi.id, { statut: !tournoi.statut });
      notify(tournoi.statut ? "Tournoi passé en inactif." : "Tournoi activé.");
      await loadAll();
    } catch (err) {
      fail(err);
    }
  };

  const handleUpdateTournoi = async (e: FormEvent) => {
    e.preventDefault();
    try {
      await tournoiApi.updateTournament(tournoi.id, {
        nom: editNom,
        jeuId: editJeuId,
        nbEquipes: Number(editNbEquipes),
        statut: editStatut,
        dateDebut: isoToFrDate(editDebutIso),
        dateFin: isoToFrDate(editFinIso),
      });
      notify("Paramètres du tournoi enregistrés.");
      await loadAll();
    } catch (err) {
      fail(err);
    }
  };

  const handleCreateTeam = async (e: FormEvent) => {
    e.preventDefault();
    const trimmedName = teamName.trim();
    if (!trimmedName) {
      fail(new Error("Le nom de l'équipe est requis."));
      return;
    }
    if (
      tournoi.equipes.some(
        (eq) => eq.nom.trim().toLowerCase() === trimmedName.toLowerCase()
      )
    ) {
      fail(
        new Error(
          `Une équipe porte déjà le nom « ${trimmedName} » dans ce tournoi.`
        )
      );
      return;
    }
    try {
      await equipeApi.createTeam(tournoi.id, {
        nom: trimmedName,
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
    const picked = selectedPlayerByTeam[equipeId];
    const joueurId = availablePlayers.some((p) => p.id === picked)
      ? picked
      : availablePlayers[0]?.id;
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
      if (activeRoundId === roundId) setActiveRoundId("ALL");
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

  const handleUpdateScore = async (
    matchId: string,
    equipeId: string,
    overrideScore?: number
  ) => {
    const score =
      overrideScore !== undefined
        ? Math.max(0, overrideScore)
        : Math.max(0, scoreDrafts[`${matchId}:${equipeId}`] ?? 0);
    try {
      await matchApi.updateMatchScore(tournoi.id, matchId, equipeId, score);
      notify("Score du match enregistré.");
      await loadAll();
    } catch (err) {
      fail(err);
    }
  };

  const handleNextRoundFromMatches = async () => {
    try {
      const result = await generateNextTournamentRound(tournoi, matches, {
        template: selectedTemplate,
        bestOf: selectedBestOf,
      });
      if (result.tournamentFinished && result.champion) {
        setChampion(result.champion);
      } else if (result.tournoi.rounds.length > 0) {
        setActiveRoundId(
          result.tournoi.rounds[result.tournoi.rounds.length - 1].id
        );
      }
      notify(result.message);
      await loadAll();
    } catch (err) {
      fail(err);
    }
  };

  const displayedMatches =
    activeRoundId === "ALL"
      ? matches
      : matches.filter((m) => m.roundId === activeRoundId);

  const stepsNav: Array<{
    id: AdminStep;
    title: string;
    subtitle: string;
    done: boolean;
    icon: typeof Users;
  }> = [
    {
      id: 1,
      title: "1. Équipes",
      subtitle: `${tournoi.equipes.length} / ${tournoi.nbEquipes} inscrites`,
      done: tournoi.equipes.length >= 2,
      icon: Users,
    },
    {
      id: 2,
      title: "2. Structure",
      subtitle:
        tournoi.rounds.length > 0
          ? `${tournoi.rounds.length} round(s)`
          : "À générer",
      done: tournoi.rounds.length > 0,
      icon: Play,
    },
    {
      id: 3,
      title: "3. Matchs & Scores",
      subtitle: `${matches.length} match(s)`,
      done: Boolean(champion),
      icon: Swords,
    },
    {
      id: 4,
      title: "4. Classement & Infos",
      subtitle: "Points & paramètres",
      done: false,
      icon: Settings,
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex min-w-0 items-center gap-2 text-xs font-medium tracking-wider uppercase text-[#5A6270]">
        <Link href="/tournois" className="inline-flex min-h-11 shrink-0 items-center hover:text-[#11141A]">
          Tournois
        </Link>
        <span>/</span>
        <span className="truncate text-[#11141A]">{tournoi.nom}</span>
      </div>

      {/* En-tête synthétique du tournoi */}
      <header className="glass-panel-strong space-y-5 p-4 sm:p-6">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div className="min-w-0 space-y-2">
            <div className="flex flex-wrap items-center gap-2">
              <button
                type="button"
                onClick={() => void handleToggleStatut()}
                className={`px-3 py-1 text-[10px] font-semibold uppercase tracking-widest ${
                  tournoi.statut
                    ? "bg-[#000091] text-white"
                    : "bg-[#E9ECF2] text-[#49505C]"
                }`}
              >
                {tournoi.statut ? "Actif" : "Inactif"}
              </button>
              <span className="bg-[#F3F4F7] px-3 py-1 text-[10px] font-semibold uppercase tracking-wider text-[#11141A]">
                {tournoi.jeu.titre}
              </span>
              {selectedBestOf && (
                <span className="bg-[#11141A] px-3 py-1 text-[10px] font-semibold uppercase tracking-wider text-white">
                  BO{selectedBestOf} • Premier à {Math.ceil(selectedBestOf / 2)}
                </span>
              )}
            </div>
            <h1 className="break-words text-xl font-semibold text-[#11141A] sm:text-2xl">
              {tournoi.nom}
            </h1>
            <p className="text-xs text-[#5A6270]">
              {tournoi.equipes.length} / {tournoi.nbEquipes} équipes
              {tournoi.dateDebut
                ? ` · Du ${tournoi.dateDebut}${tournoi.dateFin ? ` au ${tournoi.dateFin}` : ""}`
                : ""}
            </p>
          </div>
        </div>

        {/* Navigation guidée en 4 étapes */}
        <nav
          aria-label="Étapes de gestion du tournoi"
          className="grid grid-cols-2 gap-2 lg:grid-cols-4"
        >
          {stepsNav.map((s) => {
            const Icon = s.icon;
            const active = activeStep === s.id;
            return (
              <button
                key={s.id}
                type="button"
                onClick={() => setActiveStep(s.id)}
                className={`flex min-w-0 items-center gap-2 px-3 py-3 text-left transition-colors sm:gap-3 sm:px-4 ${
                  active
                    ? "bg-[#11141A] text-white"
                    : "bg-[#F3F4F7] text-[#11141A] hover:bg-white"
                }`}
              >
                <span
                  className={`flex h-7 w-7 shrink-0 items-center justify-center text-xs font-semibold ${
                    active
                      ? "bg-[#000091] text-white"
                      : s.done
                        ? "bg-[#000091] text-white"
                        : "bg-white text-[#5A6270]"
                  }`}
                >
                  {s.done && !active ? (
                    <Check className="h-3.5 w-3.5" />
                  ) : (
                    <Icon className="h-3.5 w-3.5" />
                  )}
                </span>
                <div className="min-w-0">
                  <p className="truncate text-xs font-semibold">{s.title}</p>
                  <p
                    className={`truncate text-[11px] ${
                      active ? "text-white/75" : "text-[#5A6270]"
                    }`}
                  >
                    {s.subtitle}
                  </p>
                </div>
              </button>
            );
          })}
        </nav>
      </header>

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
      {champion && (
        <div className="flex items-center gap-3 bg-[#000091] px-4 py-4 text-sm sm:px-6 font-semibold text-white">
          <Trophy className="h-5 w-5" />
          Vainqueur du tournoi : {champion.nom}
        </div>
      )}

      {/* ÉTAPE 1 : ÉQUIPES & JOUEURS */}
      {activeStep === 1 && (
        <section className="glass-panel-strong space-y-6 p-4 sm:p-6">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="text-base font-semibold text-[#11141A]">
                Inscrire les équipes et leurs joueurs
              </h2>
              <p className="text-xs text-[#5A6270]">
                Minimum 2 équipes requises pour lancer la génération de
                l&apos;arbre ou des poules.
              </p>
            </div>
            {tournoi.equipes.length >= 2 && (
              <button
                type="button"
                onClick={() => setActiveStep(2)}
                className="flex items-center gap-2 bg-[#000091] px-4 py-2.5 text-xs font-semibold uppercase tracking-wider text-white hover:bg-[#11141A]"
              >
                Passer au choix du format
                <ArrowRight className="h-3.5 w-3.5" />
              </button>
            )}
          </div>

          {/* Barre de progression capacité */}
          <div className="space-y-1.5">
            <div className="flex justify-between text-xs font-medium text-[#5A6270]">
              <span>Inscriptions</span>
              <span className="tabular-nums text-[#11141A]">
                {tournoi.equipes.length} / {tournoi.nbEquipes} équipes
              </span>
            </div>
            <div className="h-2 w-full bg-[#E9ECF2]">
              <div
                className="h-2 bg-[#000091] transition-all"
                style={{
                  width: `${Math.min(
                    100,
                    Math.round(
                      (tournoi.equipes.length / Math.max(1, tournoi.nbEquipes)) *
                        100
                    )
                  )}%`,
                }}
              />
            </div>
          </div>

          <form
            onSubmit={handleCreateTeam}
            className="grid grid-cols-1 gap-3 bg-white/80 p-4 md:grid-cols-3"
          >
            <input
              type="text"
              required
              value={teamName}
              onChange={(e) => setTeamName(e.target.value)}
              placeholder="Nom de la nouvelle équipe *"
              className="bg-[#F3F4F7] px-4 py-3 text-sm focus:bg-white focus:outline-none"
            />
            <input
              type="text"
              value={teamImg}
              onChange={(e) => setTeamImg(e.target.value)}
              placeholder="Logo (optionnel — généré par seed si vide)"
              className="bg-[#F3F4F7] px-4 py-3 text-sm focus:bg-white focus:outline-none"
            />
            <button
              type="submit"
              disabled={tournoi.equipes.length >= tournoi.nbEquipes}
              className="flex items-center justify-center gap-2 bg-[#11141A] px-5 py-3 text-xs font-semibold uppercase tracking-wider text-white hover:bg-[#000091] disabled:opacity-40"
            >
              <Plus className="h-3.5 w-3.5" />
              Inscrire l&apos;équipe
            </button>
          </form>

          {tournoi.equipes.length === 0 ? (
            <div className="bg-white/60 p-8 text-center text-xs text-[#5A6270]">
              Aucune équipe inscrite pour le moment.
            </div>
          ) : (
            <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
              {tournoi.equipes.map((team) => (
                <div key={team.id} className="space-y-4 bg-white p-4 sm:p-5">
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex min-w-0 items-center gap-3">
                      {team.urlImage && (
                        <img
                          src={team.urlImage}
                          alt={team.nom}
                          className="h-10 w-10 shrink-0 bg-[#F3F4F7] object-cover"
                        />
                      )}
                      <div className="min-w-0">
                        <h3 className="break-words text-base font-semibold text-[#11141A]">
                          {team.nom}
                        </h3>
                        <p className="text-xs font-medium text-[#000091]">
                          {team.joueurs.length} joueur(s) · {team.points} pts
                        </p>
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={() => void handleRemoveTeam(team.id)}
                      className="flex shrink-0 items-center justify-center bg-[#F2F4F8] p-2 text-[#E1000F] hover:bg-[#E1000F] hover:text-white"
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
                            onClick={() =>
                              void handleRemovePlayer(team.id, p.id)
                            }
                            className="text-[#E1000F]"
                            aria-label={`Retirer ${p.tagname} de l'équipe`}
                          >
                            ×
                          </button>
                        </span>
                      ))}
                    </div>

                    {allPlayers.length > 0 &&
                      (availablePlayers.length > 0 ? (
                        <div className="flex gap-2">
                          <CustomSelect
                            size="sm"
                            variant="muted"
                            className="min-w-0 flex-1"
                            value={
                              availablePlayers.some(
                                (p) => p.id === selectedPlayerByTeam[team.id]
                              )
                                ? selectedPlayerByTeam[team.id]
                                : availablePlayers[0].id
                            }
                            onChange={(val) =>
                              setSelectedPlayerByTeam((prev) => ({
                                ...prev,
                                [team.id]: val,
                              }))
                            }
                            options={availablePlayers.map((p) => ({
                              value: p.id,
                              label: p.tagname,
                            }))}
                          />
                          <button
                            type="button"
                            onClick={() => void handleAddPlayer(team.id)}
                            className="bg-[#11141A] px-3 py-2 text-[11px] font-semibold uppercase tracking-wider text-white hover:bg-[#000091]"
                          >
                            + Joueur
                          </button>
                        </div>
                      ) : (
                        <p className="text-xs text-[#5A6270]">
                          Tous les joueurs disponibles sont déjà affectés à une
                          équipe de ce tournoi.
                        </p>
                      ))}
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>
      )}

      {/* ÉTAPE 2 : FORMAT & GÉNÉRATION (+ Mode manuel replié) */}
      {activeStep === 2 && (
        <div className="space-y-4">
          <TournamentTemplateGenerator
            tournoi={tournoi}
            matches={matches}
            templates={TOURNAMENT_TEMPLATES}
            selectedTemplate={selectedTemplate}
            onTemplateChange={setSelectedTemplate}
            selectedBestOf={selectedBestOf}
            onBestOfChange={setSelectedBestOf}
            onGenerated={async (result) => {
              if (result.tournamentFinished && result.champion) {
                setChampion(result.champion);
              }
              notify(result.message);
              await loadAll();
              if (result.roundsCreated > 0 && result.tournoi.rounds.length > 0) {
                setActiveRoundId(
                  result.tournoi.rounds[result.tournoi.rounds.length - 1].id
                );
                setActiveStep(3);
              }
            }}
            onError={fail}
          />

          {/* Accordéon mode manuel avancé */}
          <div className="glass-panel-strong">
            <button
              type="button"
              onClick={() => setShowManualMode((v) => !v)}
              className="flex w-full items-center justify-between px-4 py-4 text-left text-xs font-semibold uppercase sm:px-6 tracking-wider text-[#5A6270] hover:text-[#11141A]"
            >
              <span>
                Mode manuel avancé (ajouter des rounds ou matchs à la main)
              </span>
              {showManualMode ? (
                <ChevronUp className="h-4 w-4" />
              ) : (
                <ChevronDown className="h-4 w-4" />
              )}
            </button>

            {showManualMode && (
              <div className="grid grid-cols-1 gap-4 px-4 pb-4 sm:gap-6 sm:px-6 sm:pb-6 lg:grid-cols-2">
                <form
                  onSubmit={handleCreateRound}
                  className="space-y-3 bg-white p-4 sm:p-5"
                >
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

                <form
                  onSubmit={handleCreateMatch}
                  className="space-y-3 bg-white p-4 sm:p-5"
                >
                  <h3 className="text-xs font-semibold uppercase tracking-wider text-[#5A6270]">
                    Créer un match dans un round
                  </h3>
                  <div className="grid grid-cols-2 gap-2">
                    <CustomSelect
                      size="sm"
                      variant="muted"
                      value={matchRoundId}
                      onChange={setMatchRoundId}
                      placeholder="Choisir un round"
                      options={tournoi.rounds.map((r) => ({
                        value: r.id,
                        label: `Round ${r.numero}`,
                      }))}
                    />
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
                    disabled={
                      tournoi.rounds.length === 0 || matchEquipeIds.length < 2
                    }
                    className="bg-[#11141A] px-4 py-2.5 text-xs font-semibold uppercase tracking-wider text-white hover:bg-[#000091] disabled:opacity-40"
                  >
                    Créer le match (2+ équipes)
                  </button>
                </form>
              </div>
            )}
          </div>
        </div>
      )}

      {/* ÉTAPE 3 : MATCHS & SCORES EN DIRECT */}
      {activeStep === 3 && (
        <section className="glass-panel-strong space-y-6 p-4 sm:p-6">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="text-base font-semibold text-[#11141A]">
                Matchs &amp; Saisie des scores
              </h2>
              <p className="text-xs text-[#5A6270]">
                Enregistrez les scores des matchs en cours puis passez au round
                suivant.
              </p>
            </div>

            {currentTemplateInfo?.supportsNextRound &&
              tournoi.rounds.length > 0 && (
                <button
                  type="button"
                  onClick={() => void handleNextRoundFromMatches()}
                  className="flex items-center gap-2 bg-[#000091] px-4 py-2.5 text-xs font-semibold uppercase tracking-wider text-white hover:bg-[#11141A]"
                >
                  Générer le round suivant ({currentTemplateInfo.label})
                  <ArrowRight className="h-3.5 w-3.5" />
                </button>
              )}
          </div>

          {tournoi.rounds.length === 0 ? (
            <div className="bg-white/75 p-10 text-center space-y-3">
              <p className="text-sm text-[#5A6270]">
                Aucun round généré pour le moment.
              </p>
              <button
                type="button"
                onClick={() => setActiveStep(2)}
                className="bg-[#000091] px-4 py-2.5 text-xs font-semibold uppercase tracking-wider text-white"
              >
                Configurer le format à l&apos;étape 2
              </button>
            </div>
          ) : (
            <>
              {/* Filtre par round */}
              <div className="flex flex-wrap gap-1.5 bg-white/65 p-1.5">
                <button
                  type="button"
                  onClick={() => setActiveRoundId("ALL")}
                  className={`px-3.5 py-2 text-xs font-semibold uppercase tracking-wider ${
                    activeRoundId === "ALL"
                      ? "bg-[#11141A] text-white"
                      : "text-[#5A6270] hover:bg-white hover:text-[#11141A]"
                  }`}
                >
                  Tous ({matches.length})
                </button>
                {tournoi.rounds.map((r) => (
                  <button
                    key={r.id}
                    type="button"
                    onClick={() => setActiveRoundId(r.id)}
                    className={`px-3.5 py-2 text-xs font-semibold uppercase tracking-wider ${
                      activeRoundId === r.id
                        ? "bg-[#000091] text-white"
                        : "text-[#5A6270] hover:bg-white hover:text-[#11141A]"
                    }`}
                  >
                    Round {r.numero} ({r.matchIds.length})
                  </button>
                ))}
              </div>

              {displayedMatches.length === 0 ? (
                <div className="bg-white/65 p-8 text-center text-xs text-[#5A6270]">
                  Aucun match dans cette sélection.
                </div>
              ) : (
                <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
                  {displayedMatches.map((match) => {
                    const roundObj = tournoi.rounds.find(
                      (r) => r.id === match.roundId
                    );
                    const maxScore = Math.max(
                      ...match.participations.map((p) => p.score),
                      0
                    );
                    const hasUniqueWinner =
                      match.participations.filter((p) => p.score === maxScore)
                        .length === 1 && maxScore > 0;

                    return (
                      <div key={match.id} className="space-y-3 bg-white p-4 sm:p-5">
                        <div className="flex items-center justify-between">
                          <span className="text-xs font-semibold uppercase tracking-wider text-[#5A6270]">
                            Round {roundObj?.numero ?? "?"} — Match #
                            {match.numero}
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
                            const isLeader =
                              hasUniqueWinner && p.score === maxScore;
                            return (
                              <div
                                key={p.equipeId}
                                className={`flex flex-wrap items-center justify-between gap-2 px-3 py-2 sm:flex-nowrap ${
                                  isLeader
                                    ? "bg-[#11141A] text-white"
                                    : "bg-[#F3F4F7] text-[#11141A]"
                                }`}
                              >
                                <span className="w-full min-w-0 break-words text-xs font-semibold sm:w-auto sm:truncate">
                                  {p.equipeNom}
                                </span>
                                <div className="ml-auto flex shrink-0 items-center gap-1">
                                  <button
                                    type="button"
                                    onClick={() =>
                                      void handleUpdateScore(
                                        match.id,
                                        p.equipeId,
                                        (scoreDrafts[key] ?? p.score) - 1
                                      )
                                    }
                                    className="bg-white/90 px-2 py-1 text-[10px] font-semibold text-[#11141A] hover:bg-[#E9ECF2]"
                                  >
                                    -1
                                  </button>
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
                                    className="w-14 bg-white px-2 py-1 text-center text-xs font-semibold tabular-nums text-[#11141A] focus:outline-none"
                                  />
                                  <button
                                    type="button"
                                    onClick={() =>
                                      void handleUpdateScore(
                                        match.id,
                                        p.equipeId,
                                        (scoreDrafts[key] ?? p.score) + 1
                                      )
                                    }
                                    className="bg-[#E9ECF2] px-2 py-1 text-[10px] font-semibold text-[#11141A] hover:bg-[#000091] hover:text-white"
                                  >
                                    +1
                                  </button>
                                  <button
                                    type="button"
                                    onClick={() =>
                                      void handleUpdateScore(
                                        match.id,
                                        p.equipeId
                                      )
                                    }
                                    className="bg-[#000091] px-2.5 py-1 text-[10px] font-semibold uppercase tracking-wider text-white"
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
              )}
            </>
          )}
        </section>
      )}

      {/* ÉTAPE 4 : CLASSEMENT, BARÈMES & PARAMÈTRES GÉNÉRAUX */}
      {activeStep === 4 && (
        <div className="space-y-6">
          {/* Classement et attribution de points */}
          <section className="glass-panel-strong space-y-4 p-4 sm:p-6">
            <div className="flex items-center gap-2">
              <ListOrdered className="h-4 w-4 text-[#000091]" />
              <h2 className="text-base font-semibold text-[#11141A]">
                Classement &amp; Points par barème ({tournoi.jeu.titre})
              </h2>
            </div>

            {sortedEquipesByPoints.length === 0 ? (
              <p className="text-xs text-[#5A6270]">
                Aucune équipe inscrite.
              </p>
            ) : (
              <div className="space-y-2">
                {sortedEquipesByPoints.map((team, idx) => (
                  <div
                    key={team.id}
                    className="flex flex-wrap items-center justify-between gap-3 bg-white px-4 py-3"
                  >
                    <div className="flex items-center gap-3">
                      <span className="w-7 text-xs font-semibold tabular-nums text-[#000091]">
                        #{idx + 1}
                      </span>
                      {team.urlImage && (
                        <img
                          src={team.urlImage}
                          alt={team.nom}
                          className="h-8 w-8 bg-[#F3F4F7] object-cover"
                        />
                      )}
                      <div>
                        <p className="text-sm font-semibold text-[#11141A]">
                          {team.nom}
                        </p>
                        <p className="text-xs font-medium text-[#000091]">
                          {team.points} pts classement
                        </p>
                      </div>
                    </div>

                    {gameBaremes.length > 0 && (
                      <div className="flex w-full items-center gap-2 sm:w-auto">
                        <CustomSelect
                          size="sm"
                          variant="muted"
                          className="min-w-0 flex-1 sm:min-w-44"
                          value={
                            selectedEventByTeam[team.id] ??
                            gameBaremes[0].evenementId
                          }
                          onChange={(val) =>
                            setSelectedEventByTeam((prev) => ({
                              ...prev,
                              [team.id]: val,
                            }))
                          }
                          options={gameBaremes.map((b) => ({
                            value: b.evenementId,
                            label: `${b.libelle} (${
                              b.points >= 0 ? `+${b.points}` : b.points
                            } pts)`,
                          }))}
                        />
                        <button
                          type="button"
                          onClick={() => void handleAwardPoints(team.id)}
                          className="bg-[#000091] px-3 py-2 text-[11px] font-semibold uppercase tracking-wider text-white"
                        >
                          Attribuer
                        </button>
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}
          </section>

          {/* Paramètres généraux avec labels clairs et date pickers */}
          <form
            onSubmit={handleUpdateTournoi}
            className="glass-panel-strong grid grid-cols-1 gap-4 p-4 sm:p-6 md:grid-cols-3"
          >
            <div className="md:col-span-3">
              <h2 className="text-base font-semibold text-[#11141A]">
                Paramètres généraux du tournoi
              </h2>
            </div>

            <div className="space-y-1.5">
              <label className="block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
                Nom du tournoi
              </label>
              <input
                type="text"
                required
                value={editNom}
                onChange={(e) => setEditNom(e.target.value)}
                className="w-full bg-white px-4 py-2.5 text-sm text-[#11141A] focus:outline-none"
              />
            </div>

            <div className="space-y-1.5">
              <label className="block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
                Jeu
              </label>
              <CustomSelect
                value={editJeuId}
                onChange={setEditJeuId}
                variant="white"
                options={allGames.map((g) => ({
                  value: g.id,
                  label: g.titre,
                }))}
              />
            </div>

            <div className="space-y-1.5">
              <label className="block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
                Capacité maximale d&apos;équipes
              </label>
              <input
                type="number"
                min={Math.max(2, tournoi.equipes.length)}
                value={editNbEquipes}
                onChange={(e) => setEditNbEquipes(Number(e.target.value))}
                className="w-full bg-white px-4 py-3 text-sm text-[#11141A] focus:outline-none"
              />
            </div>

            <div className="space-y-1.5">
              <label className="block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
                Date de début
              </label>
              <CustomDatePicker
                value={editDebutIso}
                onChange={setEditDebutIso}
                placeholder="JJ/MM/AAAA"
                variant="white"
              />
            </div>

            <div className="space-y-1.5">
              <label className="block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
                Date de fin
              </label>
              <CustomDatePicker
                value={editFinIso}
                onChange={setEditFinIso}
                minDate={editDebutIso || undefined}
                placeholder="JJ/MM/AAAA"
                variant="white"
              />
            </div>

            <div className="flex flex-wrap items-end justify-between gap-3">
              <CustomCheckbox
                checked={editStatut}
                onChange={setEditStatut}
                label="Actif"
                variant="white"
              />
              <button
                type="submit"
                className="bg-[#11141A] px-5 py-3 text-xs font-semibold uppercase tracking-wider text-white hover:bg-[#000091]"
              >
                Enregistrer
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
