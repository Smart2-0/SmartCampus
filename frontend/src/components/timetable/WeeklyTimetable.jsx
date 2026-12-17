import { useMemo } from 'react';
import { Box, Card, CardContent, Chip, IconButton, Paper, Stack, Tooltip, Typography } from '@mui/material';
import DeleteOutlineIcon from '@mui/icons-material/DeleteOutline';
import EditOutlinedIcon from '@mui/icons-material/EditOutlined';
import { JOURS, TYPE_LABELS, formatHeure } from './timetableFormat';

/**
 * Grille hebdomadaire (lundi -> vendredi) : une colonne par jour, seances triees par heure.
 * Partagee par la planification Admin (SMAR-14) et la consultation Enseignant / Etudiant (SMAR-15).
 */
export default function WeeklyTimetable({
  seances,
  showTeacher = true,
  showSemestre = false,
  onEdit,
  onDelete,
}) {
  const parJour = useMemo(() => {
    const groupes = Object.fromEntries(JOURS.map(({ key }) => [key, []]));
    seances.forEach((seance) => {
      if (groupes[seance.jour]) groupes[seance.jour].push(seance);
    });
    Object.values(groupes).forEach((liste) =>
      liste.sort((a, b) => String(a.heureDebut).localeCompare(String(b.heureDebut))));
    return groupes;
  }, [seances]);

  return (
    <Box
      sx={{
        display: 'grid',
        gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(0, 1fr))', lg: 'repeat(5, minmax(0, 1fr))' },
        gap: 2,
        alignItems: 'start',
      }}
    >
      {JOURS.map(({ key, label }) => (
        <Paper key={key} variant="outlined" component="section" aria-label={label}
          sx={{ p: 1.5, minHeight: 220, bgcolor: 'grey.50' }}>
          <Typography variant="subtitle1" fontWeight={700} sx={{ mb: 1.5 }}>{label}</Typography>
          <Stack spacing={1.25}>
            {parJour[key].length === 0 ? (
              <Typography variant="body2" color="text.secondary">Aucune séance</Typography>
            ) : parJour[key].map((seance) => (
              <Card key={seance.id} variant="outlined" sx={{ borderLeft: 4, borderLeftColor: 'primary.main' }}>
                <CardContent sx={{ p: 1.5, '&:last-child': { pb: 1.5 } }}>
                  <Stack direction="row" justifyContent="space-between" alignItems="center" spacing={1}>
                    <Typography variant="caption" color="primary.main" fontWeight={700}>
                      {formatHeure(seance.heureDebut)} – {formatHeure(seance.heureFin)}
                    </Typography>
                    <Chip size="small" label={TYPE_LABELS[seance.typeSeance] || seance.typeSeance} />
                  </Stack>
                  <Typography variant="body2" fontWeight={700} sx={{ mt: 0.5 }}>
                    {seance.moduleCode} — {seance.moduleIntitule}
                  </Typography>
                  <Typography variant="caption" display="block" color="text.secondary">
                    Salle : {seance.salle}
                  </Typography>
                  {showTeacher && (
                    <Typography variant="caption" display="block" color="text.secondary">
                      Enseignant : {seance.enseignantNomComplet || 'Non affecté'}
                    </Typography>
                  )}
                  {showSemestre && (
                    <Typography variant="caption" display="block" color="text.secondary">
                      {seance.semestreCode} · {seance.filiereCode} · {seance.anneeUniversitaire}
                    </Typography>
                  )}
                  {(onEdit || onDelete) && (
                    <Stack direction="row" justifyContent="flex-end" sx={{ mt: 0.5 }}>
                      {onEdit && (
                        <Tooltip title="Modifier la séance">
                          <IconButton size="small" aria-label={`Modifier la séance ${seance.moduleCode}`}
                            onClick={() => onEdit(seance)}>
                            <EditOutlinedIcon fontSize="small" />
                          </IconButton>
                        </Tooltip>
                      )}
                      {onDelete && (
                        <Tooltip title="Supprimer la séance">
                          <IconButton size="small" color="error" aria-label={`Supprimer la séance ${seance.moduleCode}`}
                            onClick={() => onDelete(seance)}>
                            <DeleteOutlineIcon fontSize="small" />
                          </IconButton>
                        </Tooltip>
                      )}
                    </Stack>
                  )}
                </CardContent>
              </Card>
            ))}
          </Stack>
        </Paper>
      ))}
    </Box>
  );
}
