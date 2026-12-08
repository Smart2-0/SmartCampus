import { useEffect, useState } from 'react';
import { useSelector } from 'react-redux';
import { Alert, Card, CardContent, CircularProgress, MenuItem, Stack, Table, TableBody, TableCell, TableHead, TableRow, TextField, Typography } from '@mui/material';
import axiosClient from '../api/axiosClient';

const errorText = (error) => error.response?.data?.message || error.message || 'Impossible de charger le dossier académique.';

export default function AcademicHistoryPage() {
  const { user, role } = useSelector((state) => state.auth);
  const [students, setStudents] = useState([]);
  const [studentId, setStudentId] = useState(role === 'ETUDIANT' ? String(user?.id || '') : '');
  const [history, setHistory] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (role !== 'ADMIN') return;
    axiosClient.get('/etudiants', { params: { size: 500, sort: 'nom,asc' } })
      .then(({ data }) => setStudents(data.content || []))
      .catch((err) => setError(errorText(err)));
  }, [role]);

  useEffect(() => {
    if (!studentId) { setHistory(null); return; }
    let active = true; setLoading(true); setError('');
    axiosClient.get(`/etudiants/${studentId}/historique`)
      .then(({ data }) => { if (active) setHistory(data); })
      .catch((err) => { if (active) { setHistory(null); setError(errorText(err)); } })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [studentId]);

  return <Stack spacing={3}>
    <div><Typography variant="h4" fontWeight={700}>Historique académique</Typography>
      <Typography color="text.secondary">Semestres et notes enregistrés dans SmartCampus.</Typography></div>
    {role === 'ADMIN' && <TextField select label="Étudiant" value={studentId} onChange={(event) => setStudentId(event.target.value)}>
      <MenuItem value="">Choisir un étudiant</MenuItem>{students.map((student) => <MenuItem key={student.id} value={student.id}>{student.prenom} {student.nom} — {student.cne}</MenuItem>)}
    </TextField>}
    {error && <Alert severity="error">{error}</Alert>}
    {loading && <CircularProgress />}
    {history && <>
      <Typography variant="h6">{history.nomComplet} · CNE {history.cne}</Typography>
      {history.semestres.length === 0 && <Alert severity="info">Aucune note ou donnée de semestre n'est encore enregistrée.</Alert>}
      {history.semestres.map((semester) => <Card key={semester.semestreId} variant="outlined"><CardContent>
        <Typography variant="h6">{semester.code} · {semester.anneeUniversitaire}</Typography>
        <Typography variant="body2" color="text.secondary">Filière : {semester.filiereCode} — {semester.filiereIntitule}</Typography>
        <Typography color="text.secondary">Moyenne : {semester.moyenne ?? 'Non calculée'} · Décision : {semester.statut || 'En attente'}</Typography>
        <Table size="small" sx={{ mt: 2 }}><TableHead><TableRow><TableCell>Module</TableCell><TableCell>CC</TableCell><TableCell>Examen</TableCell><TableCell>Moyenne</TableCell><TableCell>Statut</TableCell></TableRow></TableHead>
          <TableBody>{semester.notes.map((note) => <TableRow key={note.id}><TableCell>{note.moduleCode} — {note.moduleIntitule}</TableCell><TableCell>{note.noteCC ?? '—'}</TableCell><TableCell>{note.noteExamen ?? '—'}</TableCell><TableCell>{note.moyenneModule ?? '—'}</TableCell><TableCell>{note.statutDeliberation || 'En attente'}</TableCell></TableRow>)}</TableBody>
        </Table>
      </CardContent></Card>)}
    </>}
  </Stack>;
}
