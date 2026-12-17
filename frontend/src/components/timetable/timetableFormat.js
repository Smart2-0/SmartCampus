export const JOURS = [
  { key: 'LUNDI', label: 'Lundi' },
  { key: 'MARDI', label: 'Mardi' },
  { key: 'MERCREDI', label: 'Mercredi' },
  { key: 'JEUDI', label: 'Jeudi' },
  { key: 'VENDREDI', label: 'Vendredi' },
];

export const TYPE_LABELS = { COURS: 'Cours', TD: 'TD', TP: 'TP' };

/** "08:30:00" -> "08:30" */
export const formatHeure = (heure) => (heure ? String(heure).slice(0, 5) : '--:--');

export const libelleJour = (jour) => JOURS.find((item) => item.key === jour)?.label || jour;
