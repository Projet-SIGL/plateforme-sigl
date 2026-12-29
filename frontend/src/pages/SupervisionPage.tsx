import { useQuery } from '@tanstack/react-query';
import MonitorHeartOutlined from '@mui/icons-material/MonitorHeartOutlined';
import { Alert, Box, Chip, CircularProgress, Container, Paper, Stack, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, Typography } from '@mui/material';
import { useApiClient } from '../hooks/useApiClient';

interface ServiceHealth {
  service: string;
  status: 'UP' | 'DOWN';
  checkedAt: string;
}

const SERVICE_LABELS: Record<string, string> = {
  apprentis: 'Apprentis', projets: 'Projets', ressources: 'Ressources',
  'reunions-documents': 'Réunions et documents', appreciations: 'Appréciations', notifications: 'Notifications',
};
const dateFormat = new Intl.DateTimeFormat('fr-FR', { dateStyle: 'medium', timeStyle: 'medium' });

function formatCheckedAt(value: string): string {
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? 'Indisponible' : dateFormat.format(date);
}

/** Read-only view of the gateway's ADMIN-only GET /api/supervision health aggregate. */
export function SupervisionPage() {
  const request = useApiClient();
  const health = useQuery({ queryKey: ['supervision'], queryFn: () => request<ServiceHealth[]>('/supervision'), refetchInterval: 30_000 });

  return (
    <Container component="main" maxWidth="md" sx={{ py: 4 }}>
      <Stack spacing={3}>
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5 }}>
          <MonitorHeartOutlined color="primary" aria-hidden="true" />
          <Typography variant="h4" component="h1">Supervision des services</Typography>
        </Box>
        <Typography color="text.secondary">
          État des microservices et heure de la dernière vérification. Actualisation automatique toutes les 30 secondes.
        </Typography>
        {health.isPending && <CircularProgress aria-label="Chargement de l’état des services" />}
        {health.isError && <Alert severity="error" role="alert">Impossible de charger l’état des services. Réessayez dans quelques instants.</Alert>}
        {health.data && (
          <TableContainer component={Paper} variant="outlined">
            <Table aria-label="État des services">
              <TableHead><TableRow><TableCell>Service</TableCell><TableCell>État</TableCell><TableCell>Dernière vérification</TableCell></TableRow></TableHead>
              <TableBody>
                {health.data.length === 0 ? <TableRow><TableCell colSpan={3}>Aucun service à afficher.</TableCell></TableRow> : health.data.map((item) => (
                  <TableRow key={item.service}>
                    <TableCell component="th" scope="row">{SERVICE_LABELS[item.service] ?? item.service}</TableCell>
                    <TableCell><Chip label={item.status} size="small" color={item.status === 'UP' ? 'success' : 'error'} /></TableCell>
                    <TableCell>{formatCheckedAt(item.checkedAt)}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </TableContainer>
        )}
      </Stack>
    </Container>
  );
}
