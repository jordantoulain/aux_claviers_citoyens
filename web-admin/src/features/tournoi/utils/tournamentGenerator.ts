import { EquipeDto } from "@/features/equipe/types";
import { matchApi } from "@/features/match/matchApi";
import { MatchDto } from "@/features/match/types";
import { roundApi } from "@/features/round/roundApi";
import { tournoiApi } from "../tournoiApi";
import {
  GenerateNextRoundInput,
  GenerateTournamentTemplateInput,
  SeedingStrategy,
  TournamentGenerationResultDto,
  TournoiDetailDto,
  TournoiTemplateInfoDto,
} from "../types";

export const TOURNAMENT_TEMPLATES: TournoiTemplateInfoDto[] = [
  {
    type: "SINGLE_ELIMINATION",
    label: "Élimination directe (Bracket Simple)",
    description:
      "Arbre à élimination directe avec gestion automatique des exemptions (BYE) si le nombre d'équipes n'est pas une puissance de 2.",
    category: "ELIMINATION",
    minTeams: 2,
    supportsNextRound: true,
    generatesAllRoundsAtOnce: false,
  },
  {
    type: "SINGLE_ELIMINATION_THIRD_PLACE",
    label: "Élimination directe + Petite finale (3e place)",
    description:
      "Identique à l'élimination directe, avec génération automatique du match pour la 3e place lors du round final.",
    category: "ELIMINATION",
    minTeams: 4,
    supportsNextRound: true,
    generatesAllRoundsAtOnce: false,
  },
  {
    type: "DOUBLE_ELIMINATION",
    label: "Double élimination (Upper & Lower Bracket)",
    description:
      "Une défaite envoie en Lower Bracket, deux défaites éliminent. Inclut Grande Finale et Bracket Reset si nécessaire.",
    category: "ELIMINATION",
    minTeams: 3,
    supportsNextRound: true,
    generatesAllRoundsAtOnce: false,
  },
  {
    type: "ROUND_ROBIN",
    label: "Championnat / Poule unique (Aller simple)",
    description:
      "Toutes les équipes s'affrontent une fois. Génère l'ensemble des journées dès l'initialisation.",
    category: "CHAMPIONNAT",
    minTeams: 2,
    supportsNextRound: false,
    generatesAllRoundsAtOnce: true,
  },
  {
    type: "DOUBLE_ROUND_ROBIN",
    label: "Championnat Aller-Retour",
    description:
      "Toutes les équipes s'affrontent deux fois (aller et retour inversé). Génère toutes les journées d'un coup.",
    category: "CHAMPIONNAT",
    minTeams: 2,
    supportsNextRound: false,
    generatesAllRoundsAtOnce: true,
  },
  {
    type: "GROUP_STAGE",
    label: "Phase de poules (Multi-groupes)",
    description:
      "Répartit les équipes en plusieurs poules équilibrées (serpentin) et génère toutes leurs journées.",
    category: "POULES",
    minTeams: 4,
    supportsNextRound: false,
    generatesAllRoundsAtOnce: true,
  },
  {
    type: "GROUP_STAGE_KNOCKOUT",
    label: "Poules + Phase finale (Playoffs)",
    description:
      "Génère les matchs de poules puis, via « Round suivant », qualifie les meilleures équipes de chaque poule vers un arbre final.",
    category: "HYBRIDE",
    minTeams: 4,
    supportsNextRound: true,
    generatesAllRoundsAtOnce: false,
  },
  {
    type: "SWISS_SYSTEM",
    label: "Système Suisse (Ronde Suisse)",
    description:
      "À chaque round, les équipes sont appariées selon leur bilan (victoires/score) en évitant les rematches.",
    category: "SUISSE",
    minTeams: 3,
    supportsNextRound: true,
    generatesAllRoundsAtOnce: false,
  },
  {
    type: "GAUNTLET",
    label: "Gauntlet / Escalier (King of the Hill)",
    description:
      "Les deux dernières têtes de série s'affrontent au Round 1 ; le vainqueur défie la tête de série suivante jusqu'à la Finale.",
    category: "ELIMINATION",
    minTeams: 3,
    supportsNextRound: true,
    generatesAllRoundsAtOnce: false,
  },
  {
    type: "FFA_LOBBIES",
    label: "Multi-équipes / Battle Royale (Lobbies FFA)",
    description:
      "Regroupe plusieurs équipes dans un même match/lobby sur une ou plusieurs manches, avec finale Top K optionnelle.",
    category: "MULTI_EQUIPES",
    minTeams: 3,
    supportsNextRound: true,
    generatesAllRoundsAtOnce: true,
  },
];

interface MatchSpec {
  teams: EquipeDto[];
  label: string;
}

interface RoundSpec {
  numero: number;
  matches: MatchSpec[];
}

function applySeeding(
  teams: EquipeDto[],
  seeding: SeedingStrategy
): EquipeDto[] {
  const copy = [...teams];
  if (seeding === "BY_POINTS") {
    copy.sort((a, b) => b.points - a.points || a.nom.localeCompare(b.nom));
  } else if (seeding === "RANDOM") {
    for (let i = copy.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      [copy[i], copy[j]] = [copy[j], copy[i]];
    }
  }
  return copy;
}

function highestPowerOfTwo(n: number): number {
  let p = 1;
  while (p * 2 <= n) p *= 2;
  return p;
}

function standardBracketOrder(size: number): number[] {
  let order = [0, 1];
  while (order.length < size) {
    const nextSize = order.length * 2;
    const next: number[] = [];
    for (const seed of order) {
      next.push(seed, nextSize - 1 - seed);
    }
    order = next;
  }
  return order;
}

function buildEliminationOpeningRound(
  teams: EquipeDto[],
  roundNumero: number
): RoundSpec {
  const n = teams.length;
  const p = highestPowerOfTwo(n);
  const matches: MatchSpec[] = [];

  if (n === p) {
    const order = standardBracketOrder(n);
    for (let i = 0; i < order.length; i += 2) {
      matches.push({
        teams: [teams[order[i]], teams[order[i + 1]]],
        label: "Match bracket",
      });
    }
    return { numero: roundNumero, matches };
  }

  const prelimMatches = n - p;
  const byeCount = p - prelimMatches;
  for (let i = 0; i < prelimMatches; i++) {
    matches.push({
      teams: [teams[byeCount + i], teams[n - 1 - i]],
      label: "Barrage",
    });
  }
  return { numero: roundNumero, matches };
}

function buildRoundRobinSchedule(
  teams: EquipeDto[],
  doubleLeg: boolean,
  startingRoundNumber: number
): RoundSpec[] {
  const circle: Array<EquipeDto | null> = [...teams];
  if (circle.length % 2 === 1) circle.push(null);

  const m = circle.length;
  const numRounds = m - 1;
  const fixed = circle[0];
  const rotating = circle.slice(1);
  const firstLeg: RoundSpec[] = [];

  for (let r = 0; r < numRounds; r++) {
    const row = [fixed, ...rotating];
    const matches: MatchSpec[] = [];
    for (let i = 0; i < m / 2; i++) {
      const home = row[i];
      const away = row[m - 1 - i];
      if (home && away) {
        matches.push({
          teams: r % 2 === 1 && i === 0 ? [away, home] : [home, away],
          label: "Championnat",
        });
      }
    }
    firstLeg.push({ numero: startingRoundNumber + r, matches });
    const last = rotating.pop();
    if (last !== undefined) rotating.unshift(last);
  }

  if (!doubleLeg) return firstLeg;

  const returnLeg: RoundSpec[] = firstLeg.map((rs, idx) => ({
    numero: startingRoundNumber + numRounds + idx,
    matches: rs.matches.map((ms) => ({
      teams: [ms.teams[1], ms.teams[0]],
      label: "Championnat (Retour)",
    })),
  }));
  return [...firstLeg, ...returnLeg];
}

function resolveGroupCount(teamCount: number, requested?: number): number {
  const maxGroups = Math.floor(teamCount / 2);
  if (requested !== undefined) {
    if (requested < 2 || requested > maxGroups) {
      throw new Error(
        `Impossible de créer ${requested} poules avec ${teamCount} équipes (2 à ${maxGroups} poules possibles).`
      );
    }
    return requested;
  }
  return teamCount >= 12 ? Math.min(4, maxGroups) : 2;
}

function distributeSnakeGroups(
  teams: EquipeDto[],
  groupCount: number
): EquipeDto[][] {
  const groups: EquipeDto[][] = Array.from({ length: groupCount }, () => []);
  teams.forEach((team, idx) => {
    const cycle = Math.floor(idx / groupCount);
    const pos = idx % groupCount;
    const target = cycle % 2 === 0 ? pos : groupCount - 1 - pos;
    groups[target].push(team);
  });
  return groups;
}

function buildGroupStageSchedule(
  teams: EquipeDto[],
  groupCount: number
): RoundSpec[] {
  const groups = distributeSnakeGroups(teams, groupCount);
  const perGroup = groups.map((g) => buildRoundRobinSchedule(g, false, 1));
  const maxRounds = Math.max(...perGroup.map((s) => s.length), 0);
  const merged: RoundSpec[] = [];

  for (let r = 0; r < maxRounds; r++) {
    const matches: MatchSpec[] = [];
    for (let g = 0; g < groups.length; g++) {
      const sched = perGroup[g];
      if (r < sched.length) {
        const groupLabel = `Poule ${String.fromCharCode(65 + g)}`;
        for (const ms of sched[r].matches) {
          matches.push({ teams: ms.teams, label: groupLabel });
        }
      }
    }
    merged.push({ numero: r + 1, matches });
  }
  return merged;
}

function buildFfaSchedule(
  teams: EquipeDto[],
  startingRoundNumber: number,
  teamsPerMatch: number,
  ffaRounds: number
): RoundSpec[] {
  const n = teams.length;
  const effectiveSize = Math.min(n, Math.max(2, teamsPerMatch));
  const rounds: RoundSpec[] = [];

  for (let r = 0; r < ffaRounds; r++) {
    const shift = (r * Math.max(1, Math.floor(effectiveSize / 2))) % n;
    const rotated = [...teams.slice(shift), ...teams.slice(0, shift)];
    let lobbies: EquipeDto[][];
    if (effectiveSize >= n) {
      lobbies = [rotated];
    } else {
      let lobbyCount = Math.ceil(n / effectiveSize);
      if (Math.floor(n / lobbyCount) < 2) {
        lobbyCount = Math.max(1, Math.floor(n / 2));
      }
      lobbies = distributeSnakeGroups(rotated, lobbyCount);
    }
    rounds.push({
      numero: startingRoundNumber + r,
      matches: lobbies.map((lobby) => ({ teams: lobby, label: "Lobby FFA" })),
    });
  }
  return rounds;
}

function resolveMatchWinner(
  match: MatchDto,
  teamsById: Map<string, EquipeDto>,
  bestOf?: number
): { winner: EquipeDto; loser: EquipeDto } {
  const sorted = [...match.participations].sort((a, b) => b.score - a.score);
  if (sorted.length < 2) {
    throw new Error(`Le match #${match.numero} ne contient pas 2 équipes.`);
  }
  const [first, second] = sorted;
  if (first.score === second.score) {
    throw new Error(
      `Le match #${match.numero} est à égalité (${first.score}-${second.score}). Départagez les équipes avant de continuer.`
    );
  }
  if (bestOf && bestOf > 1) {
    const required = Math.ceil(bestOf / 2);
    if (first.score < required) {
      throw new Error(
        `Le match #${match.numero} n'a pas encore atteint ${required} manches gagnantes (BO${bestOf}).`
      );
    }
  }
  const winner = teamsById.get(first.equipeId);
  const loser = teamsById.get(second.equipeId);
  if (!winner || !loser) {
    throw new Error("Équipe introuvable dans le tournoi.");
  }
  return { winner, loser };
}

function pairKey(a: string, b: string): string {
  return a <= b ? `${a}:${b}` : `${b}:${a}`;
}

function pairAvoidingRematches(
  pool: EquipeDto[],
  forbidden: Set<string>,
  label: string
): MatchSpec[] {
  const backtrack = (rem: EquipeDto[]): EquipeDto[][] | null => {
    if (rem.length === 0) return [];
    const first = rem[0];
    for (let i = 1; i < rem.length; i++) {
      const candidate = rem[i];
      if (!forbidden.has(pairKey(first.id, candidate.id))) {
        const rest = rem.filter((_, idx) => idx !== 0 && idx !== i);
        const sub = backtrack(rest);
        if (sub) return [[first, candidate], ...sub];
      }
    }
    return null;
  };

  let pairs = backtrack(pool);
  if (!pairs) {
    const avail = [...pool];
    pairs = [];
    while (avail.length >= 2) {
      const first = avail.shift()!;
      const idx = avail.findIndex(
        (c) => !forbidden.has(pairKey(first.id, c.id))
      );
      const opponent = avail.splice(idx >= 0 ? idx : 0, 1)[0];
      pairs.push([first, opponent]);
    }
  }
  return pairs.map((pair) => ({ teams: pair, label }));
}

function rankTeamsInMatches(
  teams: EquipeDto[],
  matches: MatchDto[],
  totalRoundsCount: number,
  awardByeWin: boolean
): EquipeDto[] {
  const stats = new Map<
    string,
    { team: EquipeDto; pts: number; diff: number; gf: number }
  >();
  for (const t of teams) {
    stats.set(t.id, { team: t, pts: 0, diff: 0, gf: 0 });
  }
  const scopeIds = new Set(teams.map((t) => t.id));
  const roundMatches = new Map<string, MatchDto[]>();

  for (const m of matches) {
    if (!m.participations.every((p) => scopeIds.has(p.equipeId))) continue;
    const list = roundMatches.get(m.roundId) ?? [];
    list.push(m);
    roundMatches.set(m.roundId, list);

    const maxScore = Math.max(...m.participations.map((p) => p.score), 0);
    const maxCount = m.participations.filter(
      (p) => p.score === maxScore
    ).length;
    const hasScore = m.participations.some((p) => p.score > 0);

    for (const p of m.participations) {
      const st = stats.get(p.equipeId)!;
      const oppSum = m.participations
        .filter((o) => o.equipeId !== p.equipeId)
        .reduce((acc, o) => acc + o.score, 0);
      st.gf += p.score;
      st.diff += p.score - oppSum;
      if (maxCount === 1 && p.score === maxScore) st.pts += 3;
      else if (maxCount > 1 && p.score === maxScore && hasScore) st.pts += 1;
    }
  }

  if (awardByeWin && totalRoundsCount > 0) {
    for (const ms of roundMatches.values()) {
      const played = new Set(
        ms.flatMap((m) => m.participations.map((p) => p.equipeId))
      );
      for (const id of scopeIds) {
        if (!played.has(id)) stats.get(id)!.pts += 3;
      }
    }
  }

  return Array.from(stats.values())
    .sort(
      (a, b) =>
        b.pts - a.pts ||
        b.diff - a.diff ||
        b.gf - a.gf ||
        b.team.points - a.team.points ||
        a.team.nom.localeCompare(b.team.nom)
    )
    .map((s) => s.team);
}

async function persistPlannedRounds(
  tournoiId: string,
  specs: RoundSpec[],
  template: GenerateTournamentTemplateInput["template"],
  message: string
): Promise<TournamentGenerationResultDto> {
  const nonEmpty = specs.filter((s) => s.matches.length > 0);
  if (nonEmpty.length === 0) {
    const fresh = await tournoiApi.getTournament(tournoiId);
    return {
      tournoi: fresh,
      template,
      roundsCreated: 0,
      matchesCreated: 0,
      tournamentFinished: false,
      champion: null,
      summaries: [],
      message,
    };
  }

  const updated = await roundApi.createRounds(
    tournoiId,
    nonEmpty.map((s) => ({ numero: s.numero }))
  );

  const roundsByNumero = new Map(updated.rounds.map((r) => [r.numero, r.id]));
  const summaries: string[] = [];
  let matchesCreated = 0;

  for (const spec of nonEmpty) {
    const roundId = roundsByNumero.get(spec.numero);
    if (!roundId) continue;
    await matchApi.createMatchesInRound(
      roundId,
      spec.matches.map((m, idx) => ({
        numero: idx + 1,
        equipeIds: m.teams.map((t) => t.id),
      }))
    );
    spec.matches.forEach((m, idx) => {
      matchesCreated++;
      summaries.push(
        `Round ${spec.numero} • Match #${idx + 1} (${m.label}) : ${m.teams
          .map((t) => t.nom)
          .join(" vs ")}`
      );
    });
  }

  const fresh = await tournoiApi.getTournament(tournoiId);
  return {
    tournoi: fresh,
    template,
    roundsCreated: nonEmpty.length,
    matchesCreated,
    tournamentFinished: false,
    champion: null,
    summaries,
    message,
  };
}

export async function generateTournamentRounds(
  tournoi: TournoiDetailDto,
  input: GenerateTournamentTemplateInput
): Promise<TournamentGenerationResultDto> {
  const info = TOURNAMENT_TEMPLATES.find((t) => t.type === input.template);
  if (!info) throw new Error("Template inconnu.");

  if (tournoi.equipes.length < info.minTeams) {
    throw new Error(
      `Le template « ${info.label} » nécessite au moins ${info.minTeams} équipes inscrites.`
    );
  }

  if (tournoi.rounds.length > 0) {
    if (input.resetExistingRounds) {
      for (const r of tournoi.rounds) {
        await roundApi.deleteRound(tournoi.id, r.id);
      }
    } else {
      throw new Error(
        `Ce tournoi possède déjà ${tournoi.rounds.length} round(s). Cochez « Remplacer les rounds existants » ou passez au round suivant.`
      );
    }
  }

  const teams = applySeeding(tournoi.equipes, input.seeding ?? "ORDERED");
  let planned: RoundSpec[];

  switch (input.template) {
    case "SINGLE_ELIMINATION":
    case "SINGLE_ELIMINATION_THIRD_PLACE":
    case "DOUBLE_ELIMINATION":
      planned = [buildEliminationOpeningRound(teams, 1)];
      break;
    case "ROUND_ROBIN":
      planned = buildRoundRobinSchedule(teams, false, 1);
      break;
    case "DOUBLE_ROUND_ROBIN":
      planned = buildRoundRobinSchedule(teams, true, 1);
      break;
    case "GROUP_STAGE":
    case "GROUP_STAGE_KNOCKOUT":
      planned = buildGroupStageSchedule(
        teams,
        resolveGroupCount(teams.length, input.groupCount)
      );
      break;
    case "SWISS_SYSTEM": {
      const half = Math.floor(teams.length / 2);
      planned = [
        {
          numero: 1,
          matches: Array.from({ length: half }, (_, i) => ({
            teams: [teams[i], teams[i + half]],
            label: "Ronde Suisse 1",
          })),
        },
      ];
      break;
    }
    case "GAUNTLET":
      planned = [
        {
          numero: 1,
          matches: [
            {
              teams: [teams[teams.length - 2], teams[teams.length - 1]],
              label: "Gauntlet — Ouverture",
            },
          ],
        },
      ];
      break;
    case "FFA_LOBBIES":
      planned = buildFfaSchedule(
        teams,
        1,
        input.teamsPerMatch ?? Math.min(teams.length, 16),
        input.ffaRounds ?? 3
      );
      break;
  }

  return persistPlannedRounds(
    tournoi.id,
    planned,
    input.template,
    `Template « ${info.label} » initialisé (${planned.length} round(s)).`
  );
}

export async function generateNextTournamentRound(
  tournoi: TournoiDetailDto,
  allMatches: MatchDto[],
  input: GenerateNextRoundInput
): Promise<TournamentGenerationResultDto> {
  const info = TOURNAMENT_TEMPLATES.find((t) => t.type === input.template);
  if (!info || !info.supportsNextRound) {
    throw new Error("Ce template ne supporte pas la génération round par round.");
  }
  if (tournoi.rounds.length === 0) {
    throw new Error("Initialisez d'abord le Round 1 avant de passer au suivant.");
  }

  const teams = tournoi.equipes;
  const teamsById = new Map(teams.map((t) => [t.id, t]));
  const sortedRounds = [...tournoi.rounds].sort((a, b) => a.numero - b.numero);
  const lastRound = sortedRounds[sortedRounds.length - 1];
  const nextRoundNumero = lastRound.numero + 1;
  const matchesByRound = new Map<string, MatchDto[]>();
  for (const m of allMatches) {
    const list = matchesByRound.get(m.roundId) ?? [];
    list.push(m);
    matchesByRound.set(m.roundId, list);
  }
  for (const list of matchesByRound.values()) {
    list.sort((a, b) => a.numero - b.numero);
  }

  const finishWith = (champion: EquipeDto, msg: string) => ({
    tournoi,
    template: input.template,
    roundsCreated: 0,
    matchesCreated: 0,
    tournamentFinished: true,
    champion,
    summaries: [msg],
    message: msg,
  });

  const advanceKnockout = (
    activePool: EquipeDto[],
    koStartIdx: number,
    includeThirdPlace: boolean
  ): RoundSpec | { champion: EquipeDto; msg: string } => {
    const koRounds = sortedRounds.slice(koStartIdx);
    const koLast = koRounds[koRounds.length - 1];
    const lastMatches = matchesByRound.get(koLast.id) ?? [];
    if (lastMatches.length === 0) {
      throw new Error("Le dernier round ne contient aucun match.");
    }
    const outcomes = lastMatches.map((m) =>
      resolveMatchWinner(m, teamsById, input.bestOf)
    );

    // Vérifie si la petite finale était déjà jouée
    if (includeThirdPlace && lastMatches.length === 2 && koRounds.length >= 2) {
      const priorLosers = new Set<string>();
      for (const r of koRounds.slice(0, -1)) {
        for (const m of matchesByRound.get(r.id) ?? []) {
          priorLosers.add(resolveMatchWinner(m, teamsById).loser.id);
        }
      }
      const hasPriorLoser = lastMatches.some((m) =>
        m.participations.some((p) => priorLosers.has(p.equipeId))
      );
      if (hasPriorLoser) {
        return {
          champion: outcomes[0].winner,
          msg: `Tournoi terminé : ${outcomes[0].winner.nom} remporte la finale !`,
        };
      }
    }

    let qualifiers: EquipeDto[];
    if (koRounds.length === 1) {
      const playedIds = new Set(
        lastMatches.flatMap((m) => m.participations.map((p) => p.equipeId))
      );
      const byeTeams = activePool.filter((t) => !playedIds.has(t.id));
      qualifiers = [...byeTeams, ...outcomes.map((o) => o.winner)];
    } else {
      qualifiers = outcomes.map((o) => o.winner);
    }

    if (qualifiers.length === 1) {
      return {
        champion: qualifiers[0],
        msg: `Tournoi terminé : ${qualifiers[0].nom} remporte la finale !`,
      };
    }

    const nextMatches: MatchSpec[] = [];
    if (koRounds.length > 1 || qualifiers.length === outcomes.length) {
      for (let i = 0; i + 1 < qualifiers.length; i += 2) {
        nextMatches.push({
          teams: [qualifiers[i], qualifiers[i + 1]],
          label: qualifiers.length === 2 ? "Finale" : "Tableau final",
        });
      }
    } else {
      for (let i = 0; i < Math.floor(qualifiers.length / 2); i++) {
        nextMatches.push({
          teams: [qualifiers[i], qualifiers[qualifiers.length - 1 - i]],
          label: qualifiers.length === 2 ? "Finale" : "Tableau final",
        });
      }
    }

    if (includeThirdPlace && lastMatches.length === 2 && outcomes.length === 2) {
      nextMatches.push({
        teams: [outcomes[0].loser, outcomes[1].loser],
        label: "Petite finale (3e place)",
      });
    }

    return { numero: nextRoundNumero, matches: nextMatches };
  };

  if (
    input.template === "SINGLE_ELIMINATION" ||
    input.template === "SINGLE_ELIMINATION_THIRD_PLACE"
  ) {
    const res = advanceKnockout(
      teams,
      0,
      input.template === "SINGLE_ELIMINATION_THIRD_PLACE"
    );
    if ("champion" in res) return finishWith(res.champion, res.msg);
    return persistPlannedRounds(
      tournoi.id,
      [res],
      input.template,
      `Round ${res.numero} généré (${res.matches.length} match(s)).`
    );
  }

  if (input.template === "DOUBLE_ELIMINATION") {
    const lastMatches = matchesByRound.get(lastRound.id) ?? [];
    if (lastMatches.length === 0) {
      throw new Error("Le dernier round ne contient aucun match.");
    }
    lastMatches.forEach((m) => resolveMatchWinner(m, teamsById, input.bestOf));

    const losses = new Map<string, number>();
    const playedCount = new Map<string, number>();
    const previousPairings = new Set<string>();
    teams.forEach((t) => {
      losses.set(t.id, 0);
      playedCount.set(t.id, 0);
    });

    for (const r of sortedRounds) {
      for (const m of matchesByRound.get(r.id) ?? []) {
        const { winner } = resolveMatchWinner(m, teamsById);
        m.participations.forEach((p) => {
          playedCount.set(p.equipeId, (playedCount.get(p.equipeId) ?? 0) + 1);
          if (p.equipeId !== winner.id) {
            losses.set(p.equipeId, (losses.get(p.equipeId) ?? 0) + 1);
          }
        });
        if (m.participations.length >= 2) {
          previousPairings.add(
            pairKey(
              m.participations[0].equipeId,
              m.participations[1].equipeId
            )
          );
        }
      }
    }

    const upper = teams.filter((t) => (losses.get(t.id) ?? 0) === 0);
    const lower = teams.filter((t) => (losses.get(t.id) ?? 0) === 1);

    if (upper.length === 1 && lower.length === 0) {
      return finishWith(upper[0], `${upper[0].nom} est champion invaincu !`);
    }
    if (upper.length === 0 && lower.length === 1) {
      return finishWith(lower[0], `${lower[0].nom} remporte le tournoi !`);
    }
    if (upper.length === 1 && lower.length === 1) {
      return persistPlannedRounds(
        tournoi.id,
        [
          {
            numero: nextRoundNumero,
            matches: [{ teams: [upper[0], lower[0]], label: "Grande Finale" }],
          },
        ],
        input.template,
        "Grande Finale générée (Upper vs Lower)."
      );
    }
    if (upper.length === 0 && lower.length === 2) {
      return persistPlannedRounds(
        tournoi.id,
        [
          {
            numero: nextRoundNumero,
            matches: [
              {
                teams: [lower[0], lower[1]],
                label: "Grande Finale (Bracket Reset)",
              },
            ],
          },
        ],
        input.template,
        "Bracket Reset généré !"
      );
    }

    const nextMatches: MatchSpec[] = [];
    if (upper.length >= 2) {
      if (sortedRounds.length === 1) {
        const byeTeams = upper.filter(
          (t) => (playedCount.get(t.id) ?? 0) === 0
        );
        const r1Winners = lastMatches.map(
          (m) => resolveMatchWinner(m, teamsById).winner
        );
        const folded = [...byeTeams, ...r1Winners];
        if (byeTeams.length === 0) {
          for (let i = 0; i + 1 < folded.length; i += 2) {
            nextMatches.push({
              teams: [folded[i], folded[i + 1]],
              label: "Upper Bracket",
            });
          }
        } else {
          for (let i = 0; i < Math.floor(folded.length / 2); i++) {
            nextMatches.push({
              teams: [folded[i], folded[folded.length - 1 - i]],
              label: "Upper Bracket",
            });
          }
        }
      } else {
        const uQueue = upper.length % 2 === 1 ? upper.slice(1) : upper;
        for (let i = 0; i + 1 < uQueue.length; i += 2) {
          nextMatches.push({
            teams: [uQueue[i], uQueue[i + 1]],
            label: "Upper Bracket",
          });
        }
      }
    }
    if (lower.length >= 2) {
      const lPool = lower.length % 2 === 1 ? lower.slice(1) : lower;
      nextMatches.push(
        ...pairAvoidingRematches(lPool, previousPairings, "Lower Bracket")
      );
    }

    return persistPlannedRounds(
      tournoi.id,
      [{ numero: nextRoundNumero, matches: nextMatches }],
      input.template,
      `Round ${nextRoundNumero} (Double élimination) généré.`
    );
  }

  if (input.template === "GROUP_STAGE_KNOCKOUT") {
    const groupCount = resolveGroupCount(teams.length, input.groupCount);
    const maxGroupSize = Math.ceil(teams.length / groupCount);
    const expectedGroupRounds =
      maxGroupSize % 2 === 0 ? maxGroupSize - 1 : maxGroupSize;
    if (sortedRounds.length < expectedGroupRounds) {
      throw new Error(
        `La phase de poules attend ${expectedGroupRounds} journées.`
      );
    }

    const groupRounds = sortedRounds.slice(0, expectedGroupRounds);
    const groupRoundIds = new Set(groupRounds.map((r) => r.id));
    const groupMatches = allMatches.filter((m) => groupRoundIds.has(m.roundId));
    const groups = distributeSnakeGroups(teams, groupCount);
    const qPerGroup = input.qualifiersPerGroup ?? 2;
    const rankedGroups = groups.map((g) =>
      rankTeamsInMatches(g, groupMatches, groupRounds.length, false)
    );
    const qualifiers: EquipeDto[] = [];
    for (let rank = 0; rank < qPerGroup; rank++) {
      const rev = rank % 2 === 1;
      for (let g = 0; g < rankedGroups.length; g++) {
        const gIdx = rev ? rankedGroups.length - 1 - g : g;
        if (rankedGroups[gIdx][rank]) qualifiers.push(rankedGroups[gIdx][rank]);
      }
    }

    if (sortedRounds.length === expectedGroupRounds) {
      const koOpening = buildEliminationOpeningRound(
        qualifiers,
        nextRoundNumero
      );
      return persistPlannedRounds(
        tournoi.id,
        [koOpening],
        input.template,
        `Playoffs lancés avec ${qualifiers.length} équipes qualifiées.`
      );
    }

    const res = advanceKnockout(qualifiers, expectedGroupRounds, false);
    if ("champion" in res) return finishWith(res.champion, res.msg);
    return persistPlannedRounds(
      tournoi.id,
      [res],
      input.template,
      `Round ${res.numero} (Playoffs) généré.`
    );
  }

  if (input.template === "SWISS_SYSTEM") {
    const maxRounds =
      input.swissRounds ?? Math.max(2, Math.ceil(Math.log2(teams.length)));
    if (input.bestOf && input.bestOf >= 1) {
      (matchesByRound.get(lastRound.id) ?? []).forEach((m) =>
        resolveMatchWinner(m, teamsById, input.bestOf)
      );
    }
    const ranked = rankTeamsInMatches(
      teams,
      allMatches,
      sortedRounds.length,
      true
    );
    if (sortedRounds.length >= maxRounds) {
      return finishWith(
        ranked[0],
        `Système Suisse terminé : ${ranked[0].nom} termine en tête !`
      );
    }

    const previousPairings = new Set<string>();
    const byeCounts = new Map<string, number>();
    teams.forEach((t) => byeCounts.set(t.id, 0));
    for (const r of sortedRounds) {
      const rms = matchesByRound.get(r.id) ?? [];
      const played = new Set<string>();
      for (const m of rms) {
        m.participations.forEach((p) => played.add(p.equipeId));
        for (let i = 0; i < m.participations.length; i++) {
          for (let j = i + 1; j < m.participations.length; j++) {
            previousPairings.add(
              pairKey(
                m.participations[i].equipeId,
                m.participations[j].equipeId
              )
            );
          }
        }
      }
      teams.forEach((t) => {
        if (!played.has(t.id)) {
          byeCounts.set(t.id, (byeCounts.get(t.id) ?? 0) + 1);
        }
      });
    }

    const pool = [...ranked];
    if (pool.length % 2 === 1) {
      let byeIdx = pool.length - 1;
      let minByes = Infinity;
      for (let i = pool.length - 1; i >= 0; i--) {
        const count = byeCounts.get(pool[i].id) ?? 0;
        if (count < minByes) {
          minByes = count;
          byeIdx = i;
        }
      }
      pool.splice(byeIdx, 1);
    }

    const swissMatches = pairAvoidingRematches(
      pool,
      previousPairings,
      `Ronde Suisse ${nextRoundNumero}`
    );
    return persistPlannedRounds(
      tournoi.id,
      [{ numero: nextRoundNumero, matches: swissMatches }],
      input.template,
      `Ronde Suisse ${nextRoundNumero} générée.`
    );
  }

  if (input.template === "GAUNTLET") {
    const lastMatches = matchesByRound.get(lastRound.id) ?? [];
    if (lastMatches.length !== 1) {
      throw new Error("Un round Gauntlet doit comporter exactement 1 match.");
    }
    const { winner } = resolveMatchWinner(
      lastMatches[0],
      teamsById,
      input.bestOf
    );
    const alreadyPlayed = new Set(
      allMatches.flatMap((m) => m.participations.map((p) => p.equipeId))
    );
    const nextChallenger = [...teams]
      .reverse()
      .find((t) => !alreadyPlayed.has(t.id));
    if (!nextChallenger) {
      return finishWith(
        winner,
        `Gauntlet terminé : ${winner.nom} remporte le trône !`
      );
    }
    return persistPlannedRounds(
      tournoi.id,
      [
        {
          numero: nextRoundNumero,
          matches: [
            {
              teams: [winner, nextChallenger],
              label:
                alreadyPlayed.size === teams.length - 1
                  ? "Gauntlet — Finale"
                  : "Gauntlet — Défi",
            },
          ],
        },
      ],
      input.template,
      `Round ${nextRoundNumero} (Gauntlet) généré : ${winner.nom} vs ${nextChallenger.nom}.`
    );
  }

  // FFA_LOBBIES
  const totals = new Map<string, number>();
  teams.forEach((t) => totals.set(t.id, 0));
  for (const m of allMatches) {
    for (const p of m.participations) {
      totals.set(p.equipeId, (totals.get(p.equipeId) ?? 0) + p.score);
    }
  }
  const rankedFfa = [...teams].sort(
    (a, b) =>
      (totals.get(b.id) ?? 0) - (totals.get(a.id) ?? 0) ||
      b.points - a.points ||
      a.nom.localeCompare(b.nom)
  );
  const qualifiersCount = input.ffaQualifiers
    ? Math.min(rankedFfa.length, Math.max(2, input.ffaQualifiers))
    : rankedFfa.length;
  const finalists = rankedFfa.slice(0, qualifiersCount);

  return persistPlannedRounds(
    tournoi.id,
    [
      {
        numero: nextRoundNumero,
        matches: [
          {
            teams: finalists,
            label: `Manche FFA (${finalists.length} équipes)`,
          },
        ],
      },
    ],
    input.template,
    `Nouvelle manche FFA générée (${finalists.length} équipes).`
  );
}
