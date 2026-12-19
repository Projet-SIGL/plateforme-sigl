import FileDownloadOutlined from '@mui/icons-material/FileDownloadOutlined';
import { Alert, Button, ButtonGroup, Stack } from '@mui/material';
import { useExportIndicators, type ExportFormat } from '../../hooks/useExportIndicators';
import type { Period } from '../../types/dashboard';

/** Story L06: exports the portfolio indicators of the period shown on screen. */
export function ExportIndicatorsButton({ period }: { period: Period }) {
  const exportIndicators = useExportIndicators(period);
  const pending = exportIndicators.isPending ? exportIndicators.variables : undefined;

  function exportAs(format: ExportFormat) {
    exportIndicators.mutate(format);
  }

  return (
    <Stack spacing={1} sx={{ alignItems: { md: 'flex-end' } }}>
      <ButtonGroup variant="outlined" aria-label="Exporter les indicateurs">
        <Button
          startIcon={<FileDownloadOutlined />}
          loading={pending === 'csv'}
          disabled={exportIndicators.isPending}
          onClick={() => exportAs('csv')}
        >
          Exporter en CSV
        </Button>
        <Button loading={pending === 'pdf'} disabled={exportIndicators.isPending} onClick={() => exportAs('pdf')}>
          Exporter en PDF
        </Button>
      </ButtonGroup>
      {exportIndicators.isError && (
        <Alert severity="error">L’export a échoué. Réessayez dans quelques instants.</Alert>
      )}
    </Stack>
  );
}
