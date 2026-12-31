/** Limits checked by the Apprentis service (story P02), repeated here to warn before saving. */
export const MAX_LABEL_LENGTH = 100;
export const MAX_LABELS = 30;

/**
 * Trims labels and drops empty ones and repeats, ignoring case, as the service does, so that
 * the form shows what will be saved.
 */
export function normalizeLabels(labels: readonly string[]): string[] {
  const seen = new Set<string>();
  const result: string[] = [];
  for (const raw of labels) {
    const label = raw.trim();
    const key = label.toLocaleLowerCase('fr');
    if (label !== '' && !seen.has(key)) {
      seen.add(key);
      result.push(label);
    }
  }
  return result;
}

/** The message to show under the field, or undefined when the list can be saved. */
export function labelsError(labels: readonly string[]): string | undefined {
  if (labels.length > MAX_LABELS) {
    return `${MAX_LABELS} éléments au maximum.`;
  }
  const tooLong = labels.find((label) => label.length > MAX_LABEL_LENGTH);
  if (tooLong) {
    return `« ${tooLong.slice(0, 20)}… » dépasse ${MAX_LABEL_LENGTH} caractères.`;
  }
  return undefined;
}

export function sameLabels(a: readonly string[], b: readonly string[]): boolean {
  return a.length === b.length && a.every((label, index) => label === b[index]);
}
