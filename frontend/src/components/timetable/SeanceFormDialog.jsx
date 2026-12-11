import { useState } from 'react';
import {
  Alert,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  MenuItem,
  Stack,
  TextField,
} from '@mui/material';
import { JOURS, TYPE_LABELS, formatHeure } from './timetableFormat';

const PERSONNALISE = 'personnalise';

const creneauKey = (debut, fin) => `${formatHeure(debut)}-${formatHeure(fin)}`;

function initialValues(seance, configuration) {
  const premierCreneau = configuration?.creneaux?.[0];
  if (seance) {
    return {
      moduleId: String(seance.moduleId),
      jour: seance.jour,
      heureDebut: formatHeure(seance.heureDebut),
      heureFin: formatHeure(seance.heureFin),
      salle: seance.salle,
      typeSeance: seance.typeSeance,
    };
  }
  return {
    moduleId: '',
    jour: 'LUNDI',
    heureDebut: formatHeure(premierCreneau?.debut || '08:30'),
    heureFin: formatHeure(premierCreneau?.fin || '10:30'),
    salle: configuration?.salles?.[0] || '',
    typeSeance: 'COURS',
  };
}

/**
 * Ajout / modification manuelle d'une seance. Le backend verifie les conflits et renvoie
 * un message explicite (409), affiche dans la fenetre.
 */
export default function SeanceFormDialog({ open, seance, modules, configuration, submitting, error, onClose, onSubmit }) {
  // Le parent remonte le composant (prop `key`) a chaque ouverture : l'etat repart des valeurs initiales.
  const [values, setValues] = useState(() => initialValues(seance, configuration));

  const creneaux = configuration?.creneaux || [];
  const salles = configuration?.salles || [];
  const creneauActuel = creneaux.some((c) => creneauKey(c.debut, c.fin) === `${values.heureDebut}-${values.heureFin}`)
    ? `${values.heureDebut}-${values.heureFin}`
    : PERSONNALISE;
  const sallesProposees = salles.includes(values.salle) || !values.salle ? salles : [...salles, values.salle];

  const set = (name, value) => setValues((previous) => ({ ...previous, [name]: value }));

  const handleCreneau = (value) => {
    if (value === PERSONNALISE) return;
    const [heureDebut, heureFin] = value.split('-');
    setValues((previous) => ({ ...previous, heureDebut, heureFin }));
  };

  const handleSubmit = (event) => {
    event.preventDefault();
    onSubmit({ ...values, moduleId: Number(values.moduleId) });
  };

  return (
    <Dialog open={open} onClose={submitting ? undefined : onClose} maxWidth="sm" fullWidth>
      <form onSubmit={handleSubmit}>
        <DialogTitle>{seance ? 'Modifier la séance' : 'Ajouter une séance'}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            {error && <Alert severity="error">{error}</Alert>}
            <TextField select required label="Module" value={values.moduleId}
              onChange={(event) => set('moduleId', event.target.value)}
              helperText="Seuls les modules avec un enseignant actif peuvent être planifiés.">
              {modules.map((module) => (
                <MenuItem key={module.id} value={String(module.id)} disabled={!module.enseignantId}>
                  {module.code} — {module.intitule} ({module.enseignantNomComplet || 'sans enseignant'})
                </MenuItem>
              ))}
            </TextField>
            <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
              <TextField select required fullWidth label="Jour" value={values.jour}
                onChange={(event) => set('jour', event.target.value)}>
                {JOURS.map(({ key, label }) => <MenuItem key={key} value={key}>{label}</MenuItem>)}
              </TextField>
              <TextField select required fullWidth label="Type" value={values.typeSeance}
                onChange={(event) => set('typeSeance', event.target.value)}>
                {(configuration?.typesSeance || Object.keys(TYPE_LABELS)).map((type) => (
                  <MenuItem key={type} value={type}>{TYPE_LABELS[type] || type}</MenuItem>
                ))}
              </TextField>
            </Stack>
            <TextField select label="Créneau" value={creneauActuel} onChange={(event) => handleCreneau(event.target.value)}>
              {creneaux.map((creneau) => {
                const key = creneauKey(creneau.debut, creneau.fin);
                return <MenuItem key={key} value={key}>{formatHeure(creneau.debut)} – {formatHeure(creneau.fin)}</MenuItem>;
              })}
              <MenuItem value={PERSONNALISE} disabled>Horaire personnalisé (saisir ci-dessous)</MenuItem>
            </TextField>
            <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
              <TextField required fullWidth type="time" label="Début" value={values.heureDebut}
                onChange={(event) => set('heureDebut', event.target.value)}
                slotProps={{ inputLabel: { shrink: true } }} />
              <TextField required fullWidth type="time" label="Fin" value={values.heureFin}
                onChange={(event) => set('heureFin', event.target.value)}
                slotProps={{ inputLabel: { shrink: true } }} />
            </Stack>
            <TextField select required label="Salle" value={values.salle}
              onChange={(event) => set('salle', event.target.value)}>
              {sallesProposees.map((salle) => <MenuItem key={salle} value={salle}>{salle}</MenuItem>)}
            </TextField>
          </Stack>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={onClose} disabled={submitting} color="inherit">Annuler</Button>
          <Button type="submit" variant="contained" disabled={submitting || !values.moduleId}>
            {submitting ? 'Vérification…' : 'Enregistrer'}
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
