import { Box, Stack, Tooltip, Typography } from '@mui/material';
import { alpha } from '@mui/material/styles';
import { formatPourcentage } from './formatStats';

/**
 * Liste de jauges : un nom, une barre et un chiffre par ligne, chaque ratio rapporté à sa propre limite.
 * Le rail est une teinte claire de la même couleur que le remplissage ; la barre passe sous le nom en écran étroit.
 *
 * @param items [{ key, label, sublabel, value, total }]
 */
export default function MeterList({ items, ariaLabel }) {
  return (
    <Stack role="list" aria-label={ariaLabel} spacing={1.5}>
      {items.map((item) => {
        const part = item.total > 0 ? (item.value / item.total) * 100 : 0;
        const description = `${item.label} : ${item.value} / ${item.total} (${formatPourcentage(part)})`;
        return (
          <Tooltip key={item.key} title={description} placement="top" arrow>
            <Box role="listitem" tabIndex={0} aria-label={description} sx={{
              display: 'grid',
              gridTemplateColumns: { xs: '1fr auto', sm: '200px 1fr 96px' },
              gridTemplateAreas: { xs: '"nom chiffre" "jauge jauge"', sm: '"nom jauge chiffre"' },
              columnGap: 2,
              rowGap: 0.5,
              alignItems: 'center',
              borderRadius: 1,
              outlineOffset: 2,
            }}>
              <Stack sx={{ gridArea: 'nom', minWidth: 0 }}>
                <Typography variant="body2" fontWeight={600} noWrap>{item.label}</Typography>
                {item.sublabel && <Typography variant="caption" color="text.secondary" noWrap>{item.sublabel}</Typography>}
              </Stack>
              <Box sx={(theme) => ({
                gridArea: 'jauge', height: 8, borderRadius: 4, overflow: 'hidden',
                bgcolor: alpha(theme.palette.primary.main, 0.15),
              })}>
                <Box sx={{ height: '100%', width: `${Math.min(100, part)}%`, bgcolor: 'primary.main', borderRadius: 4 }} />
              </Box>
              <Typography variant="body2" sx={{ gridArea: 'chiffre', textAlign: 'right', fontVariantNumeric: 'tabular-nums' }}>
                {item.value} / {item.total}
              </Typography>
            </Box>
          </Tooltip>
        );
      })}
    </Stack>
  );
}
