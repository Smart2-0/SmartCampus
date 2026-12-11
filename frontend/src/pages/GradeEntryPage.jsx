import { useEffect, useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
  InputAdornment,
  LinearProgress,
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
  Tooltip,
  Typography,
} from '@mui/material';
import SaveIcon from '@mui/icons-material/Save';
import SearchIcon from '@mui/icons-material/Search';
import UndoIcon from '@mui/icons-material/Undo';
import StatutChip from '../components/notes/StatutChip';
import { formatDateHeure, formatNote, noteVersTexte, parseNote } from '../components/notes/noteFormat';
import { deleteNote, getGradableModules, getGradeSheet, saveNote } from '../services/noteService';
import { apiErrorMessage } from '../utils/apiError';

const libelleModule = (module) =>
  `${module.code} — ${module.intitule} · ${module.semestreCode} ${module.filiereCode} ${module.anneeUniversitaire}`;

function NoteField({ label, nom, texte, erreur, disabled, onChange }) {
  return (
    <TextField
      size="small"
      value={texte}
      onChange={(event) => onChange(event.target.value)}
      disabled={disabled}
      error={Boolean(erreur)}
      helperText={erreur || undefined}
      placeholder="—"
      sx={{ width: 110 }}
      slotProps={{ htmlInput: { inputMode: 'decimal', 'aria-label': `${label} de ${nom}` } }}
    />
  );
}

/**
 * SMAR-16 (US-11) : feuille de notes d'un module. L'enseignant ne voit que ses modules ; l'Admin les voit tous.
 * Les lignes modifiées sont enregistrées une par une : une erreur sur un étudiant ne bloque pas les autres.
 */
export default function GradeEntryPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const [modules, setModules] = useState([]);
  const [modulesLoading, setModulesLoading] = useState(true);
  const [feuille, setFeuille] = useState(null);
  const [feuilleLoading, setFeuilleLoading] = useState(false);
  const [error, setError] = useState('');
  const [drafts, setDrafts] = useState({});
  const [recherche, setRecherche] = useState('');
  const [saving, setSaving] = useState(false);
  const [bilan, setBilan] = useState(null);
  const [reloadKey, setReloadKey] = useState(0);

  const moduleId = searchParams.get('module') ?? (modules[0] ? String(modules[0].id) : null);

  useEffect(() => {
    let active = true;
    getGradableModules()
      .then((data) => { if (active) setModules(data); })
      .catch((requestError) => {
        if (active) setError(apiErrorMessage(requestError, 'Impossible de charger vos modules.'));
      })
      .finally(() => { if (active) setModulesLoading(false); });
    return () => { active = false; };
  }, [reloadKey]);

  useEffect(() => {
    if (!moduleId) return undefined;
    let active = true;
    setFeuilleLoading(true);
    getGradeSheet(moduleId)
      .then((data) => { if (active) { setFeuille(data); setError(''); } })
      .catch((requestError) => {
        if (active) {
          setFeuille(null);
          setError(apiErrorMessage(requestError, 'Impossible de charger la feuille de notes.'));
        }
      })
      .finally(() => { if (active) setFeuilleLoading(false); });
    return () => { active = false; };
  }, [moduleId, reloadKey]);

  const lignes = useMemo(() => (feuille?.lignes ?? []).map((ligne) => {
    const draft = drafts[ligne.etudiantId];
    const ccTexte = draft ? draft.cc : noteVersTexte(ligne.noteCC);
    const examTexte = draft ? draft.exam : noteVersTexte(ligne.noteExamen);
    const cc = parseNote(ccTexte);
    const exam = parseNote(examTexte);
    const modifie = Boolean(draft) && Boolean(cc.error || exam.error
      || cc.value !== ligne.noteCC || exam.value !== ligne.noteExamen);
    return { ...ligne, ccTexte, examTexte, cc, exam, modifie };
  }), [feuille, drafts]);

  const aEnregistrer = lignes.filter((ligne) => ligne.modifie);
  const invalides = aEnregistrer.filter((ligne) => ligne.cc.error || ligne.exam.error);
  const filtre = recherche.trim().toLowerCase();
  const lignesAffichees = filtre
    ? lignes.filter((ligne) => `${ligne.nomComplet} ${ligne.cne}`.toLowerCase().includes(filtre))
    : lignes;

  const changerModule = (value) => {
    setSearchParams({ module: value });
    setDrafts({});
    setBilan(null);
    setRecherche('');
  };

  const changerNote = (ligne, champ, valeur) => {
    setDrafts((precedents) => {
      const courant = precedents[ligne.etudiantId]
        ?? { cc: noteVersTexte(ligne.noteCC), exam: noteVersTexte(ligne.noteExamen) };
      return { ...precedents, [ligne.etudiantId]: { ...courant, [champ]: valeur } };
    });
  };

  const enregistrer = async () => {
    setSaving(true);
    setBilan(null);
    const erreurs = [];
    const echecs = {};
    let enregistrees = 0;
    for (const ligne of aEnregistrer) {
      try {
        if (ligne.cc.value === null && ligne.exam.value === null) {
          if (ligne.noteId) await deleteNote(ligne.noteId);
        } else {
          await saveNote({
            etudiantId: ligne.etudiantId,
            moduleId: feuille.module.id,
            noteCC: ligne.cc.value,
            noteExamen: ligne.exam.value,
          });
        }
        enregistrees += 1;
      } catch (requestError) {
        erreurs.push({ nom: ligne.nomComplet, message: apiErrorMessage(requestError, "Échec de l'enregistrement.") });
        echecs[ligne.etudiantId] = drafts[ligne.etudiantId];
      }
    }
    // Les saisies en échec restent dans le tableau pour être corrigées.
    setDrafts(echecs);
    setBilan({ enregistrees, erreurs });
    setSaving(false);
    setReloadKey((cle) => cle + 1);
  };

  const infos = feuille?.module;
  const avancement = infos && infos.etudiantsInscrits > 0
    ? Math.round((infos.notesCompletes / infos.etudiantsInscrits) * 100)
    : 0;

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h4" fontWeight={700}>Saisie des notes</Typography>
        <Typography color="text.secondary">
          Notes de contrôle continu et d'examen, entre 0 et 20. La moyenne (CC 40 %, examen 60 %) et le statut
          sont calculés à l'enregistrement.
        </Typography>
      </Box>

      {error && <Alert severity="error">{error}</Alert>}

      {modulesLoading ? (
        <Box display="flex" justifyContent="center" py={6}><CircularProgress aria-label="Chargement des modules" /></Box>
      ) : modules.length === 0 ? (
        <Alert severity="info">
          Aucun module ne vous est affecté : vous ne pouvez saisir que les notes de vos propres modules.
        </Alert>
      ) : (
        <>
          <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} alignItems={{ md: 'center' }}>
            <TextField
              select
              size="small"
              label="Module"
              value={moduleId ?? ''}
              onChange={(event) => changerModule(event.target.value)}
              disabled={aEnregistrer.length > 0 || saving}
              helperText={aEnregistrer.length > 0 ? 'Enregistrez ou annulez vos modifications pour changer de module.' : ' '}
              sx={{ minWidth: { md: 520 } }}
            >
              {modules.map((option) => (
                <MenuItem key={option.id} value={String(option.id)}>
                  {libelleModule(option)} ({option.notesCompletes}/{option.etudiantsInscrits})
                </MenuItem>
              ))}
            </TextField>
            <TextField
              size="small"
              label="Rechercher un étudiant"
              value={recherche}
              onChange={(event) => setRecherche(event.target.value)}
              helperText=" "
              slotProps={{
                input: { startAdornment: <InputAdornment position="start"><SearchIcon fontSize="small" /></InputAdornment> },
              }}
            />
          </Stack>

          {infos && (
            <Paper variant="outlined" sx={{ p: 2 }}>
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} justifyContent="space-between">
                <Box>
                  <Typography fontWeight={700}>{infos.code} — {infos.intitule}</Typography>
                  <Typography variant="body2" color="text.secondary">
                    {infos.semestreCode} · {infos.filiereCode} · {infos.anneeUniversitaire} · coefficient {infos.coefficient}
                    {' · '}enseignant : {infos.enseignantNomComplet ?? 'non affecté'}
                  </Typography>
                </Box>
                <Box minWidth={220}>
                  <Typography variant="body2" color="text.secondary">
                    Notes complètes : {infos.notesCompletes} / {infos.etudiantsInscrits} étudiants inscrits
                  </Typography>
                  <LinearProgress variant="determinate" value={avancement} sx={{ mt: 1, height: 8, borderRadius: 4 }} />
                </Box>
              </Stack>
            </Paper>
          )}

          {bilan && (
            <Alert severity={bilan.erreurs.length ? 'warning' : 'success'} onClose={() => setBilan(null)}>
              {bilan.enregistrees} modification(s) enregistrée(s).
              {bilan.erreurs.length > 0 && (
                <Box component="ul" sx={{ m: 0, pl: 2 }}>
                  {bilan.erreurs.map((erreur, index) => <li key={`${erreur.nom}-${index}`}>{erreur.nom} : {erreur.message}</li>)}
                </Box>
              )}
            </Alert>
          )}

          <Stack direction="row" spacing={1} justifyContent="flex-end">
            <Button startIcon={<UndoIcon />} disabled={aEnregistrer.length === 0 || saving} onClick={() => setDrafts({})}>
              Annuler les modifications
            </Button>
            <Button
              variant="contained"
              startIcon={saving ? <CircularProgress size={18} color="inherit" /> : <SaveIcon />}
              disabled={aEnregistrer.length === 0 || invalides.length > 0 || saving}
              onClick={enregistrer}
            >
              Enregistrer ({aEnregistrer.length})
            </Button>
          </Stack>

          {feuilleLoading && !feuille ? (
            <Box display="flex" justifyContent="center" py={6}><CircularProgress aria-label="Chargement de la feuille de notes" /></Box>
          ) : feuille && lignes.length === 0 ? (
            <Alert severity="info">Aucun étudiant actif n'est inscrit dans la filière {infos?.filiereCode}.</Alert>
          ) : feuille && (
            <TableContainer component={Paper} sx={{ opacity: feuilleLoading ? 0.6 : 1 }}>
              <Table size="small">
                <TableHead>
                  <TableRow>
                    <TableCell>Étudiant</TableCell>
                    <TableCell>Note CC</TableCell>
                    <TableCell>Note examen</TableCell>
                    <TableCell align="right">Moyenne</TableCell>
                    <TableCell>Statut</TableCell>
                    <TableCell>Dernière saisie</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {lignesAffichees.map((ligne) => (
                    <TableRow key={ligne.etudiantId} sx={ligne.modifie ? { bgcolor: 'action.hover' } : undefined}>
                      <TableCell>
                        <Typography fontWeight={600}>{ligne.nomComplet}</Typography>
                        <Typography variant="body2" color="text.secondary">{ligne.cne}</Typography>
                        {!ligne.modifiable && (
                          <Tooltip title="Ligne en lecture seule">
                            <Chip size="small" variant="outlined" label={ligne.motifLectureSeule} sx={{ mt: 0.5 }} />
                          </Tooltip>
                        )}
                      </TableCell>
                      <TableCell>
                        <NoteField label="Note de CC" nom={ligne.nomComplet} texte={ligne.ccTexte} erreur={ligne.cc.error}
                          disabled={!ligne.modifiable || saving} onChange={(valeur) => changerNote(ligne, 'cc', valeur)} />
                      </TableCell>
                      <TableCell>
                        <NoteField label="Note d'examen" nom={ligne.nomComplet} texte={ligne.examTexte} erreur={ligne.exam.error}
                          disabled={!ligne.modifiable || saving} onChange={(valeur) => changerNote(ligne, 'exam', valeur)} />
                      </TableCell>
                      <TableCell align="right">{ligne.modifie ? '…' : formatNote(ligne.moyenneModule)}</TableCell>
                      <TableCell>
                        {ligne.modifie
                          ? <Chip size="small" color="info" variant="outlined" label="Non enregistré" />
                          : <StatutChip statut={ligne.statutDeliberation} emptyLabel={ligne.noteId ? 'Incomplet' : 'Non saisi'} />}
                      </TableCell>
                      <TableCell>
                        <Typography variant="body2">{formatDateHeure(ligne.dateSaisie)}</Typography>
                        {ligne.saisiePar && <Typography variant="body2" color="text.secondary">{ligne.saisiePar}</Typography>}
                      </TableCell>
                    </TableRow>
                  ))}
                  {lignesAffichees.length === 0 && (
                    <TableRow>
                      <TableCell colSpan={6} align="center">Aucun étudiant ne correspond à la recherche.</TableCell>
                    </TableRow>
                  )}
                </TableBody>
              </Table>
            </TableContainer>
          )}
        </>
      )}
    </Stack>
  );
}
