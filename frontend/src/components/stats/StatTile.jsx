import { Paper, Typography } from '@mui/material';

/**
 * Tuile KPI : un libellé (sans deux-points), une valeur en semi-gras et une précision facultative.
 */
export default function StatTile({ label, value, detail, icon }) {
  return (
    <Paper variant="outlined" sx={{ p: 2.5, height: '100%', display: 'flex', flexDirection: 'column', gap: 0.5 }}>
      <Typography variant="body2" color="text.secondary" sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
        {icon}
        {label}
      </Typography>
      <Typography component="p" sx={{ fontSize: 32, fontWeight: 600, lineHeight: 1.2 }}>{value}</Typography>
      {detail && <Typography variant="body2" component="div" color="text.secondary">{detail}</Typography>}
    </Paper>
  );
}
