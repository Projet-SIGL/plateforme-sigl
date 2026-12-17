/** Reads a build-time variable and fails at startup, not at the first login, if it is missing. */
export function requireEnv(name: keyof ImportMetaEnv): string {
  const value = import.meta.env[name];
  if (typeof value !== 'string' || value.trim() === '') {
    throw new Error(`Missing ${name}: copy frontend/.env.example to frontend/.env.local`);
  }
  return value;
}
