import { useMutation } from '@tanstack/react-query';
import { useMemo } from 'react';
import { createFileClient, type DownloadedFile } from '../services/api/apiClient';
import { requireEnv } from '../services/env';
import type { Period } from '../types/dashboard';
import { useAuth } from './useAuth';

export type ExportFormat = 'csv' | 'pdf';

/** Relative to `VITE_API_BASE_URL`, which already ends with the gateway's `/api` prefix. */
export function exportPath(format: ExportFormat, { from, to }: Period): string {
  return `/projets/portefeuille/export?format=${format}&debut=${encodeURIComponent(from)}&fin=${encodeURIComponent(to)}`;
}

/** Hands a downloaded file to the browser, which saves it under its name. */
export function saveFile({ blob, fileName }: DownloadedFile, fallbackName: string) {
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = fileName ?? fallbackName;
  document.body.append(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(url);
}

/** Story L06: downloads the portfolio indicators of the period as CSV or PDF. */
export function useExportIndicators(period: Period) {
  const { getAccessToken } = useAuth();
  const requestFile = useMemo(
    () => createFileClient(requireEnv('VITE_API_BASE_URL'), getAccessToken),
    [getAccessToken],
  );
  return useMutation({
    mutationFn: async (format: ExportFormat) => {
      const file = await requestFile(exportPath(format, period));
      saveFile(file, `indicateurs-portefeuille.${format}`);
    },
  });
}
