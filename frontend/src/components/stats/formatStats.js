const nombre = new Intl.NumberFormat('fr-FR', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
const pourcent = new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 1 });

/** 13.5 -> « 13,50 » ; null -> « — ». */
export const formatMoyenne = (value) => (value === null || value === undefined ? '—' : nombre.format(value));

/** 66.7 -> « 66,7 % » ; null -> « — ». */
export const formatPourcentage = (value) => (value === null || value === undefined ? '—' : `${pourcent.format(value)} %`);
