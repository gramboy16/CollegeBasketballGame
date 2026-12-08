export type Focus = "RECRUITER" | "TACTICIAN" | "DEVELOPER";
export type SimSpan = "DAY" | "WEEK" | "MONTH" | "YEAR" | "NEXT_GAME";
export type Defense = "DROP" | "PRESSURE";

export type GamePlan = {
  pace: number;
  shotDiet: number;
  defense: Defense;
};

export type NextEvent = {
  kind: string;
  dayIndex: number;
  summary: string;
  continueBlocked: boolean;
  blockReason: string | null;
};

export type BoxPlayer = {
  playerId: string;
  name: string;
  minutes: number;
  points: number;
  rebounds: number;
  assists: number;
  steals: number;
  blocks: number;
  turnovers: number;
  fieldGoalsMade: number;
  fieldGoalsAttempted: number;
  threesMade: number;
  threesAttempted: number;
  freeThrowsMade: number;
  freeThrowsAttempted: number;
};

export type BoxTeam = {
  teamName: string;
  userTeam: boolean;
  score: number;
  players: BoxPlayer[];
};

export type LastResult = {
  gameId: string;
  homeTeam: string;
  awayTeam: string;
  homeScore: number;
  awayScore: number;
  countsInStandings: boolean;
  userHome: boolean;
  highlights: string[];
  teams: BoxTeam[];
};

export type Office = {
  id: string;
  version: number;
  coachName: string;
  focus: Focus;
  reputation: number;
  teamName: string;
  prestige: number;
  conference: string;
  wins: number;
  losses: number;
  jobSecurity: number;
  seasonYear: number;
  phase: string;
  opensOn: string;
  currentDay: number;
  gamePlan: GamePlan | null;
  nextEvent: NextEvent | null;
  lastResult: LastResult | null;
};

export type RosterSeason = {
  games: number;
  minutesPlayed: number;
  points: number;
  rebounds: number;
  assists: number;
  steals: number;
  blocks: number;
  fieldGoalsMade: number;
  fieldGoalsAttempted: number;
  threesMade: number;
  threesAttempted: number;
  freeThrowsMade: number;
  freeThrowsAttempted: number;
};

export type RotationMatrix = {
  careerId: string;
  version: number;
  segmentMinutes: number;
  regulation: string[][];
  overtime: string[];
  garbage: string[];
};

export type ChartPosition = "PG" | "SG" | "SF" | "PF" | "C";

export type ChartString = 1 | 2 | 3;

export type RosterPlayer = {
  id: string;
  name: string;
  position: string;
  classYear: string;
  overall: number;
  finishing: number;
  midrange: number;
  three: number;
  playmaking: number;
  handle: number;
  rebound: number;
  perimeterDefense: number;
  interiorDefense: number;
  stamina: number;
  iq: number;
  potential: number;
  minutes: number;
  morale: number;
  origin: string;
  hometown: string;
  state: string;
  height: number;
  weight: number;
  wingspan: number;
  recruitingRank: number | null;
  season: RosterSeason;
  chartPosition?: ChartPosition | null;
  chartString?: ChartString | null;
};

export type SharedPair = {
  playerLow: string;
  playerHigh: string;
  minutes: number;
};

export type Roster = {
  careerId: string;
  version: number;
  teamName: string;
  minutesAssigned: number;
  minutesRequired: number;
  players: RosterPlayer[];
  pairs: SharedPair[];
};

export type School = {
  id: string;
  name: string;
  prestige: number;
};

export type Schools = {
  name: string;
  conferences: { name: string; schools: School[] }[];
};

export type Standing = {
  id: string;
  name: string;
  conferenceWins: number;
  conferenceLosses: number;
  overallWins: number;
  overallLosses: number;
};

export type CareerTeam = {
  id: string;
  name: string;
  conferenceName: string;
  prestige: number;
  userControlled: boolean;
};

export type TeamRosterPlayer = {
  id: string;
  name: string;
  position: string;
  classYear: string;
  overall: number;
  hometown: string;
  minutes: number;
};

export type TeamRoster = {
  id: string;
  name: string;
  userControlled: boolean;
  players: TeamRosterPlayer[];
};

export type LeaderStat = "pts" | "reb" | "ast" | "stl" | "blk" | "tpm";

export type Leader = {
  id: string;
  name: string;
  teamName: string;
  games: number;
  minutesPerGame: number;
  pointsPerGame: number;
  reboundsPerGame: number;
  assistsPerGame: number;
  stealsPerGame: number;
  blocksPerGame: number;
  turnoversPerGame: number;
  threesPerGame: number;
  fieldGoalsMade: number;
  fieldGoalsAttempted: number;
  threesMade: number;
  threesAttempted: number;
  freeThrowsMade: number;
  freeThrowsAttempted: number;
};

export type PlayerRatings = {
  finishing: number;
  midrange: number;
  three: number;
  playmaking: number;
  handle: number;
  rebound: number;
  perimeterDefense: number;
  interiorDefense: number;
  stamina: number;
  iq: number;
  potential: number;
};

export type PlayerSeason = {
  year: number;
  games: number;
  minutes: number;
  points: number;
  rebounds: number;
  assists: number;
  steals: number;
  blocks: number;
  turnovers: number;
  fieldGoalsMade: number;
  fieldGoalsAttempted: number;
  threesMade: number;
  threesAttempted: number;
  freeThrowsMade: number;
  freeThrowsAttempted: number;
};

export type PlayerTendency = {
  label: string;
  detail: string;
};

export type PlayerCard = {
  id: string;
  name: string;
  position: string;
  classYear: string;
  teamId: string | null;
  teamName: string;
  height: number;
  weight: number;
  wingspan: number;
  hometown: string;
  state: string;
  recruitingRank: number | null;
  stars: number;
  overall: number;
  ratings: PlayerRatings;
  years: PlayerSeason[];
  tendencies: PlayerTendency[];
  awards: string[];
};

export type ScheduleGame = {
  id: string;
  dayIndex: number;
  homeName: string;
  awayName: string;
  homeConference: string;
  awayConference: string;
  homeScore: number | null;
  awayScore: number | null;
  userCoached: boolean;
  countsInStandings: boolean;
  homeRank: number | null;
  awayRank: number | null;
};

export type FinalGame = {
  id: string;
  dayIndex: number;
  homeName: string;
  awayName: string;
  homeScore: number;
  awayScore: number;
  userCoached: boolean;
  countsInStandings: boolean;
};

export type ScoreLine = {
  id: string;
  name: string;
  minutes: number;
  points: number;
  rebounds: number;
  assists: number;
  steals: number;
  blocks: number;
  turnovers: number;
  fgm: number;
  fga: number;
  tpm: number;
  tpa: number;
  ftm: number;
  fta: number;
};

export type ScoreSide = {
  teamName: string;
  score: number;
  userTeam: boolean;
  players: ScoreLine[];
};

export type GameBox = {
  id: string;
  dayIndex: number;
  userCoached: boolean;
  countsInStandings: boolean;
  highlights: string[];
  home: ScoreSide;
  away: ScoreSide;
};

export const FOCUSES: { id: Focus; title: string; detail: string }[] = [
  {
    id: "RECRUITER",
    title: "Recruiter",
    detail: "Six Monday recruiting actions instead of five, once the board is in the season.",
  },
  {
    id: "TACTICIAN",
    title: "Tactician",
    detail: "The game plan counts for 85% of the shot mix instead of 70%.",
  },
  {
    id: "DEVELOPER",
    title: "Developer",
    detail: "Returning players gain more when the offseason opens.",
  },
];
