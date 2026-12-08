import { useEffect, useState } from 'react';
import { useSelector } from 'react-redux';
import DownloadIcon from '@mui/icons-material/Download';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  MenuItem,
  Paper,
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
import axiosClient from '../api/axiosClient';

function statusColor(status) {
  if (status === 'ADMIS') return 'success';
  if (status === 'RATTRAPAGE') return 'warning';
  if (status === 'AJOURNE') return 'error';
  return 'default';
}

function MyGradesPage() {
  const { user } = useSelector((state) => state.auth);
  const [semesters, setSemesters] = useState([]);
  const [semesterId, setSemesterId] = useState('');
  const [summary, setSummary] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [downloading, setDownloading] = useState(false);

  useEffect(() => {
    let active = true;
    if (!user?.id) return undefined;
    axiosClient.get('/notes/etudiant/' + user.id + '/semestres')
      .then(({ data }) => {
        if (!active) return;
        const options = Array.isArray(data) ? data : [];
        setSemesters(options);
        setSemesterId((current) => options.some((item) => String(item.id) === current)
          ? current : String(options[0]?.id || ''));
      })
      .catch((requestError) => {
        if (active) setError(requestError.response?.data?.message || 'Impossible de charger vos semestres.');
      })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [user?.id]);

  useEffect(() => {
    let active = true;
    if (!user?.id || !semesterId) {
      setSummary(null);
      return () => { active = false; };
    }
    setLoading(true);
    setError('');
    axiosClient.get('/notes/moyennes/etudiant/' + user.id + '/semestre/' + semesterId)
      .then(({ data }) => { if (active) setSummary(data); })
      .catch((requestError) => {
        if (active) {
          setSummary(null);
          setError(requestError.response?.data?.message || 'Impossible de charger les moyennes.');
        }
      })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [semesterId, user?.id]);

  const downloadTranscript = async () => {
    if (!user?.id) return;
    setDownloading(true);
    setError('');
    try {
      const { data } = await axiosClient.get(`/notes/releve/${user.id}/pdf`, { responseType: 'blob' });
      const url = window.URL.createObjectURL(data);
      const link = document.createElement('a');
      link.href = url;
      link.download = `releve-notes-${user.id}.pdf`;
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
    } catch {
      setError('Impossible de télécharger le relevé PDF. Réessayez dans un instant.');
    } finally {
      setDownloading(false);
    }
  };

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h4" fontWeight={700}>Mes notes et résultats</Typography>
        <Typography color="text.secondary">Moyennes calculées selon le barème 40/60, puis pondérées par les coefficients.</Typography>
      </Box>
      {error && <Alert severity="error">{error}</Alert>}
      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} alignItems={{ sm: 'center' }}>
        <TextField select label="Semestre" value={semesterId} onChange={(event) => setSemesterId(event.target.value)}
          disabled={semesters.length === 0} sx={{ maxWidth: 360, flexGrow: 1 }}>
          {semesters.length === 0 && <MenuItem value="">Aucun semestre</MenuItem>}
          {semesters.map((semester) => (
            <MenuItem key={semester.id} value={String(semester.id)}>
              {semester.code} — {semester.anneeUniversitaire}
            </MenuItem>
          ))}
        </TextField>
        <Button variant="outlined" startIcon={<DownloadIcon />} disabled={!user?.id || downloading}
          onClick={downloadTranscript}>
          {downloading ? 'Téléchargement…' : 'Télécharger le relevé PDF'}
        </Button>
      </Stack>
      {loading ? <Box display="flex" justifyContent="center" py={6}><CircularProgress /></Box> : !error && !semesters.length ? (
        <Alert severity="info">Aucun semestre n’est encore associé à votre filière.</Alert>
      ) : summary ? (
        <>
          <Card variant="outlined">
            <CardContent>
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} alignItems={{ sm: 'center' }}>
                <Box sx={{ flexGrow: 1 }}>
                  <Typography variant="overline" color="text.secondary">Résultat du semestre {summary.semestreCode}</Typography>
                  <Typography variant="h4" fontWeight={700}>
                    {summary.moyenneSemestre == null ? 'En attente des notes' : Number(summary.moyenneSemestre).toFixed(2) + ' / 20'}
                  </Typography>
                </Box>
                {summary.statutDeliberation && <Chip color={statusColor(summary.statutDeliberation)} label={summary.statutDeliberation} />}
              </Stack>
            </CardContent>
          </Card>
          {summary.modules?.length ? (
            <TableContainer component={Paper} variant="outlined">
              <Table size="small">
                <TableHead>
                  <TableRow>
                    <TableCell>Module</TableCell><TableCell>Coefficient</TableCell><TableCell>CC</TableCell>
                    <TableCell>Examen</TableCell><TableCell>Moyenne</TableCell><TableCell>Décision</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {summary.modules.map((module) => (
                    <TableRow key={module.moduleId}>
                      <TableCell><strong>{module.moduleCode}</strong> — {module.moduleIntitule}</TableCell>
                      <TableCell>{module.coefficient}</TableCell>
                      <TableCell>{module.noteCC ?? '—'}</TableCell>
                      <TableCell>{module.noteExamen ?? '—'}</TableCell>
                      <TableCell>{module.moyenneModule == null ? 'En attente' : Number(module.moyenneModule).toFixed(2)}</TableCell>
                      <TableCell>{module.statutDeliberation
                        ? <Chip size="small" color={statusColor(module.statutDeliberation)} label={module.statutDeliberation} />
                        : '—'}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </TableContainer>
          ) : (
            <Alert severity="info">Aucune note n’a encore été saisie pour ce semestre.</Alert>
          )}
        </>
      ) : null}
    </Stack>
  );
}

export default MyGradesPage;
