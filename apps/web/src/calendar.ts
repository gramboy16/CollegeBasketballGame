const WEEKDAYS = ["Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"];
const SHORT_WEEKDAYS = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"];
export const MONTHS = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];

function dateFromIso(iso: string): Date | null {
  const match = /^(\d{4})-(\d{2})-(\d{2})/.exec(iso);
  if (!match) {
    return null;
  }
  return new Date(Number(match[1]), Number(match[2]) - 1, Number(match[3]));
}

function addDays(date: Date, days: number): Date {
  return new Date(date.getFullYear(), date.getMonth(), date.getDate() + days);
}

function dayDate(opensOn: string, dayIndex: number): Date | null {
  const open = dateFromIso(opensOn);
  if (!open) {
    return null;
  }
  return addDays(open, dayIndex);
}

export function formatDay(opensOn: string, dayIndex: number, withYear = false): string {
  const date = dayDate(opensOn, dayIndex);
  if (!date) {
    return `Day ${dayIndex}`;
  }
  const year = withYear ? `, ${date.getFullYear()}` : "";
  return `${WEEKDAYS[date.getDay()]}, ${MONTHS[date.getMonth()]} ${date.getDate()}${year}`;
}

export type WeekDay = {
  dayIndex: number;
  weekday: string;
  label: string;
  full: string;
  today: boolean;
};

export function monthOf(opensOn: string, dayIndex: number): { year: number; month: number } | null {
  const date = dayDate(opensOn, dayIndex);
  if (!date) {
    return null;
  }
  return { year: date.getFullYear(), month: date.getMonth() };
}

export type MonthCell = {
  dayIndex: number;
  dayOfMonth: number;
  today: boolean;
};

export function monthCells(opensOn: string, year: number, month: number, currentDay: number): (MonthCell | null)[] {
  const open = dateFromIso(opensOn);
  if (!open) {
    return [];
  }
  const first = new Date(year, month, 1);
  const blanks = (first.getDay() + 6) % 7;
  const days = new Date(year, month + 1, 0).getDate();
  const cells: (MonthCell | null)[] = Array.from({ length: blanks }, () => null);
  for (let day = 1; day <= days; day++) {
    const dayIndex = Math.round(
      (Date.UTC(year, month, day) - Date.UTC(open.getFullYear(), open.getMonth(), open.getDate())) / 86400000,
    );
    cells.push({ dayIndex, dayOfMonth: day, today: dayIndex === currentDay });
  }
  return cells;
}

export function shiftMonth(year: number, month: number, delta: number): { year: number; month: number } {
  const date = new Date(year, month + delta, 1);
  return { year: date.getFullYear(), month: date.getMonth() };
}

export function currentWeek(opensOn: string, currentDay: number): WeekDay[] {
  const today = dayDate(opensOn, currentDay);
  if (!today || !Number.isInteger(currentDay)) {
    return [];
  }
  const weekday = today.getDay();
  const mondayOffset = weekday === 0 ? -6 : 1 - weekday;
  return Array.from({ length: 7 }, (_, index) => {
    const date = addDays(today, mondayOffset + index);
    const dayIndex = currentDay + mondayOffset + index;
    return {
      dayIndex,
      weekday: SHORT_WEEKDAYS[date.getDay()],
      label: `${MONTHS[date.getMonth()]} ${date.getDate()}`,
      full: `${WEEKDAYS[date.getDay()]}, ${MONTHS[date.getMonth()]} ${date.getDate()}`,
      today: dayIndex === currentDay,
    };
  });
}
