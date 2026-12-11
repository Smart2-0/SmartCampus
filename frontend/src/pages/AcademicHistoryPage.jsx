import { useEffect, useState } from 'react';
import { useSelector } from 'react-redux';
import { useNavigate, useParams } from 'react-router-dom';
import {
  Alert,
  Autocomplete,
  Box,
  Card,
  CardContent,
  Chip,
  CircularProgress,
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

const STATUT_META = {
  ADMIS: { label: 'Admis', color: 'success' },
  RATTRAPAGE: { label: 'Rattrapage', color: 'warning' },
  AJOURNE: { label: 'Ajourné', color: 'error' },
};

const errorText = (error) => {
  if (error.response?.status === 403) return "Vous n'avez pas accès à cet historique académique.";
  if (error.response?.status === 404) return 'Aucun dossier étudiant ne correspond à ce compte.';
  return error.response?.data?.message || error.message || "Impossible de charger l'historique académique.";
};

const formatNote = (value) => (value === null || value === undefined ? '—' : Number(value).toFixed(2));

const studentLabel = (student) =>
  `${student.prenom} ${student.nom} — ${student.cne}${student.actif === false ? ' (désactivé)' : ''}`;

function StatutChip({ statut }) {
  if (!statut) return <Chip size="small" variant="outlined" label="En attente" />;
  const meta = STATUT_META[statut] || { label: statut, color: 'default' };
  return <Chip size="small" color={meta.color} label={meta.label} />;
}

/** Recherche d'un étudiant côté serveur (actifs et désactivés), sans charger toute la liste. */
function StudentSearch({ onSelect }) {
  const [input, setInput] = useState('');
  const [options, setOptions] = useState([]);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    let active = true;
    const timer = setTimeout(async () => {
      setLoading(true);
      try {
        const { data } = await axiosClient.get('/etudiants', {
          params: { search: input.trim() || undefined, size: 20, sort: 'nom,asc', inclureInactifs: true },
        });
        if (active) setOptions(data.content || []);
      } catch {
        if (active) setOptions([]);
      } finally {
        if (active) setLoading(false);
      }
    }, 300);
    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, [input]);

  return (
    <Autocomplete
      options={options}
      loading={loading}
      filterOptions={(items) => items}
      getOptionLabel={studentLabel}
      isOptionEqualToValue={(option, value) => option.id === value.id}
      onInputChange={(_, value) => setInput(value)}
      onChange={(_, student) => student && onSelect(student.id)}
      noOptionsText="Aucun étudiant trouvé"
      loadingText="Recherche…"
      renderInput={(params) => (
        <TextField {...params} label="Rechercher un étudiant (nom, email ou CNE)" />
      )}
    />
  );
}

function SemesterCard({ semester }) {
  return (
    <Card variant="outlined">
      <CardContent>
        <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" gap={1} mb={2}>
          <Box>
            <Typography variant="h6">{semester.semestreCode} · {semester.anneeUniversitaire}</Typography>
            <Typography variant="body2" color="text.secondary">Filière : {semester.filiere}</Typography>
          </Box>
          <Stack direction="row" alignItems="center" gap={1}>
            {semester.complet ? (
              <Typography fontWeight={600}>Moyenne : {formatNote(semester.moyenneSemestre)} / 20</Typography>
            ) : (
              <Typography color="text.secondary">Semestre incomplet</Typography>
            )}
            <StatutChip statut={semester.statutDeliberation} />
          </Stack>
        </Stack>
        {semester.notes.length === 0 ? (
          <Typography color="text.secondary">Aucun module n'est rattaché à ce semestre.</Typography>
        ) : (
          <TableContainer>
            <Table size="small">
              <TableHead>
                <TableRow>
                  <TableCell>Module</TableCell>
                  <TableCell align="right">Coef.</TableCell>
                  <TableCell align="right">Crédits</TableCell>
                  <TableCell align="right">CC</TableCell>
                  <TableCell align="right">Examen</TableCell>
                  <TableCell align="right">Moyenne</TableCell>
                  <TableCell>Statut</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {semester.notes.map((note) => (
                  <TableRow key={note.moduleId}>
                    <TableCell>{note.moduleCode} — {note.moduleIntitule}</TableCell>
                    <TableCell align="right">{note.coefficient}</TableCell>
                    <TableCell align="right">{note.credits}</TableCell>
                    <TableCell align="right">{formatNote(note.noteCC)}</TableCell>
                    <TableCell align="right">{formatNote(note.noteExamen)}</TableCell>
                    <TableCell align="right">{formatNote(note.moyenneModule)}</TableCell>
                    <TableCell><StatutChip statut={note.statut} /></TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </TableContainer>
        )}
        {!semester.complet && semester.notes.length > 0 && (
          <Typography variant="body2" color="text.secondary" mt={1}>
            La moyenne et la décision du semestre seront calculées quand tous ses modules seront notés.
          </Typography>
        )}
      </CardContent>
    </Card>
  );
}

export default function AcademicHistoryPage() {
  const { user, role } = useSelector((state) => state.auth);
  const { id: routeId } = useParams();
  const navigate = useNavigate();
  const isStudent = role === 'ETUDIANT';
  const studentId = isStudent ? user?.id : routeId;
  const [history, setHistory] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!studentId) {
      setHistory(null);
      return undefined;
    }
    let active = true;
    setLoading(true);
    setError('');
    axiosClient.get(`/etudiants/${studentId}/historique`)
      .then(({ data }) => { if (active) setHistory(data); })
      .catch((requestError) => {
        if (active) {
          setHistory(null);
          setError(errorText(requestError));
        }
      })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [studentId]);

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h4" fontWeight={700}>
          {isStudent ? 'Mon historique académique' : 'Historique académique'}
        </Typography>
        <Typography color="text.secondary">Filières, semestres, notes et décisions enregistrés dans SmartCampus.</Typography>
      </Box>

      {!isStudent && <StudentSearch onSelect={(id) => navigate(`/etudiants/${id}/historique`)} />}

      {error && <Alert severity="error">{error}</Alert>}
      {loading && <Box display="flex" justifyContent="center" py={4}><CircularProgress /></Box>}
      {!isStudent && !studentId && !loading && (
        <Alert severity="info">Recherchez un étudiant pour afficher son historique.</Alert>
      )}

      {history && !loading && (
        <>
          <Card variant="outlined">
            <CardContent>
              <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" gap={1}>
                <Box>
                  <Typography variant="h6">{history.nomComplet}</Typography>
                  <Typography color="text.secondary">
                    CNE {history.cne} · Filière actuelle : {history.filiere || 'Non affecté'}
                  </Typography>
                </Box>
                {history.actif === false && <Chip label="Compte désactivé" />}
              </Stack>
            </CardContent>
          </Card>
          {history.semestres.length === 0 ? (
            <Alert severity="info">Aucun semestre ni aucune note ne sont encore enregistrés pour cet étudiant.</Alert>
          ) : (
            history.semestres.map((semester) => <SemesterCard key={semester.semestreId} semester={semester} />)
          )}
        </>
      )}
    </Stack>
  );
}
