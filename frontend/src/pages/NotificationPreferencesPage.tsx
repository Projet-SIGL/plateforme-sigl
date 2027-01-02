import {
  Alert,
  Button,
  Checkbox,
  CircularProgress,
  Container,
  Paper,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material';
import { useState } from 'react';
import { useNotificationPreferences, useSaveNotificationPreferences } from '../hooks/useNotificationPreferences';
import {
  NOTIFICATION_CATEGORY_LABELS,
  type NotificationCategory,
  type NotificationPreference,
} from '../types/notificationPreferences';

type Channel = 'inPlatform' | 'email';

const CHANNELS: readonly { key: Channel; label: string }[] = [
  { key: 'inPlatform', label: 'Dans la plate-forme' },
  { key: 'email', label: 'Par courriel' },
];

type Edits = Partial<Record<NotificationCategory, Partial<Record<Channel, boolean>>>>;

function PreferencesForm({ saved }: { saved: NotificationPreference[] }) {
  // Only the edits are kept, so that a refetch still updates the rows the user has not touched.
  const [edits, setEdits] = useState<Edits>({});
  const save = useSaveNotificationPreferences();

  const draft = saved.map((preference) => ({ ...preference, ...edits[preference.category] }));
  const isChanged = saved.some((preference) =>
    CHANNELS.some(({ key }) => (edits[preference.category]?.[key] ?? preference[key]) !== preference[key]),
  );

  function edit(category: NotificationCategory, channel: Channel, enabled: boolean) {
    save.reset();
    setEdits((current) => ({ ...current, [category]: { ...current[category], [channel]: enabled } }));
  }

  return (
    <Stack
      component="form"
      spacing={3}
      onSubmit={(event) => {
        event.preventDefault();
        save.mutate({ preferences: draft }, { onSuccess: () => setEdits({}) });
      }}
    >
      <TableContainer component={Paper} variant="outlined">
        <Table aria-label="Canaux par type d’événement">
          <TableHead>
            <TableRow>
              <TableCell>Événement</TableCell>
              {CHANNELS.map(({ key, label }) => (
                <TableCell key={key} align="center">
                  {label}
                </TableCell>
              ))}
            </TableRow>
          </TableHead>
          <TableBody>
            {draft.map((preference) => {
              const categoryLabel = NOTIFICATION_CATEGORY_LABELS[preference.category];
              return (
                <TableRow key={preference.category}>
                  <TableCell component="th" scope="row">
                    {categoryLabel}
                  </TableCell>
                  {CHANNELS.map(({ key, label }) => (
                    <TableCell key={key} align="center">
                      <Checkbox
                        checked={preference[key]}
                        disabled={save.isPending}
                        onChange={(event) => edit(preference.category, key, event.target.checked)}
                        slotProps={{ input: { 'aria-label': `${categoryLabel} : ${label.toLowerCase()}` } }}
                      />
                    </TableCell>
                  ))}
                </TableRow>
              );
            })}
          </TableBody>
        </Table>
      </TableContainer>

      {save.isError && (
        <Alert severity="error">Vos préférences n’ont pas pu être enregistrées. Réessayez dans quelques instants.</Alert>
      )}
      {save.isSuccess && <Alert severity="success">Vos préférences sont enregistrées.</Alert>}

      <Button type="submit" variant="contained" disabled={!isChanged || save.isPending} sx={{ alignSelf: 'flex-start' }}>
        Enregistrer
      </Button>
    </Stack>
  );
}

/** Story U04: the signed-in user chooses, for each kind of event, how to be notified. */
export function NotificationPreferencesPage() {
  const { data, isPending, isError } = useNotificationPreferences();

  return (
    <Container maxWidth="md" sx={{ py: 4 }}>
      <Typography variant="h4" component="h1" gutterBottom>
        Mes notifications
      </Typography>
      <Typography color="text.secondary" sx={{ mb: 3 }}>
        Choisissez où recevoir les notifications pour chaque type d’événement qui vous concerne.
      </Typography>
      {isPending && (
        <Stack sx={{ alignItems: 'center', py: 6 }}>
          <CircularProgress aria-label="Chargement des préférences" />
        </Stack>
      )}
      {isError && !data && (
        <Alert severity="error">Impossible de charger vos préférences. Réessayez dans quelques instants.</Alert>
      )}
      {data && <PreferencesForm saved={data.preferences} />}
    </Container>
  );
}
