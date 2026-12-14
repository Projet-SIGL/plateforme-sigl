import type { DatesSetArg, EventInput } from '@fullcalendar/core';
import frLocale from '@fullcalendar/core/locales/fr';
import dayGridPlugin from '@fullcalendar/daygrid';
import FullCalendar from '@fullcalendar/react';
import { Box, useTheme } from '@mui/material';
import { useMemo } from 'react';
import type { CalendarPalette } from '../theme/theme';
import type { CalendarPeriod, CalendarPeriodType, DateRange } from '../types/calendar';

const LABELS: Record<CalendarPeriodType, string> = {
  CLASS: 'Cours',
  EXAM: 'Examen',
  COMPANY: 'Période en entreprise',
};

const PALETTE_KEYS: Record<CalendarPeriodType, keyof CalendarPalette> = {
  CLASS: 'class',
  EXAM: 'exam',
  COMPANY: 'companyPeriod',
};

/** Local calendar date, so that a user east or west of UTC never sees periods shifted by a day. */
function toIsoDate(date: Date): string {
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${date.getFullYear()}-${month}-${day}`;
}

function nextDay(isoDate: string): string {
  const [year, month, day] = isoDate.split('-').map(Number);
  return toIsoDate(new Date(year, month - 1, day + 1));
}

interface WorkStudyCalendarProps {
  periods: readonly CalendarPeriod[];
  /** Called with the inclusive range on screen, at first render and on each navigation. */
  onRangeChange: (range: DateRange) => void;
  /** Date shown first; today by default. */
  initialDate?: string;
}

/** Work-study calendar in week or month view (P01). */
export function WorkStudyCalendar({ periods, onRangeChange, initialDate }: WorkStudyCalendarProps) {
  const theme = useTheme();
  // CSS variables follow the light or dark scheme without re-rendering the calendar.
  const vars = theme.vars?.palette ?? theme.palette;
  const palette = vars.calendar;

  const events = useMemo<EventInput[]>(
    () =>
      periods.map((period) => {
        const colors = palette[PALETTE_KEYS[period.type]];
        return {
          id: period.id,
          title: LABELS[period.type],
          start: period.start,
          // FullCalendar treats the end of an all-day event as exclusive.
          end: nextDay(period.end),
          allDay: true,
          backgroundColor: colors.container,
          borderColor: colors.accent,
          textColor: colors.onContainer,
          classNames: [`period-${period.type.toLowerCase()}`],
        };
      }),
    [periods, palette],
  );

  const handleDatesSet = (arg: DatesSetArg) => {
    const lastDay = new Date(arg.end);
    lastDay.setDate(lastDay.getDate() - 1);
    onRangeChange({ from: toIsoDate(arg.start), to: toIsoDate(lastDay) });
  };

  return (
    <Box
      sx={{
        // FullCalendar ships light colours only: map its variables onto the theme's scheme.
        '--fc-page-bg-color': vars.background.default,
        '--fc-neutral-bg-color': vars.background.paper,
        '--fc-border-color': vars.divider,
        '--fc-today-bg-color': vars.action.hover,
        '--fc-button-bg-color': vars.primary.main,
        '--fc-button-border-color': vars.primary.main,
        '--fc-button-text-color': vars.primary.contrastText,
        '--fc-button-hover-bg-color': vars.primary.dark,
        '--fc-button-hover-border-color': vars.primary.dark,
        '--fc-button-active-bg-color': vars.primary.dark,
        '--fc-button-active-border-color': vars.primary.dark,
        color: vars.text.primary,
        '& .fc-col-header-cell': { backgroundColor: vars.background.paper },
        '& .fc-event': { borderLeftWidth: 4 },
      }}
    >
      <FullCalendar
        plugins={[dayGridPlugin]}
        locale={frLocale}
        initialView="dayGridWeek"
        initialDate={initialDate}
        headerToolbar={{ left: 'prev,next today', center: 'title', right: 'dayGridWeek,dayGridMonth' }}
        events={events}
        datesSet={handleDatesSet}
        height="auto"
      />
    </Box>
  );
}
