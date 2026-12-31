/** School of an apprentice (glossary: École), as the Apprentis service returns it. */
export interface School {
  id: string;
  name: string;
  address: string;
}

export interface NewSchool {
  name: string;
  address: string;
}
