import { useEffect, useMemo, useState } from 'react';
import { useSelector } from 'react-redux';
import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
  MenuItem,
  Paper,
  Snackbar,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  TextField,
  Typography,
} from '@mui/material';
import SaveIcon from '@mui/icons-material/Save';
import axiosClient from '../api/axiosClient';

function statusColor(status) {
  if (status === 'ADMIS') return 'success';
  if (status === 'RATTRAPAGE') return 'warning';
  if (status === 'AJOURNE') return 'error';
  return 'default';
}

function GradeEntryPage() {
  const { role } = useSelector((state) => state.auth);
  const [modules, setModules] = useState([]);
  const [moduleId, setModuleId] = useState('');
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [savingId, setSavingId] = useState(null);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  useEffect(() => {
    let active = true;
    axiosClient.get('/notes/modules')
      .then(({ data }) => {
        if (active) setModules(Array.isArray(data) ? data : []);
      })
      .catch((requestError) => {
        if (active) setError(requestError.response?.data?.message || 'Impossible de charger les modules.');
      })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, []);

  useEffect(() => {
    let active = true;
    const selectedModule = modules.find((item) => String(item.id) === moduleId);
    if (!selectedModule) {
      setRows([]);
      return () => { active = false; };
    }

    setLoading(true);
    setError('');
    Promise.all([
      axiosClient.get('/etudiants', { params: { filiereId: selectedModule.filiereId, size: 100, sort: 'nom,asc' } }),
      axiosClient.get('/notes/module/' + selectedModule.id),
    ])
      .then(([{ data: studentsData }, { data: notesData }]) => {
        if (!active) return;
        const students = Array.isArray(studentsData?.content) ? studentsData.content : [];
        const existingNotes = new Map((Array.isArray(notesData) ? notesData : [])
          .map((note) => [note.etudiantId, note]));
        setRows(students.map((student) => {
          const note = existingNotes.get(student.id);
          return {
            etudiantId: student.id,
            nomComplet: [student.prenom, student.nom].filter(Boolean).join(' '),
            cne: student.cne,
            noteId: note?.id || null,
            noteCC: note?.noteCC == null ? '' : String(note.noteCC),
            noteExamen: note?.noteExamen == null ? '' : String(note.noteExamen),
            moyenneModule: note?.moyenneModule ?? null,
            statutDeliberation: note?.statutDeliberation ?? null,
          };
        }));
      })
      .catch((requestError) => {
        if (active) {
          setRows([]);
          setError(requestError.response?.data?.message || 'Impossible de charger les étudiants et leurs notes.');
        }
      })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [moduleId, modules]);

  const selectedModule = useMemo(
    () => modules.find((item) => String(item.id) === moduleId),
    [moduleId, modules]
  );

  const updateGrade = (studentId, field, value) => {
    setRows((current) => current.map((row) => row.etudiantId === studentId
      ? { ...row, [field]: value, moyenneModule: null, statutDeliberation: null }
      : row));
  };

  const saveRow = async (row) => {
    const values = [row.noteCC, row.noteExamen].filter((value) => value !== '');
    if (!values.length || values.some((value) => !Number.isFinite(Number(value)) || Number(value) < 0 || Number(value) > 20)) {
      setError('Renseignez au moins une note, comprise entre 0 et 20.');
      return;
    }
    setSavingId(row.etudiantId);
    setError('');
    try {
      const payload = {
        etudiantId: row.etudiantId,
        moduleId: selectedModule.id,
        noteCC: row.noteCC === '' ? null : Number(row.noteCC),
        noteExamen: row.noteExamen === '' ? null : Number(row.noteExamen),
      };
      const { data } = row.noteId
        ? await axiosClient.put('/notes/' + row.noteId, payload)
        : await axiosClient.post('/notes', payload);
      setRows((current) => current.map((item) => item.etudiantId === row.etudiantId
        ? { ...item, noteId: data.id, moyenneModule: data.moyenneModule, statutDeliberation: data.statutDeliberation }
        : item));
      setNotice('Notes enregistrées pour ' + row.nomComplet + '.');
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'Échec de l’enregistrement des notes.');
    } finally {
      setSavingId(null);
    }
  };

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h4" fontWeight={700}>Saisie des notes</Typography>
        <Typography color="text.secondary">Les moyennes sont calculées automatiquement selon le barème 40/60.</Typography>
      </Box>

      {error && <Alert severity="error" onClose={() => setError('')}>{error}</Alert>}

      <TextField
        select
        label="Module"
        value={moduleId}
        onChange={(event) => setModuleId(event.target.value)}
        disabled={loading && modules.length === 0}
        sx={{ maxWidth: 520 }}
      >
        <MenuItem value="">Sélectionner un module</MenuItem>
        {modules.map((module) => (
          <MenuItem key={module.id} value={String(module.id)}>
            {module.code} — {module.intitule} · {module.semestreCode}
          </MenuItem>
        ))}
      </TextField>

      {loading ? (
        <Box display="flex" justifyContent="center" py={6}><CircularProgress /></Box>
      ) : modules.length === 0 ? (
        <Alert severity="info">
          {role === 'ENSEIGNANT'
            ? 'Aucun module ne vous est affecté par une séance. Demandez à l’Admin de vérifier les affectations.'
            : 'Aucun module n’est encore configuré.'}
        </Alert>
      ) : selectedModule && rows.length === 0 ? (
        <Alert severity="info">Aucun étudiant actif n’est inscrit dans la filière de ce module.</Alert>
      ) : selectedModule ? (
        <TableContainer component={Paper} variant="outlined">
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>Étudiant</TableCell>
                <TableCell>CNE</TableCell>
                <TableCell>Contrôle continu / 20</TableCell>
                <TableCell>Examen / 20</TableCell>
                <TableCell>Moyenne</TableCell>
                <TableCell>Décision</TableCell>
                <TableCell align="right">Action</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {rows.map((row) => (
                <TableRow key={row.etudiantId}>
                  <TableCell>{row.nomComplet}</TableCell>
                  <TableCell>{row.cne}</TableCell>
                  <TableCell>
                    <TextField type="number" size="small" value={row.noteCC} inputProps={{ min: 0, max: 20, step: 0.01 }}
                      onChange={(event) => updateGrade(row.etudiantId, 'noteCC', event.target.value)} sx={{ width: 120 }} />
                  </TableCell>
                  <TableCell>
                    <TextField type="number" size="small" value={row.noteExamen} inputProps={{ min: 0, max: 20, step: 0.01 }}
                      onChange={(event) => updateGrade(row.etudiantId, 'noteExamen', event.target.value)} sx={{ width: 120 }} />
                  </TableCell>
                  <TableCell>{row.moyenneModule == null ? '—' : Number(row.moyenneModule).toFixed(2)}</TableCell>
                  <TableCell>{row.statutDeliberation
                    ? <Chip size="small" color={statusColor(row.statutDeliberation)} label={row.statutDeliberation} />
                    : '—'}</TableCell>
                  <TableCell align="right">
                    <Button size="small" startIcon={savingId === row.etudiantId ? <CircularProgress size={14} /> : <SaveIcon />}
                      disabled={savingId === row.etudiantId} onClick={() => saveRow(row)}>
                      Enregistrer
                    </Button>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      ) : null}

      <Snackbar open={Boolean(notice)} autoHideDuration={3500} onClose={() => setNotice('')}>
        <Alert severity="success" variant="filled" onClose={() => setNotice('')}>{notice}</Alert>
      </Snackbar>
    </Stack>
  );
}

export default GradeEntryPage;
