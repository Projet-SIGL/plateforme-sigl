import { Paper, Typography } from '@mui/material';
import { useId, type ReactNode } from 'react';

/** One block of the home page, titled for screen readers as a region. */
export function HomeCard({ title, children }: { title: string; children: ReactNode }) {
  const headingId = useId();
  return (
    <Paper component="section" variant="outlined" sx={{ p: 3 }} aria-labelledby={headingId}>
      <Typography id={headingId} variant="h6" component="h2" gutterBottom>
        {title}
      </Typography>
      {children}
    </Paper>
  );
}
