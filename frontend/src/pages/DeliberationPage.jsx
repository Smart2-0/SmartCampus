import { useEffect, useMemo, useState } from 'react';
import {
  Alert,
  Box,
  CircularProgress,
  MenuItem,
  Paper,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableFooter,
  TableHead,
  TableRow,
  TextField,
  ToggleButton,
  ToggleButtonGroup,
  Typography,
} from '@mui/material';
import DecisionBar from '../components/stats/DecisionBar';
import StatTile from '../components/stats/StatTile';
import { formatMoyenne, formatPourcentage } from '../components/stats/formatStats';
import StatutChip from '../components/notes/StatutChip';
import { STATUT_META } from '../components/notes/noteFormat';
import { getSemestres } from '../services/formationService';
import { getDeliberation } from '../services/noteService';
import { apiErrorMessage } from '../utils/apiError';

const numeroSemestre = (code) => Number.parseInt(String(code).replace(/\D/g, ''), 10) || 0;

const PLUS_RECENT_D_ABORD = (a, b) => b.anneeUniversitaire.localeCompare(a.anneeUniversitaire)
  || numeroSemestre(b.code) - numeroSemestre(a.code)
  || a.filiereCode.localeCompare(b.filiereCode);

const FILTRES = [
  { value: 'TOUS', label: 'Tous' },
  { value: 'ADMIS', label: 'Admis' },
  { value: 'RATTRAPAGE', label: 'Rattrapage' },
  { value: 'AJOURNE', label: 'Ajournés' },
  { value: 'INCOMPLET', label: 'Incomplets' },
];

const correspondAuFiltre = (resultat, filtre) => {
  if (filtre === 'TOUS') return true;
  if (filtre === 'INCOMPLET') return !resultat.complet;
  return resultat.statutDeliberation === filtre;
};

const parRang = (a, b) => (a.rang ?? Number.MAX_SAFE_INTEGER) - (b.rang ?? Number.MAX_SAFE_INTEGER)
  || a.nomComplet.localeCompare(b.nomComplet);

/**
 * SMAR-17 (US-12) : procès-verbal de délibération d'un semestre. Les moyennes et décisions sont calculées
 * par le backend avec la même règle que l'historique académique.
 */
export default function DeliberationPage() {
  const [semestres, setSemestres] = useState([]);
  const [semestreId, setSemestreId] = useState('');
  const [deliberation, setDeliberation] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [filtre, setFiltre] = useState('TOUS');
  const [tri, setTri] = useState('nom');

  useEffect(() => {
    let active = true;
    getSemestres()
      .then((data) => {
        if (!active) return;
        const tries = [...data].sort(PLUS_RECENT_D_ABORD);
        setSemestres(tries);
        if (tries.length > 0) setSemestreId(String(tries[0].id));
        else setLoading(false);
      })
      .catch((requestError) => {
        if (active) {
          setError(apiErrorMessage(requestError, 'Impossible de charger les semestres.'));
          setLoading(false);
        }
      });
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (!semestreId) return undefined;
    let active = true;
    setLoading(true);
    getDeliberation(semestreId)
      .then((data) => { if (active) { setDeliberation(data); setError(''); } })
      .catch((requestError) => {
        if (active) {
          setDeliberation(null);
          setError(apiErrorMessage(requestError, 'Impossible de calculer la délibération.'));
        }
      })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [semestreId]);

  const resultats = useMemo(() => {
    if (!deliberation) return [];
    const filtres = deliberation.resultats.filter((resultat) => correspondAuFiltre(resultat, filtre));
    return tri === 'rang' ? [...filtres].sort(parRang) : filtres;
  }, [deliberation, filtre, tri]);

  const synthese = deliberation?.synthese;

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h4" fontWeight={700}>Délibérations</Typography>
        <Typography color="text.secondary">
          Moyenne du semestre = somme des moyennes de module × coefficient, divisée par la somme des coefficients.
          La décision n'est prise que lorsque tous les modules sont notés : Admis à partir de 12, Rattrapage à
          partir de 8, Ajourné en dessous.
        </Typography>
      </Box>

      {error && <Alert severity="error">{error}</Alert>}

      {semestres.length > 0 && (
        <TextField select size="small" label="Semestre" value={semestreId} sx={{ maxWidth: 380 }}
          onChange={(event) => { setSemestreId(event.target.value); setFiltre('TOUS'); }}>
          {semestres.map((semestre) => (
            <MenuItem key={semestre.id} value={String(semestre.id)}>
              {semestre.code} · {semestre.anneeUniversitaire} · {semestre.filiereCode}
            </MenuItem>
          ))}
        </TextField>
      )}

      {!loading && semestres.length === 0 && !error && (
        <Alert severity="info">Aucun semestre n'existe encore : créez-en un dans l'écran Formations.</Alert>
      )}

      {loading && !deliberation ? (
        <Box display="flex" justifyContent="center" py={8}><CircularProgress aria-label="Calcul de la délibération" /></Box>
      ) : deliberation && (
        <Stack spacing={3} sx={{ opacity: loading ? 0.6 : 1 }}>
          <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, 1fr)', lg: 'repeat(4, 1fr)' } }}>
            <StatTile label="Étudiants délibérés" value={synthese.effectif}
              detail={`${synthese.complets} semestre(s) complet(s), ${synthese.incomplets} incomplet(s)`} />
            <StatTile label="Taux de réussite" value={formatPourcentage(synthese.tauxReussite)}
              detail="Admis parmi les semestres complets" />
            <StatTile label="Moyenne générale" value={formatMoyenne(synthese.moyenneGenerale)}
              detail="Sur 20, semestres complets" />
            <StatTile label="Écart des moyennes"
              value={synthese.complets ? `${formatMoyenne(synthese.plusBasseMoyenne)} – ${formatMoyenne(synthese.meilleureMoyenne)}` : '—'}
              detail="Plus basse – meilleure" />
          </Box>

          <Paper variant="outlined" sx={{ p: 2.5 }}>
            <Typography fontWeight={600} gutterBottom>Répartition des décisions</Typography>
            <DecisionBar synthese={synthese} />
          </Paper>

          <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} justifyContent="space-between">
            <ToggleButtonGroup size="small" exclusive value={filtre} onChange={(_, value) => value && setFiltre(value)}
              aria-label="Filtrer par décision">
              {FILTRES.map((option) => <ToggleButton key={option.value} value={option.value}>{option.label}</ToggleButton>)}
            </ToggleButtonGroup>
            <ToggleButtonGroup size="small" exclusive value={tri} onChange={(_, value) => value && setTri(value)}
              aria-label="Trier">
              <ToggleButton value="nom">Trier par nom</ToggleButton>
              <ToggleButton value="rang">Trier par rang</ToggleButton>
            </ToggleButtonGroup>
          </Stack>

          {deliberation.modules.length === 0 ? (
            <Alert severity="info">Ce semestre ne contient aucun module.</Alert>
          ) : (
            <TableContainer component={Paper}>
              <Table size="small">
                <TableHead>
                  <TableRow>
                    <TableCell>Rang</TableCell>
                    <TableCell>Étudiant</TableCell>
                    {deliberation.modules.map((module) => (
                      <TableCell key={module.moduleId} align="right">
                        <Typography variant="body2" fontWeight={600}>{module.code}</Typography>
                        <Typography variant="caption" color="text.secondary">coef. {module.coefficient}</Typography>
                      </TableCell>
                    ))}
                    <TableCell align="right">Moyenne</TableCell>
                    <TableCell>Décision</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {resultats.map((resultat) => (
                    <TableRow key={resultat.etudiantId}>
                      <TableCell>{resultat.rang ?? '—'}</TableCell>
                      <TableCell>
                        <Typography fontWeight={600}>
                          {resultat.nomComplet}{!resultat.actif && ' (désactivé)'}
                        </Typography>
                        <Typography variant="body2" color="text.secondary">{resultat.cne}</Typography>
                      </TableCell>
                      {resultat.notes.map((note) => (
                        <TableCell key={note.moduleId} align="right">
                          <Typography variant="body2" sx={{ fontVariantNumeric: 'tabular-nums' }}>
                            {formatMoyenne(note.moyenneModule)}
                          </Typography>
                          <Typography variant="caption" color="text.secondary">
                            {note.statut ? STATUT_META[note.statut]?.label : 'Non noté'}
                          </Typography>
                        </TableCell>
                      ))}
                      <TableCell align="right" sx={{ fontWeight: 700, fontVariantNumeric: 'tabular-nums' }}>
                        {formatMoyenne(resultat.moyenneSemestre)}
                      </TableCell>
                      <TableCell>
                        <StatutChip statut={resultat.statutDeliberation}
                          emptyLabel={`Incomplet (${resultat.modulesNotes}/${deliberation.modules.length})`} />
                      </TableCell>
                    </TableRow>
                  ))}
                  {resultats.length === 0 && (
                    <TableRow>
                      <TableCell colSpan={deliberation.modules.length + 4} align="center">
                        Aucun étudiant ne correspond à ce filtre.
                      </TableCell>
                    </TableRow>
                  )}
                </TableBody>
                <TableFooter>
                  <TableRow>
                    <TableCell colSpan={2}>Moyenne de la classe · admis</TableCell>
                    {deliberation.modules.map((module) => (
                      <TableCell key={module.moduleId} align="right">
                        {formatMoyenne(module.moyenneClasse)}
                        <Typography variant="caption" display="block" color="text.secondary">
                          {module.admis}/{module.notesCompletes} admis
                        </Typography>
                      </TableCell>
                    ))}
                    <TableCell align="right">{formatMoyenne(synthese.moyenneGenerale)}</TableCell>
                    <TableCell />
                  </TableRow>
                </TableFooter>
              </Table>
            </TableContainer>
          )}
        </Stack>
      )}
    </Stack>
  );
}
