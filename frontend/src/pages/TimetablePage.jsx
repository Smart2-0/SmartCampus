import { useEffect, useState } from 'react';
import { useSelector } from 'react-redux';
import { Alert, Box, CircularProgress, MenuItem, Paper, Stack, TextField, Typography } from '@mui/material';
import EventNoteIcon from '@mui/icons-material/EventNote';
import WeeklyTimetable from '../components/timetable/WeeklyTimetable';
import { getMyTimetable } from '../services/planningService';
import { apiErrorMessage } from '../utils/apiError';

const TOUS = 'tous';

/**
 * SMAR-15 (US-10) : emploi du temps hebdomadaire de l'enseignant ou de l'etudiant connecte.
 * L'etudiant voit par defaut le semestre planifie le plus recent de sa filiere ; l'enseignant,
 * tous ses semestres planifies (chaque seance indique son semestre).
 */
export default function TimetablePage() {
  const { user, role } = useSelector((state) => state.auth);
  const estEnseignant = role === 'ENSEIGNANT';
  const [selection, setSelection] = useState(null);
  const [emploi, setEmploi] = useState({ semestres: [], semestreId: null, seances: [] });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!user?.id) return undefined;
    let active = true;
    const semestreId = selection && selection !== TOUS ? selection : undefined;
    getMyTimetable(role, user.id, semestreId)
      .then((data) => { if (active) { setEmploi(data); setError(''); } })
      .catch((requestError) => {
        if (active) setError(apiErrorMessage(requestError, "Impossible de charger l'emploi du temps."));
      })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [role, user?.id, selection]);

  const valeurSelection = selection ?? (emploi.semestreId ? String(emploi.semestreId) : TOUS);

  const changerSemestre = (value) => {
    setLoading(true);
    setSelection(value);
  };

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h4" fontWeight={700}>Mon emploi du temps</Typography>
        <Typography color="text.secondary">
          {estEnseignant
            ? 'Séances des modules qui vous sont affectés, du lundi au vendredi.'
            : 'Séances de votre filière pour le semestre choisi, du lundi au vendredi.'}
        </Typography>
      </Box>

      {error && <Alert severity="error">{error}</Alert>}

      {emploi.semestres.length > 0 && (
        <TextField select size="small" label="Semestre" value={valeurSelection} sx={{ maxWidth: 360 }}
          onChange={(event) => changerSemestre(event.target.value)}>
          {estEnseignant && <MenuItem value={TOUS}>Tous mes semestres</MenuItem>}
          {emploi.semestres.map((semestre) => (
            <MenuItem key={semestre.id} value={String(semestre.id)}>
              {semestre.code} · {semestre.anneeUniversitaire} · {semestre.filiereCode}
            </MenuItem>
          ))}
        </TextField>
      )}

      {loading ? (
        <Box display="flex" justifyContent="center" py={8}>
          <CircularProgress aria-label="Chargement de l'emploi du temps" />
        </Box>
      ) : !error && emploi.seances.length === 0 ? (
        <Paper variant="outlined" sx={{ p: 5, textAlign: 'center' }}>
          <EventNoteIcon color="action" sx={{ fontSize: 42, mb: 1 }} />
          <Typography variant="h6">Aucune séance planifiée</Typography>
          <Typography color="text.secondary">
            L'emploi du temps n'a pas encore été généré par l'administration.
          </Typography>
        </Paper>
      ) : (
        <WeeklyTimetable seances={emploi.seances} showTeacher={!estEnseignant} showSemestre={estEnseignant} />
      )}
    </Stack>
  );
}
