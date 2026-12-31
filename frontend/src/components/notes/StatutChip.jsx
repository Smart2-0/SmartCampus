import { Chip } from '@mui/material';
import { STATUT_META } from './noteFormat';

export default function StatutChip({ statut, emptyLabel = 'En attente' }) {
  if (!statut) return <Chip size="small" variant="outlined" label={emptyLabel} />;
  const meta = STATUT_META[statut] || { label: statut, color: 'default' };
  return <Chip size="small" color={meta.color} label={meta.label} />;
}
