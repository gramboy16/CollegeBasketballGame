export type Focus = "RECRUITER" | "TACTICIAN" | "DEVELOPER";
export type Pace = "SLOW" | "NEUTRAL" | "FAST";
export type ShotProfile = "RIM" | "BALANCED" | "THREE";
export type Defense = "DROP" | "PRESSURE";

export type GamePlan = {
  pace: Pace;
  shotProfile: ShotProfile;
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
  teamName: string;
  prestige: number;
  conference: string;
  wins: number;
  losses: number;
  jobSecurity: number;
  seasonYear: number;
  phase: string;
  gamePlan: GamePlan | null;
  nextEvent: NextEvent | null;
  lastResult: LastResult | null;
};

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
};

export type Roster = {
  careerId: string;
  version: number;
  teamName: string;
  minutesAssigned: number;
  minutesRequired: number;
  players: RosterPlayer[];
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
