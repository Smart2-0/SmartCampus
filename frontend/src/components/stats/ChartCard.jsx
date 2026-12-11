import { useState } from 'react';
import { Box, Paper, Stack, ToggleButton, ToggleButtonGroup, Typography } from '@mui/material';
import BarChartIcon from '@mui/icons-material/BarChart';
import TableRowsIcon from '@mui/icons-material/TableRows';

/**
 * Carte d'un graphique avec sa vue tableau (accessibilité) : le lecteur bascule de l'un à l'autre.
 */
export default function ChartCard({ title, subtitle, chart, table, action }) {
  const [vue, setVue] = useState('graphique');
  return (
    <Paper variant="outlined" sx={{ p: 2.5 }}>
      <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" spacing={1} mb={2}>
        <Box>
          <Typography variant="h6" fontWeight={600}>{title}</Typography>
          {subtitle && <Typography variant="body2" color="text.secondary">{subtitle}</Typography>}
        </Box>
        <Stack direction="row" spacing={1} alignItems="flex-start">
          {action}
          <ToggleButtonGroup size="small" exclusive value={vue} onChange={(_, valeur) => valeur && setVue(valeur)}
            aria-label="Affichage">
            <ToggleButton value="graphique" aria-label="Graphique"><BarChartIcon fontSize="small" /></ToggleButton>
            <ToggleButton value="tableau" aria-label="Tableau"><TableRowsIcon fontSize="small" /></ToggleButton>
          </ToggleButtonGroup>
        </Stack>
      </Stack>
      {vue === 'graphique' ? chart : table}
    </Paper>
  );
}
