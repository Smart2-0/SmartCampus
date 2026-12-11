import { useEffect, useRef, useState } from 'react';
import { Box, Stack, Tooltip, Typography } from '@mui/material';
import CheckCircleIcon from '@mui/icons-material/CheckCircle';
import ErrorIcon from '@mui/icons-material/Error';
import HourglassEmptyIcon from '@mui/icons-material/HourglassEmpty';
import WarningIcon from '@mui/icons-material/Warning';
import { formatPourcentage } from './formatStats';

// Couleurs de statut du thème (les mêmes que les chips) ; le libellé de chaque bloc reste lisible
// (blanc sur vert et rouge, presque noir sur orange et gris) et la légende répète icône + nom.
const SEGMENTS = [
  { key: 'admis', label: 'Admis', color: 'success.main', ink: '#ffffff', Icon: CheckCircleIcon, iconColor: 'success' },
  { key: 'rattrapage', label: 'Rattrapage', color: 'warning.main', ink: '#0b0b0b', Icon: WarningIcon, iconColor: 'warning' },
  { key: 'ajournes', label: 'Ajournés', color: 'error.main', ink: '#ffffff', Icon: ErrorIcon, iconColor: 'error' },
  { key: 'incomplets', label: 'Incomplets', color: 'grey.400', ink: '#0b0b0b', Icon: HourglassEmptyIcon, iconColor: 'disabled' },
];

// Largeur minimale (px) d'un bloc pour y écrire sa part (« 66,7 % ») avec une marge de chaque côté.
const LARGEUR_MIN_LIBELLE = 60;
const ESPACE = 2;

/**
 * Barre segmentée des décisions d'un jury : une seule grandeur (l'effectif) découpée en 4 parts au plus.
 * Chaque bloc porte sa part quand elle tient, le survol et le focus clavier donnent nom, effectif et part.
 */
export default function DecisionBar({ synthese }) {
  const barre = useRef(null);
  const [largeur, setLargeur] = useState(0);
  const total = synthese.effectif;
  const affichee = total > 0;

  // La barre n'existe pas quand il n'y a personne : on (re)branche l'observateur quand elle apparaît.
  useEffect(() => {
    const element = barre.current;
    if (!element) return undefined;
    const observateur = new ResizeObserver(([entree]) => setLargeur(entree.contentRect.width));
    observateur.observe(element);
    return () => observateur.disconnect();
  }, [affichee]);

  const parts = SEGMENTS
    .map((segment) => ({ ...segment, value: synthese[segment.key] ?? 0 }))
    .filter((segment) => segment.value > 0);
  const resume = parts.map((part) => `${part.label} : ${part.value}`).join(', ');

  if (total === 0) {
    return <Typography color="text.secondary">Aucun étudiant à délibérer pour ce semestre.</Typography>;
  }

  return (
    <Stack spacing={1.5}>
      <Box ref={barre} role="img" aria-label={`Répartition des ${total} étudiants — ${resume}`}
        sx={{ display: 'flex', gap: `${ESPACE}px`, height: 28 }}>
        {parts.map((part) => {
          const share = (part.value / total) * 100;
          const largeurBloc = ((largeur - ESPACE * (parts.length - 1)) * part.value) / total;
          return (
            <Tooltip key={part.key} title={`${part.label} : ${part.value} étudiant(s) — ${formatPourcentage(share)}`} arrow>
              <Box
                tabIndex={0}
                aria-label={`${part.label} : ${part.value} étudiant(s), ${formatPourcentage(share)}`}
                sx={{
                  flexGrow: part.value,
                  flexBasis: 0,
                  minWidth: 6,
                  bgcolor: part.color,
                  color: part.ink,
                  borderRadius: '4px',
                  display: 'flex',
                  alignItems: 'center',
                  px: 1,
                  fontSize: 13,
                  fontWeight: 600,
                  whiteSpace: 'nowrap',
                  outlineOffset: 2,
                }}
              >
                {largeurBloc >= LARGEUR_MIN_LIBELLE ? formatPourcentage(share) : ''}
              </Box>
            </Tooltip>
          );
        })}
      </Box>
      <Stack direction="row" spacing={2.5} flexWrap="wrap" useFlexGap>
        {SEGMENTS.map((segment) => {
          const LegendIcon = segment.Icon;
          return (
            <Stack key={segment.key} direction="row" spacing={0.75} alignItems="center">
              <LegendIcon fontSize="small" color={segment.iconColor} />
              <Typography variant="body2">{segment.label}</Typography>
              <Typography variant="body2" color="text.secondary">{synthese[segment.key] ?? 0}</Typography>
            </Stack>
          );
        })}
      </Stack>
    </Stack>
  );
}
