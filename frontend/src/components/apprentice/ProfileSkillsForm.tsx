import { Alert, Autocomplete, Button, Chip, Stack, TextField } from '@mui/material';
import { useState, type FormEvent } from 'react';
import { useUpdateApprenticeProfile } from '../../hooks/useApprenticeProfile';
import { ApiError } from '../../services/api/apiClient';
import type { ApprenticeProfile } from '../../types/apprentice';
import { labelsError, normalizeLabels, sameLabels } from './profileLabels';

interface LabelsFieldProps {
  label: string;
  values: string[];
  error: string | undefined;
  disabled: boolean;
  onChange: (values: string[]) => void;
}

function LabelsField({ label, values, error, disabled, onChange }: LabelsFieldProps) {
  return (
    <Autocomplete
      multiple
      freeSolo
      // Adds what is typed when the field loses focus, so that a label is not lost on save.
      autoSelect
      options={[]}
      value={values}
      disabled={disabled}
      onChange={(_event, next) => onChange(normalizeLabels(next))}
      renderValue={(selected, getItemProps) =>
        selected.map((option, index) => {
          const { key, ...itemProps } = getItemProps({ index });
          return <Chip key={key} label={option} size="small" {...itemProps} />;
        })
      }
      renderInput={(params) => (
        <TextField
          {...params}
          label={label}
          error={error !== undefined}
          helperText={error ?? 'Tapez un élément puis Entrée pour l’ajouter.'}
        />
      )}
    />
  );
}

function saveErrorMessage(error: Error): string {
  if (error instanceof ApiError && error.status === 400) {
    const detail = (error.body as { detail?: unknown } | undefined)?.detail;
    return typeof detail === 'string' ? detail : 'Le profil n’est pas valide.';
  }
  if (error instanceof ApiError && error.status === 403) {
    return 'Vous ne pouvez modifier que votre propre profil.';
  }
  return 'Impossible d’enregistrer le profil. Réessayez dans quelques instants.';
}

interface ProfileSkillsFormProps {
  profile: ApprenticeProfile;
}

/** Story P02: the apprentice lists the skills and technologies they master. */
export function ProfileSkillsForm({ profile }: ProfileSkillsFormProps) {
  const [skills, setSkills] = useState(profile.skills);
  const [technologies, setTechnologies] = useState(profile.technologies);
  const update = useUpdateApprenticeProfile(profile.apprenticeId);

  const skillsError = labelsError(skills);
  const technologiesError = labelsError(technologies);
  const changed = !sameLabels(skills, profile.skills) || !sameLabels(technologies, profile.technologies);
  const canSave = changed && !skillsError && !technologiesError && !update.isPending;

  function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (!canSave) {
      return;
    }
    update.mutate(
      { skills, technologies },
      {
        onSuccess: (saved) => {
          setSkills(saved.skills);
          setTechnologies(saved.technologies);
        },
      },
    );
  }

  return (
    <Stack component="form" spacing={2} noValidate onSubmit={handleSubmit} aria-label="Mon profil">
      <LabelsField
        label="Compétences"
        values={skills}
        error={skillsError}
        disabled={update.isPending}
        onChange={(next) => {
          update.reset();
          setSkills(next);
        }}
      />
      <LabelsField
        label="Technologies"
        values={technologies}
        error={technologiesError}
        disabled={update.isPending}
        onChange={(next) => {
          update.reset();
          setTechnologies(next);
        }}
      />
      {update.isError && <Alert severity="error">{saveErrorMessage(update.error)}</Alert>}
      {update.isSuccess && !changed && <Alert severity="success">Profil enregistré.</Alert>}
      <Stack direction="row" sx={{ justifyContent: 'flex-end' }}>
        <Button type="submit" variant="contained" disabled={!canSave} loading={update.isPending}>
          Enregistrer
        </Button>
      </Stack>
    </Stack>
  );
}
