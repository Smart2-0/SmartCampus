import { useEffect, useMemo, useState } from 'react';
import { useSelector } from 'react-redux';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  CircularProgress,
  MenuItem,
  Paper,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import EventNoteIcon from '@mui/icons-material/EventNote';
import RefreshIcon from '@mui/icons-material/Refresh';
import axiosClient from '../api/axiosClient';

const ALL_SEMESTERS = 'all';
const WEEKDAYS = [
  { key: 'LUNDI', label: 'Lundi' },
  { key: 'MARDI', label: 'Mardi' },
  { key: 'MERCREDI', label: 'Mercredi' },
  { key: 'JEUDI', label: 'Jeudi' },
  { key: 'VENDREDI', label: 'Vendredi' },
];

function getDayKey(day) {
  const normalized = String(day || '')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .trim()
    .toUpperCase();
  const aliases = {
    MONDAY: 'LUNDI',
    TUESDAY: 'MARDI',
    WEDNESDAY: 'MERCREDI',
    THURSDAY: 'JEUDI',
    FRIDAY: 'VENDREDI',
  };
  return aliases[normalized] || normalized;
}

function getErrorMessage(error) {
  return error.response?.data?.message || error.message || 'Impossible de charger l’emploi du temps.';
}

function getSessionTitle(session) {
  return session.moduleIntitule || session.module?.intitule || session.module?.nom || 'Séance';
}

function getTeacherName(session) {
  if (session.enseignantNom) return session.enseignantNom;
  if (session.enseignant) {
    return [session.enseignant.prenom, session.enseignant.nom].filter(Boolean).join(' ');
  }
  return '';
}

function formatTime(time) {
  return time ? String(time).slice(0, 5) : '--:--';
}

function TimetablePage() {
  const { user, role } = useSelector((state) => state.auth);
  const [semesters, setSemesters] = useState([]);
  const [selectedSemesterId, setSelectedSemesterId] = useState('');
  const [sessions, setSessions] = useState([]);
  const [semestersLoading, setSemestersLoading] = useState(true);
  const [sessionsLoading, setSessionsLoading] = useState(false);
  const [error, setError] = useState('');
  const [reload, setReload] = useState(0);

  useEffect(() => {
    let active = true;

    const loadSemesters = async () => {
      if (!user?.id || !['ENSEIGNANT', 'ETUDIANT'].includes(role)) {
        setSemesters([]);
        setError('Le profil connecté ne permet pas de consulter un emploi du temps.');
        setSemestersLoading(false);
        return;
      }

      setSemestersLoading(true);
      setError('');
      const profilePath = role === 'ENSEIGNANT' ? 'enseignant' : 'etudiant';
      try {
        const { data } = await axiosClient.get(
          '/emplois-du-temps/' + profilePath + '/' + user.id + '/semestres'
        );
        const options = Array.isArray(data) ? data : [];
        if (!active) return;
        setSemesters(options);
        if (role === 'ETUDIANT') {
          const stillAvailable = options.some((semester) => String(semester.id) === selectedSemesterId);
          setSelectedSemesterId(stillAvailable ? selectedSemesterId : String(options[0]?.id || ''));
        } else if (selectedSemesterId !== ALL_SEMESTERS
          && !options.some((semester) => String(semester.id) === selectedSemesterId)) {
          setSelectedSemesterId(ALL_SEMESTERS);
        }
      } catch (requestError) {
        if (active) {
          setSemesters([]);
          setError(getErrorMessage(requestError));
        }
      } finally {
        if (active) setSemestersLoading(false);
      }
    };

    loadSemesters();
    return () => { active = false; };
  // Keep the selected semester when refreshing, while refreshing its available options.
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [role, user?.id, reload]);

  useEffect(() => {
    let active = true;

    const loadSessions = async () => {
      if (semestersLoading) return;
      if (!user?.id || !['ENSEIGNANT', 'ETUDIANT'].includes(role)) {
        setSessions([]);
        setSessionsLoading(false);
        return;
      }
      if (role === 'ETUDIANT' && !selectedSemesterId) {
        setSessions([]);
        setSessionsLoading(false);
        return;
      }

      setSessionsLoading(true);
      setError('');
      const profilePath = role === 'ENSEIGNANT' ? 'enseignant' : 'etudiant';
      const params = selectedSemesterId && selectedSemesterId !== ALL_SEMESTERS
        ? { semestreId: selectedSemesterId }
        : {};
      try {
        const { data } = selectedSemesterId && selectedSemesterId !== ALL_SEMESTERS
          ? await axiosClient.get('/emplois-du-temps/semestre/' + selectedSemesterId)
          : await axiosClient.get('/emplois-du-temps/' + profilePath + '/' + user.id, { params });
        if (active) setSessions(Array.isArray(data) ? data : []);
      } catch (requestError) {
        if (active) {
          setSessions([]);
          setError(getErrorMessage(requestError));
        }
      } finally {
        if (active) setSessionsLoading(false);
      }
    };

    loadSessions();
    return () => { active = false; };
  }, [role, user?.id, selectedSemesterId, semestersLoading]);

  const sessionsByDay = useMemo(() => {
    const grouped = Object.fromEntries(WEEKDAYS.map(({ key }) => [key, []]));
    sessions.forEach((session) => {
      const key = getDayKey(session.jour);
      if (grouped[key]) grouped[key].push(session);
    });
    Object.values(grouped).forEach((daySessions) => {
      daySessions.sort((first, second) => (first.heureDebut || '').localeCompare(second.heureDebut || ''));
    });
    return grouped;
  }, [sessions]);

  const loading = semestersLoading || sessionsLoading;
  const noSemester = !loading && semesters.length === 0;

  return (
    <Stack spacing={3}>
      <Box display="flex" justifyContent="space-between" alignItems="center" gap={2} flexWrap="wrap">
        <Box>
          <Typography variant="h4" fontWeight={700}>Mon emploi du temps</Typography>
          <Typography color="text.secondary">
            Consultez vos séances de la semaine, du lundi au vendredi.
          </Typography>
        </Box>
        <Button
          variant="outlined"
          startIcon={<RefreshIcon />}
          disabled={loading}
          onClick={() => setReload((value) => value + 1)}
        >
          Actualiser
        </Button>
      </Box>

      {error && <Alert severity="error">{error}</Alert>}

      {!error && semesters.length > 0 && (
        <TextField
          select
          label="Semestre"
          size="small"
          value={selectedSemesterId}
          onChange={(event) => setSelectedSemesterId(event.target.value)}
          sx={{ maxWidth: 360 }}
        >
          {role === 'ENSEIGNANT' && <MenuItem value={ALL_SEMESTERS}>Tous les semestres</MenuItem>}
          {semesters.map((semester) => (
            <MenuItem key={semester.id} value={String(semester.id)}>
              {semester.code} — {semester.anneeUniversitaire}
            </MenuItem>
          ))}
        </TextField>
      )}

      {loading ? (
        <Box display="flex" justifyContent="center" py={8}>
          <CircularProgress aria-label="Chargement de l’emploi du temps" />
        </Box>
      ) : error ? null : noSemester ? (
        <Paper variant="outlined" sx={{ p: 5, textAlign: 'center' }}>
          <EventNoteIcon color="action" sx={{ fontSize: 42, mb: 1 }} />
          <Typography variant="h6">Aucun semestre planifié</Typography>
          <Typography color="text.secondary">
            Aucun emploi du temps n’est encore disponible pour votre profil.
          </Typography>
        </Paper>
      ) : sessions.length === 0 ? (
        <Paper variant="outlined" sx={{ p: 5, textAlign: 'center' }}>
          <EventNoteIcon color="action" sx={{ fontSize: 42, mb: 1 }} />
          <Typography variant="h6">Aucune séance planifiée</Typography>
          <Typography color="text.secondary">
            Le semestre sélectionné ne contient pas encore de séance.
          </Typography>
        </Paper>
      ) : (
        <Box
          sx={{
            display: 'grid',
            gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, minmax(220px, 1fr))', xl: 'repeat(5, minmax(180px, 1fr))' },
            gap: 2,
            alignItems: 'start',
          }}
        >
          {WEEKDAYS.map(({ key, label }) => (
            <Paper key={key} variant="outlined" sx={{ minHeight: 260, p: 1.5, bgcolor: 'grey.50' }}>
              <Typography variant="subtitle1" fontWeight={700} sx={{ mb: 1.5 }}>{label}</Typography>
              <Stack spacing={1.25}>
                {sessionsByDay[key].length === 0 ? (
                  <Typography variant="body2" color="text.secondary">Aucune séance</Typography>
                ) : sessionsByDay[key].map((session) => (
                  <Card key={session.id} variant="outlined" sx={{ borderLeft: 4, borderLeftColor: 'primary.main' }}>
                    <CardContent sx={{ '&:last-child': { pb: 1.5 }, p: 1.5 }}>
                      <Typography variant="caption" color="primary.main" fontWeight={700}>
                        {formatTime(session.heureDebut)} – {formatTime(session.heureFin)}
                      </Typography>
                      <Typography variant="body2" fontWeight={700} sx={{ mt: 0.5 }}>
                        {getSessionTitle(session)}
                      </Typography>
                      {(session.moduleCode || session.module?.code) && (
                        <Typography variant="caption" display="block" color="text.secondary">
                          Code : {session.moduleCode || session.module.code}
                        </Typography>
                      )}
                      {session.typeSeance && <Typography variant="caption" display="block" color="text.secondary">{session.typeSeance}</Typography>}
                      {session.salle && <Typography variant="caption" display="block" color="text.secondary">Salle : {session.salle}</Typography>}
                      {role === 'ETUDIANT' && getTeacherName(session) && (
                        <Typography variant="caption" display="block" color="text.secondary">
                          Enseignant : {getTeacherName(session)}
                        </Typography>
                      )}
                    </CardContent>
                  </Card>
                ))}
              </Stack>
            </Paper>
          ))}
        </Box>
      )}
    </Stack>
  );
}

export default TimetablePage;
