import { Stack, TextField } from '@mui/material';
import type { Period } from '../../types/dashboard';

interface PeriodPickerProps {
  period: Period;
  onChange: (period: Period) => void;
}

/** Start and end of the period the indicators cover. */
export function PeriodPicker({ period, onChange }: PeriodPickerProps) {
  const reversed = period.from !== '' && period.to !== '' && period.from > period.to;
  return (
    <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
      <TextField
        label="Du"
        type="date"
        value={period.from}
        onChange={(event) => onChange({ ...period, from: event.target.value })}
        slotProps={{ inputLabel: { shrink: true } }}
        size="small"
      />
      <TextField
        label="Au"
        type="date"
        value={period.to}
        onChange={(event) => onChange({ ...period, to: event.target.value })}
        error={reversed}
        helperText={reversed ? 'La fin doit suivre le début.' : undefined}
        slotProps={{ inputLabel: { shrink: true } }}
        size="small"
      />
    </Stack>
  );
}
