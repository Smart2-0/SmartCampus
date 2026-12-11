import { Box, Stack, Tooltip, Typography } from '@mui/material';

const HAUTEUR_BARRE = 16;
const ESPACE_VALEUR = 64;

/**
 * Barres horizontales d'une seule série (une seule teinte, pas de légende) : libellé à gauche, valeur au bout
 * de la barre, infobulle au survol et au focus clavier. Une ligne de référence facultative (ex. seuil d'admission)
 * est tracée en trait fin et neutre.
 *
 * @param items     [{ key, label, sublabel, value, tooltip }]
 * @param max       borne de l'échelle (la barre part de 0)
 * @param reference { value, label } facultatif
 */
export default function BarList({ items, max, formatValue = String, reference, ariaLabel }) {
  const borne = max > 0 ? max : 1;
  const position = (valeur) => `${Math.min(100, (valeur / borne) * 100)}%`;
  const colonnes = { xs: '96px 1fr', sm: '180px 1fr' };

  return (
    <Box role="list" aria-label={ariaLabel}>
      {reference && (
        <Box sx={{ display: 'grid', gridTemplateColumns: colonnes, columnGap: 2, mb: 0.5 }} aria-hidden>
          <span />
          <Box sx={{ position: 'relative', mr: `${ESPACE_VALEUR}px`, height: 18 }}>
            <Typography variant="caption" color="text.secondary"
              sx={{ position: 'absolute', left: position(reference.value), transform: 'translateX(-50%)', whiteSpace: 'nowrap' }}>
              {reference.label}
            </Typography>
          </Box>
        </Box>
      )}
      {items.map((item) => (
        <Tooltip key={item.key} title={item.tooltip} placement="top" arrow>
          <Box
            role="listitem"
            tabIndex={0}
            aria-label={item.tooltip}
            sx={{
              display: 'grid',
              gridTemplateColumns: colonnes,
              columnGap: 2,
              alignItems: 'center',
              py: 0.75,
              borderRadius: 1,
              outlineOffset: 2,
              '&:hover .barre, &:focus-visible .barre': { filter: 'brightness(1.15)' },
            }}
          >
            <Stack sx={{ minWidth: 0 }}>
              <Typography variant="body2" fontWeight={600} noWrap>{item.label}</Typography>
              {item.sublabel && <Typography variant="caption" color="text.secondary" noWrap>{item.sublabel}</Typography>}
            </Stack>
            <Box sx={{ position: 'relative', mr: `${ESPACE_VALEUR}px`, height: HAUTEUR_BARRE }}>
              {reference && (
                <Box sx={{ position: 'absolute', left: position(reference.value), top: -8, bottom: -8, width: '1px', bgcolor: 'grey.400' }} />
              )}
              <Box className="barre" sx={{
                position: 'absolute', left: 0, top: 0, height: HAUTEUR_BARRE, width: position(item.value),
                minWidth: item.value > 0 ? 2 : 0, bgcolor: 'primary.main', borderRadius: '0 4px 4px 0',
              }} />
              <Typography variant="body2" sx={{
                position: 'absolute', left: `calc(${position(item.value)} + 6px)`, top: '50%', transform: 'translateY(-50%)',
                whiteSpace: 'nowrap', fontVariantNumeric: 'tabular-nums',
              }}>
                {formatValue(item.value)}
              </Typography>
            </Box>
          </Box>
        </Tooltip>
      ))}
    </Box>
  );
}
