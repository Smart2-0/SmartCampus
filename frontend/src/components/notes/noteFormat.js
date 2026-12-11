/** Libellés et couleurs des statuts de délibération (règle validée par le PO : 12 / 8). */
export const STATUT_META = {
  ADMIS: { label: 'Admis', color: 'success' },
  RATTRAPAGE: { label: 'Rattrapage', color: 'warning' },
  AJOURNE: { label: 'Ajourné', color: 'error' },
};

export const formatNote = (value) => (value === null || value === undefined ? '—' : Number(value).toFixed(2));

export const formatDateHeure = (value) => (value
  ? new Date(value).toLocaleString('fr-FR', { dateStyle: 'short', timeStyle: 'short' })
  : '—');

/**
 * Lit une note saisie au clavier (virgule ou point) : vide = pas de note.
 * @returns {{ value: number|null, error: string }}
 */
export const parseNote = (raw) => {
  const texte = String(raw ?? '').trim().replace(',', '.');
  if (texte === '') return { value: null, error: '' };
  if (!/^\d{1,2}(\.\d{1,2})?$/.test(texte)) return { value: null, error: 'Nombre, 2 décimales max.' };
  const value = Number(texte);
  if (value > 20) return { value: null, error: 'Entre 0 et 20' };
  return { value, error: '' };
};

/** Valeur affichée dans un champ de saisie pour une note enregistrée. */
export const noteVersTexte = (value) => (value === null || value === undefined ? '' : String(value));
