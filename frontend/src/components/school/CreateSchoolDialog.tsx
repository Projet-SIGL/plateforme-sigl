import {
  Alert,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Stack,
  TextField,
} from '@mui/material';
import { useId, useState, type FormEvent } from 'react';
import { existingSchoolOf, useCreateSchool } from '../../hooks/useSchools';
import { ApiError } from '../../services/api/apiClient';
import type { School } from '../../types/school';

interface CreateSchoolDialogProps {
  open: boolean;
  /** Name typed in the picker, used as the first value of the name field. */
  initialName: string;
  onClose: () => void;
  /** Called with the new school, or with the existing one the user chose after a 409. */
  onSchoolChosen: (school: School) => void;
}

/** Lengths of the data dictionary (School.name String(200), School.address String(255)). */
const NAME_MAX = 200;
const ADDRESS_MAX = 255;

function errorMessage(error: Error): string {
  if (error instanceof ApiError && error.status === 409) {
    return 'Une école porte déjà ce nom.';
  }
  if (error instanceof ApiError && error.status === 400) {
    return 'Vérifiez le nom et l’adresse de l’école.';
  }
  return 'Impossible d’enregistrer l’école. Réessayez dans quelques instants.';
}

/** Registers a new school (story R02). Mounted only while open, so each opening starts blank. */
export function CreateSchoolDialog({ open, initialName, onClose, onSchoolChosen }: CreateSchoolDialogProps) {
  const titleId = useId();
  const [name, setName] = useState(initialName);
  const [address, setAddress] = useState('');
  const createSchool = useCreateSchool();
  const existingSchool = existingSchoolOf(createSchool.error);
  const canSubmit = name.trim() !== '' && address.trim() !== '' && !createSchool.isPending;

  function submit(event: FormEvent) {
    event.preventDefault();
    createSchool.mutate(
      { name: name.trim(), address: address.trim() },
      { onSuccess: (school) => onSchoolChosen(school) },
    );
  }

  return (
    <Dialog open={open} onClose={onClose} aria-labelledby={titleId} fullWidth maxWidth="sm">
      <form onSubmit={submit} noValidate>
        <DialogTitle id={titleId}>Nouvelle école</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            <TextField
              label="Nom de l’école"
              value={name}
              onChange={(event) => setName(event.target.value)}
              required
              autoFocus
              slotProps={{ htmlInput: { maxLength: NAME_MAX } }}
            />
            <TextField
              label="Adresse"
              value={address}
              onChange={(event) => setAddress(event.target.value)}
              required
              multiline
              minRows={2}
              slotProps={{ htmlInput: { maxLength: ADDRESS_MAX } }}
            />
            {createSchool.error && (
              <Alert
                severity={existingSchool ? 'warning' : 'error'}
                action={
                  existingSchool && (
                    <Button color="inherit" size="small" onClick={() => onSchoolChosen(existingSchool)}>
                      Choisir {existingSchool.name}
                    </Button>
                  )
                }
              >
                {errorMessage(createSchool.error)}
              </Alert>
            )}
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={onClose}>Annuler</Button>
          <Button type="submit" variant="contained" disabled={!canSubmit} loading={createSchool.isPending}>
            Enregistrer l’école
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
