import { useEffect, useState } from 'react';
import { Alert, Button, Card, CardContent, CircularProgress, MenuItem, Stack, TextField, Typography } from '@mui/material';
import AutoFixHighIcon from '@mui/icons-material/AutoFixHigh';
import axiosClient from '../api/axiosClient';

const failure = (error) => error.response?.data?.message || error.message || 'Impossible de générer le planning.';

export default function TimetableAdminPage() {
  const [semesters, setSemesters] = useState([]);
  const [semesterId, setSemesterId] = useState('');
  const [sessions, setSessions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [working, setWorking] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [modules, setModules] = useState([]);
  const [teachers, setTeachers] = useState([]);
  const [sessionForm, setSessionForm] = useState({ moduleId: '', enseignantId: '', jour: 'LUNDI', heureDebut: '08:00', heureFin: '10:00', salle: 'A101', typeSeance: 'COURS' });

  useEffect(() => {
    Promise.all([axiosClient.get('/semestres'), axiosClient.get('/modules'), axiosClient.get('/enseignants')])
      .then(([semesterResult, moduleResult, teacherResult]) => {
        setSemesters(semesterResult.data); setModules(moduleResult.data); setTeachers(teacherResult.data.filter((teacher) => teacher.actif));
      })
      .catch((err) => setError(failure(err))).finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    if (!semesterId) { setSessions([]); return; }
    axiosClient.get(`/emplois-du-temps/semestre/${semesterId}`).then(({ data }) => setSessions(data))
      .catch((err) => setError(failure(err)));
  }, [semesterId]);

  const generate = async () => {
    if (!semesterId) return;
    setWorking(true); setError(''); setSuccess('');
    try {
      const { data } = await axiosClient.post(`/emplois-du-temps/generer/${semesterId}`);
      const { data: fullTimetable } = await axiosClient.get(`/emplois-du-temps/semestre/${semesterId}`);
      setSessions(fullTimetable); setSuccess(`${data.length} séance(s) ajoutée(s).`);
    } catch (err) { setError(failure(err)); }
    finally { setWorking(false); }
  };

  const addSession = async (event) => {
    event.preventDefault(); setWorking(true); setError(''); setSuccess('');
    try {
      await axiosClient.post('/seances', { ...sessionForm, moduleId: Number(sessionForm.moduleId), enseignantId: Number(sessionForm.enseignantId) });
      const { data } = await axiosClient.get(`/emplois-du-temps/semestre/${semesterId}`);
      setSessions(data); setSuccess('Séance ajoutée.');
    } catch (err) { setError(failure(err)); }
    finally { setWorking(false); }
  };

  const semesterModules = modules.filter((module) => String(module.semestreId) === String(semesterId));
  const assignedTeachers = teachers.filter((teacher) => teacher.modules?.some(
    (module) => String(module.id) === String(sessionForm.moduleId),
  ));

  return <Stack spacing={3}>
    <div><Typography variant="h4" fontWeight={700}>Génération de l'emploi du temps</Typography>
      <Typography color="text.secondary">L'algorithme place les modules avec un enseignant affecté, du lundi au vendredi, sur des créneaux de deux heures.</Typography></div>
    {error && <Alert severity="error">{error}</Alert>}{success && <Alert severity="success">{success}</Alert>}
    {loading ? <CircularProgress /> : <TextField select label="Semestre" value={semesterId} onChange={(event) => setSemesterId(event.target.value)}>
      <MenuItem value="">Choisir un semestre</MenuItem>{semesters.map((semester) => <MenuItem key={semester.id} value={semester.id}>{semester.code} · {semester.anneeUniversitaire}</MenuItem>)}
    </TextField>}
    <Button disabled={!semesterId || working} variant="contained" startIcon={<AutoFixHighIcon />} onClick={generate}>
      {working ? 'Génération…' : 'Générer sans conflits'}
    </Button>
    <Card variant="outlined"><CardContent><Typography variant="h6" gutterBottom>Ajouter une séance manuellement</Typography>
      <Stack component="form" spacing={2} onSubmit={addSession}>
        <TextField select required label="Module" value={sessionForm.moduleId} onChange={(event) => {
          const moduleId = event.target.value;
          const teacher = teachers.find((item) => item.modules?.some((module) => String(module.id) === String(moduleId)));
          setSessionForm({ ...sessionForm, moduleId, enseignantId: teacher ? String(teacher.id) : '' });
        }}>
          {semesterModules.map((module) => <MenuItem key={module.id} value={module.id}>{module.code} — {module.intitule}</MenuItem>)}
        </TextField>
        <TextField select required label="Enseignant affecté" value={sessionForm.enseignantId}
          onChange={(event) => setSessionForm({ ...sessionForm, enseignantId: event.target.value })}
          helperText={sessionForm.moduleId && assignedTeachers.length === 0 ? 'Aucun enseignant n’est affecté à ce module.' : ''}>
          {assignedTeachers.map((teacher) => <MenuItem key={teacher.id} value={String(teacher.id)}>{teacher.prenom} {teacher.nom}</MenuItem>)}
        </TextField>
        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
          <TextField select label="Jour" value={sessionForm.jour} onChange={(event) => setSessionForm({ ...sessionForm, jour: event.target.value })}>
            {['LUNDI', 'MARDI', 'MERCREDI', 'JEUDI', 'VENDREDI'].map((day) => <MenuItem key={day} value={day}>{day}</MenuItem>)}
          </TextField>
          <TextField type="time" label="Début" value={sessionForm.heureDebut} onChange={(event) => setSessionForm({ ...sessionForm, heureDebut: event.target.value })} />
          <TextField type="time" label="Fin" value={sessionForm.heureFin} onChange={(event) => setSessionForm({ ...sessionForm, heureFin: event.target.value })} />
          <TextField label="Salle" value={sessionForm.salle} onChange={(event) => setSessionForm({ ...sessionForm, salle: event.target.value })} />
        </Stack>
        <Button type="submit" disabled={!semesterId || working} variant="outlined">Ajouter et vérifier les conflits</Button>
      </Stack>
    </CardContent></Card>
    {sessions.map((session) => <Card key={session.id} variant="outlined"><CardContent>
      <Typography fontWeight={700}>{session.jour} · {String(session.heureDebut).slice(0, 5)}–{String(session.heureFin).slice(0, 5)} · {session.salle}</Typography>
      <Typography>{session.moduleCode} — {session.moduleIntitule} · {session.enseignantPrenom} {session.enseignantNom}</Typography>
    </CardContent></Card>)}
  </Stack>;
}
