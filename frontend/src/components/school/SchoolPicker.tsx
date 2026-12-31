import { Autocomplete, TextField } from '@mui/material';
import { useState } from 'react';
import { useSchools } from '../../hooks/useSchools';
import type { School } from '../../types/school';
import { CreateSchoolDialog } from './CreateSchoolDialog';

/** The last option of the list, offering to register the typed name as a new school. */
interface NewSchoolOption {
  newSchoolName: string;
}

type Option = School | NewSchoolOption;

function isNewSchoolOption(option: Option): option is NewSchoolOption {
  return 'newSchoolName' in option;
}

interface SchoolPickerProps {
  value: School | null;
  onChange: (school: School | null) => void;
  required?: boolean;
  /** Shown under the field, e.g. the validation message of the form that holds the picker. */
  helperText?: string;
  error?: boolean;
}

/**
 * Selects the school of an apprentice, or registers it when it does not exist yet (story R02).
 * Used by the apprentice registration form (story R01).
 */
export function SchoolPicker({ value, onChange, required, helperText, error }: SchoolPickerProps) {
  const [inputValue, setInputValue] = useState('');
  const [newSchoolName, setNewSchoolName] = useState<string | null>(null);
  const schools = useSchools(inputValue);
  const options: Option[] = schools.data ?? [];

  return (
    <>
      <Autocomplete<Option>
        value={value}
        onChange={(_, option) => {
          if (option && isNewSchoolOption(option)) {
            setNewSchoolName(option.newSchoolName);
          } else {
            onChange(option);
          }
        }}
        inputValue={inputValue}
        onInputChange={(_, text) => setInputValue(text)}
        options={options}
        // The service already filters by name: the list only adds the "new school" entry.
        filterOptions={(available) => {
          // MUI hides the typed text from `state` right after the list opens: read the field.
          const typed = inputValue.trim();
          // Same rule as the service's unique index on lower(trim(name)) (V6): keep both aligned.
          const exists = available.some(
            (option) => !isNewSchoolOption(option) && option.name.toLowerCase() === typed.toLowerCase(),
          );
          return typed !== '' && !exists ? [...available, { newSchoolName: typed }] : available;
        }}
        getOptionLabel={(option) => (isNewSchoolOption(option) ? option.newSchoolName : option.name)}
        getOptionKey={(option) => (isNewSchoolOption(option) ? 'new-school' : option.id)}
        isOptionEqualToValue={(option, selected) =>
          !isNewSchoolOption(option) && !isNewSchoolOption(selected) && option.id === selected.id
        }
        renderOption={({ key, ...props }, option) => (
          <li key={key} {...props}>
            {isNewSchoolOption(option) ? `Ajouter l’école « ${option.newSchoolName} »` : option.name}
          </li>
        )}
        loading={schools.isFetching}
        loadingText="Recherche des écoles…"
        noOptionsText={schools.isError ? 'Impossible de charger les écoles' : 'Tapez le nom de l’école'}
        renderInput={(params) => (
          <TextField {...params} label="École" required={required} helperText={helperText} error={error} />
        )}
      />
      {newSchoolName !== null && (
        <CreateSchoolDialog
          open
          initialName={newSchoolName}
          onClose={() => setNewSchoolName(null)}
          onSchoolChosen={(school) => {
            setNewSchoolName(null);
            onChange(school);
          }}
        />
      )}
    </>
  );
}
