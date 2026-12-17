import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogContentText,
  DialogTitle,
  MenuItem,
  Paper,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import AutoFixHighIcon from '@mui/icons-material/AutoFixHigh';
import EventNoteIcon from '@mui/icons-material/EventNote';
import RestartAltIcon from '@mui/icons-material/RestartAlt';
import SeanceFormDialog from '../components/timetable/SeanceFormDialog';
import WeeklyTimetable from '../components/timetable/WeeklyTimetable';
import { formatHeure, libelleJour } from '../components/timetable/timetableFormat';
import { getModules, getSemestres } from '../services/formationService';
import {
  createSeance,
  deleteSeance,
  generateTimetable,
  getPlanningConfiguration,
  getSemestreTimetable,
  updateSeance,
} from '../services/planningService';
import { apiErrorMessage } from '../utils/apiError';

const libelleSemestre = (semestre) =>
  `${semestre.code} · ${semestre.anneeUniversitaire} · ${semestre.filiereCode}`;

/**
 * SMAR-14 (US-09) : generation automatique sans conflit et ajustements manuels de l'emploi du temps.
 */
export default function TimetableAdminPage() {
  const [semestres, setSemestres] = useState([]);
  const [configuration, setConfiguration] = useState(null);
  const [semestreId, setSemestreId] = useState('');
  const [seances, setSeances] = useState([]);
  const [modules, setModules] = useState([]);
  const [loading, setLoading] = useState(true);
  const [working, setWorking] = useState(false);
  const [error, setError] = useState('');
  const [bilan, setBilan] = useState(null);
  const [confirmRemplacer, setConfirmRemplacer] = useState(false);
  const [aSupprimer, setASupprimer] = useState(null);
  const [formulaire, setFormulaire] = useState({ open: false, seance: null, key: 0, error: '' });

  useEffect(() => {
    let active = true;
    Promise.all([getSemestres(), getPlanningConfiguration()])
      .then(([semestresData, configurationData]) => {
        if (!active) return;
        setSemestres(semestresData);
        setConfiguration(configurationData);
      })
      .catch((requestError) => active && setError(apiErrorMessage(requestError, 'Impossible de charger la planification.')))
      .finally(() => active && setLoading(false));
    return () => { active = false; };
  }, []);

  const chargerSemestre = useCallback(async (id) => {
    if (!id) {
      setSeances([]);
      setModules([]);
      return;
    }
    try {
      const [seancesData, modulesData] = await Promise.all([getSemestreTimetable(id), getModules({ semestreId: id })]);
      setSeances(seancesData);
      setModules(modulesData);
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "Impossible de charger l'emploi du temps."));
    }
  }, []);

  useEffect(() => {
    chargerSemestre(semestreId);
  }, [semestreId, chargerSemestre]);

  const semestre = useMemo(
    () => semestres.find((item) => String(item.id) === String(semestreId)),
    [semestres, semestreId],
  );
  const modulesSansEnseignant = modules.filter((module) => !module.enseignantId);

  const changerSemestre = (value) => {
    setSemestreId(value);
    setBilan(null);
    setError('');
  };

  const generer = async (remplacer) => {
    setConfirmRemplacer(false);
    setWorking(true);
    setError('');
    setBilan(null);
    try {
      const resultat = await generateTimetable(semestreId, remplacer);
      setSeances(resultat.seances);
      setBilan(resultat);
    } catch (requestError) {
      setError(apiErrorMessage(requestError, "La génération de l'emploi du temps a échoué."));
    } finally {
      setWorking(false);
    }
  };

  const ouvrirFormulaire = (seance = null) =>
    setFormulaire((previous) => ({ open: true, seance, key: previous.key + 1, error: '' }));

  const enregistrer = async (values) => {
    setWorking(true);
    try {
      if (formulaire.seance) {
        await updateSeance(formulaire.seance.id, values);
      } else {
        await createSeance(values);
      }
      setFormulaire((previous) => ({ ...previous, open: false }));
      setBilan(null);
      await chargerSemestre(semestreId);
    } catch (requestError) {
      setFormulaire((previous) => ({ ...previous, error: apiErrorMessage(requestError, "Impossible d'enregistrer la séance.") }));
    } finally {
      setWorking(false);
    }
  };

  const supprimer = async () => {
    setWorking(true);
    try {
      await deleteSeance(aSupprimer.id);
      setASupprimer(null);
      setBilan(null);
      await chargerSemestre(semestreId);
    } catch (requestError) {
      setError(apiErrorMessage(requestError, 'Suppression impossible.'));
      setASupprimer(null);
    } finally {
      setWorking(false);
    }
  };

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h4" fontWeight={700}>Emploi du temps</Typography>
        <Typography color="text.secondary">
          Génération automatique sans conflit de salle, d'enseignant ou de semestre, puis ajustements manuels.
        </Typography>
      </Box>

      {error && <Alert severity="error" onClose={() => setError('')}>{error}</Alert>}

      {loading ? (
        <Box display="flex" justifyContent="center" py={6}><CircularProgress aria-label="Chargement" /></Box>
      ) : (
        <Paper variant="outlined" sx={{ p: 2 }}>
          <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} alignItems={{ md: 'center' }}>
            <TextField select label="Semestre" value={semestreId} onChange={(event) => changerSemestre(event.target.value)}
              sx={{ minWidth: 280 }}>
              <MenuItem value="">Choisir un semestre</MenuItem>
              {semestres.map((item) => <MenuItem key={item.id} value={item.id}>{libelleSemestre(item)}</MenuItem>)}
            </TextField>
            <Button variant="contained" startIcon={<AutoFixHighIcon />} disabled={!semestreId || working}
              onClick={() => generer(false)}>
              {working ? 'Génération…' : 'Générer automatiquement'}
            </Button>
            <Button variant="outlined" color="warning" startIcon={<RestartAltIcon />}
              disabled={!semestreId || working || seances.length === 0} onClick={() => setConfirmRemplacer(true)}>
              Tout replanifier
            </Button>
            <Button variant="outlined" startIcon={<AddIcon />} disabled={!semestreId || working}
              onClick={() => ouvrirFormulaire()}>
              Ajouter une séance
            </Button>
          </Stack>
          {configuration && (
            <Typography variant="body2" color="text.secondary" sx={{ mt: 1.5 }}>
              Créneaux : {configuration.creneaux.map((c) => `${formatHeure(c.debut)}–${formatHeure(c.fin)}`).join(', ')}
              {' · '}Salles : {configuration.salles.join(', ')}
            </Typography>
          )}
        </Paper>
      )}

      {bilan && (
        <Alert severity={bilan.modulesNonPlanifies.length > 0 ? 'warning' : 'success'} onClose={() => setBilan(null)}>
          {bilan.seancesCreees} séance(s) créée(s)
          {bilan.seancesSupprimees > 0 && `, ${bilan.seancesSupprimees} ancienne(s) séance(s) remplacée(s)`}.
          {bilan.modulesNonPlanifies.length > 0 && (
            <Box component="ul" sx={{ m: 0, mt: 1, pl: 2 }}>
              {bilan.modulesNonPlanifies.map((item) => (
                <li key={item.moduleId}>{item.moduleCode} : {item.raison}</li>
              ))}
            </Box>
          )}
        </Alert>
      )}

      {semestre && modulesSansEnseignant.length > 0 && !bilan && (
        <Alert severity="info">
          Sans enseignant affecté, ces modules ne seront pas planifiés : {modulesSansEnseignant.map((m) => m.code).join(', ')}.
          Affectez-les depuis l'écran Enseignants ou Formations.
        </Alert>
      )}

      {semestre && (
        seances.length === 0 ? (
          <Paper variant="outlined" sx={{ p: 5, textAlign: 'center' }}>
            <EventNoteIcon color="action" sx={{ fontSize: 42, mb: 1 }} />
            <Typography variant="h6">Aucune séance planifiée pour {semestre.code}</Typography>
            <Typography color="text.secondary">Lancez la génération automatique ou ajoutez une séance.</Typography>
          </Paper>
        ) : (
          <WeeklyTimetable seances={seances} onEdit={(seance) => ouvrirFormulaire(seance)}
            onDelete={(seance) => setASupprimer(seance)} />
        )
      )}

      <SeanceFormDialog key={formulaire.key} open={formulaire.open} seance={formulaire.seance} modules={modules}
        configuration={configuration} submitting={working} error={formulaire.error}
        onClose={() => setFormulaire((previous) => ({ ...previous, open: false }))} onSubmit={enregistrer} />

      <Dialog open={confirmRemplacer} onClose={() => setConfirmRemplacer(false)}>
        <DialogTitle>Tout replanifier ?</DialogTitle>
        <DialogContent>
          <DialogContentText>
            Les {seances.length} séance(s) de {semestre?.code} seront supprimées, y compris les ajustements manuels,
            puis replanifiées automatiquement.
          </DialogContentText>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setConfirmRemplacer(false)} color="inherit">Annuler</Button>
          <Button onClick={() => generer(true)} color="warning" variant="contained">Replanifier</Button>
        </DialogActions>
      </Dialog>

      <Dialog open={Boolean(aSupprimer)} onClose={() => setASupprimer(null)}>
        <DialogTitle>Supprimer cette séance ?</DialogTitle>
        <DialogContent>
          <DialogContentText>
            {aSupprimer && `${aSupprimer.moduleCode} — ${libelleJour(aSupprimer.jour)} ${formatHeure(aSupprimer.heureDebut)}–${formatHeure(aSupprimer.heureFin)}, salle ${aSupprimer.salle}.`}
          </DialogContentText>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setASupprimer(null)} color="inherit" disabled={working}>Annuler</Button>
          <Button onClick={supprimer} color="error" variant="contained" disabled={working}>Supprimer</Button>
        </DialogActions>
      </Dialog>
    </Stack>
  );
}
