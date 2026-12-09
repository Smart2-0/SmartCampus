import { useEffect, useMemo, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Checkbox,
  Chip,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogContentText,
  DialogTitle,
  FormControl,
  FormHelperText,
  IconButton,
  InputLabel,
  ListItemText,
  ListSubheader,
  MenuItem,
  OutlinedInput,
  Paper,
  Select,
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
import AddIcon from '@mui/icons-material/Add';
import EditOutlinedIcon from '@mui/icons-material/EditOutlined';
import PersonOffOutlinedIcon from '@mui/icons-material/PersonOffOutlined';
import axiosClient from '../api/axiosClient';

const EMPTY_FORM = {
  nom: '', prenom: '', email: '', motDePasse: '', matricule: '', specialite: '', grade: '',
};

const errorMessage = (error) => error.response?.data?.message || error.message || 'Une erreur est survenue.';

const fullName = (teacher) => `${teacher.prenom} ${teacher.nom}`;

export default function TeachersPage() {
  const [teachers, setTeachers] = useState([]);
  const [modules, setModules] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [reload, setReload] = useState(0);
  const [dialogMode, setDialogMode] = useState('');
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [selectedModules, setSelectedModules] = useState([]);
  const [formError, setFormError] = useState('');
  const [saving, setSaving] = useState(false);
  const [deactivateTarget, setDeactivateTarget] = useState(null);

  useEffect(() => {
    let active = true;
    setLoading(true);
    Promise.all([axiosClient.get('/enseignants'), axiosClient.get('/modules')])
      .then(([teachersResponse, modulesResponse]) => {
        if (!active) return;
        setTeachers(teachersResponse.data);
        setModules(modulesResponse.data);
      })
      .catch((requestError) => { if (active) setError(errorMessage(requestError)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [reload]);

  // Titulaire actuel de chaque module, pour l'afficher et empêcher une réaffectation silencieuse.
  const ownerByModule = useMemo(() => {
    const owners = new Map();
    teachers.forEach((teacher) => teacher.modules.forEach((module) => owners.set(module.id, teacher)));
    return owners;
  }, [teachers]);

  const moduleOptions = useMemo(() => {
    const sorted = [...modules].sort((a, b) =>
      `${a.filiereCode} ${a.semestreCode} ${a.code}`.localeCompare(`${b.filiereCode} ${b.semestreCode} ${b.code}`));
    const items = [];
    let currentGroup = '';
    sorted.forEach((module) => {
      const group = `${module.filiereCode} · ${module.semestreCode}`;
      if (group !== currentGroup) {
        currentGroup = group;
        items.push({ type: 'group', key: 'group-' + group, label: group });
      }
      items.push({ type: 'module', key: module.id, module });
    });
    return items;
  }, [modules]);

  const moduleCode = (id) => modules.find((module) => module.id === id)?.code || id;

  const openCreate = () => {
    setEditing(null);
    setForm(EMPTY_FORM);
    setSelectedModules([]);
    setFormError('');
    setDialogMode('create');
  };

  const openEdit = (teacher) => {
    setEditing(teacher);
    setForm({
      nom: teacher.nom,
      prenom: teacher.prenom,
      email: teacher.email,
      motDePasse: '',
      matricule: teacher.matricule,
      specialite: teacher.specialite,
      grade: teacher.grade,
    });
    setSelectedModules(teacher.modules.map((module) => module.id));
    setFormError('');
    setDialogMode('edit');
  };

  const setField = (field) => (event) => setForm((current) => ({ ...current, [field]: event.target.value }));

  const save = async (event) => {
    event.preventDefault();
    setSaving(true);
    setFormError('');
    const payload = {
      nom: form.nom,
      prenom: form.prenom,
      email: form.email,
      matricule: form.matricule,
      specialite: form.specialite,
      grade: form.grade,
      moduleIds: selectedModules,
    };
    try {
      if (dialogMode === 'create') {
        await axiosClient.post('/enseignants', { ...payload, motDePasse: form.motDePasse });
        setSuccess('Le profil enseignant et ses affectations ont été créés.');
      } else {
        await axiosClient.put('/enseignants/' + editing.id, payload);
        setSuccess('Le profil enseignant et ses affectations ont été enregistrés.');
      }
      setDialogMode('');
      setReload((value) => value + 1);
    } catch (requestError) {
      // Rien n'est enregistré en cas d'erreur : le formulaire reste ouvert pour corriger.
      setFormError(errorMessage(requestError));
    } finally {
      setSaving(false);
    }
  };

  const deactivate = async () => {
    if (!deactivateTarget) return;
    setSaving(true);
    setError('');
    try {
      await axiosClient.delete('/enseignants/' + deactivateTarget.id);
      setSuccess(`Le compte de ${fullName(deactivateTarget)} a été désactivé et ses modules libérés.`);
      setDeactivateTarget(null);
      setReload((value) => value + 1);
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setSaving(false);
    }
  };

  const editingInactive = dialogMode === 'edit' && editing?.actif === false;

  return (
    <Stack spacing={3}>
      <Stack direction="row" justifyContent="space-between" alignItems="center" flexWrap="wrap" gap={2}>
        <Box>
          <Typography variant="h4" fontWeight={700}>Enseignants</Typography>
          <Typography color="text.secondary">Gérer les profils enseignants et les modules qui leur sont affectés.</Typography>
        </Box>
        <Button variant="contained" startIcon={<AddIcon />} onClick={openCreate}>Créer un enseignant</Button>
      </Stack>

      {error && <Alert severity="error" onClose={() => setError('')}>{error}</Alert>}
      {success && <Alert severity="success" onClose={() => setSuccess('')}>{success}</Alert>}

      <TableContainer component={Paper}>
        <Table>
          <TableHead>
            <TableRow>
              <TableCell>Matricule</TableCell>
              <TableCell>Enseignant</TableCell>
              <TableCell>Spécialité</TableCell>
              <TableCell>Grade</TableCell>
              <TableCell>Modules affectés</TableCell>
              <TableCell>Statut</TableCell>
              <TableCell align="right">Actions</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {loading ? (
              <TableRow><TableCell colSpan={7} align="center"><CircularProgress size={24} /></TableCell></TableRow>
            ) : teachers.length === 0 ? (
              <TableRow><TableCell colSpan={7} align="center">Aucun enseignant enregistré.</TableCell></TableRow>
            ) : teachers.map((teacher) => (
              <TableRow key={teacher.id} hover>
                <TableCell>{teacher.matricule}</TableCell>
                <TableCell>
                  <Typography fontWeight={500}>{fullName(teacher)}</Typography>
                  <Typography variant="body2" color="text.secondary">{teacher.email}</Typography>
                </TableCell>
                <TableCell>{teacher.specialite}</TableCell>
                <TableCell>{teacher.grade}</TableCell>
                <TableCell>
                  {teacher.modules.length === 0 ? (
                    <Typography variant="body2" color="text.secondary">Aucun</Typography>
                  ) : (
                    <Stack direction="row" gap={0.5} flexWrap="wrap">
                      {teacher.modules.map((module) => (
                        <Tooltip key={module.id} title={`${module.intitule} (${module.filiereCode} · ${module.semestreCode})`}>
                          <Chip size="small" label={module.code} />
                        </Tooltip>
                      ))}
                    </Stack>
                  )}
                </TableCell>
                <TableCell>
                  <Chip size="small" label={teacher.actif ? 'Actif' : 'Désactivé'} color={teacher.actif ? 'success' : 'default'} />
                </TableCell>
                <TableCell align="right">
                  <IconButton aria-label={'Modifier ' + fullName(teacher)} onClick={() => openEdit(teacher)}>
                    <EditOutlinedIcon />
                  </IconButton>
                  {teacher.actif && (
                    <IconButton aria-label={'Désactiver ' + fullName(teacher)} color="error"
                      onClick={() => setDeactivateTarget(teacher)}>
                      <PersonOffOutlinedIcon />
                    </IconButton>
                  )}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </TableContainer>
      <Typography variant="body2" color="text.secondary">
        Un compte désactivé peut être réactivé depuis « Gestion des comptes » ; ses modules sont alors à réaffecter.
      </Typography>

      <Dialog open={Boolean(dialogMode)} onClose={() => !saving && setDialogMode('')} fullWidth maxWidth="sm">
        <form onSubmit={save}>
          <DialogTitle>{dialogMode === 'create' ? 'Créer un enseignant' : 'Modifier le profil et les modules'}</DialogTitle>
          <DialogContent>
            <Stack spacing={2} sx={{ pt: 1 }}>
              {formError && <Alert severity="error">{formError}</Alert>}
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
                <TextField label="Nom" value={form.nom} required fullWidth onChange={setField('nom')} />
                <TextField label="Prénom" value={form.prenom} required fullWidth onChange={setField('prenom')} />
              </Stack>
              <TextField label="Email" type="email" value={form.email} required onChange={setField('email')} />
              {dialogMode === 'create' && (
                <TextField label="Mot de passe initial" type="password" value={form.motDePasse} required
                  inputProps={{ minLength: 8, maxLength: 100 }} onChange={setField('motDePasse')} />
              )}
              <TextField label="Matricule" value={form.matricule} required inputProps={{ maxLength: 30 }}
                onChange={setField('matricule')} helperText="Exemple : ENS-2026-01" />
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
                <TextField label="Spécialité" value={form.specialite} required fullWidth onChange={setField('specialite')} />
                <TextField label="Grade" value={form.grade} required fullWidth onChange={setField('grade')} />
              </Stack>
              <FormControl disabled={editingInactive}>
                <InputLabel id="teacher-modules-label">Modules affectés</InputLabel>
                <Select
                  labelId="teacher-modules-label"
                  multiple
                  value={selectedModules}
                  onChange={(event) => setSelectedModules(event.target.value)}
                  input={<OutlinedInput label="Modules affectés" />}
                  renderValue={(ids) => (
                    <Stack direction="row" gap={0.5} flexWrap="wrap">
                      {ids.map((id) => <Chip key={id} size="small" label={moduleCode(id)} />)}
                    </Stack>
                  )}
                  MenuProps={{ PaperProps: { sx: { maxHeight: 360 } } }}
                >
                  {moduleOptions.map((item) => {
                    if (item.type === 'group') return <ListSubheader key={item.key}>{item.label}</ListSubheader>;
                    const { module } = item;
                    const owner = ownerByModule.get(module.id);
                    const takenByOther = owner && owner.id !== editing?.id;
                    return (
                      <MenuItem key={item.key} value={module.id} disabled={takenByOther}>
                        <Checkbox size="small" checked={selectedModules.includes(module.id)} />
                        <ListItemText
                          primary={`${module.code} — ${module.intitule}`}
                          secondary={takenByOther ? `Déjà affecté à ${fullName(owner)}` : null}
                        />
                      </MenuItem>
                    );
                  })}
                </Select>
                <FormHelperText>
                  {editingInactive
                    ? 'Un enseignant désactivé ne peut pas recevoir de modules.'
                    : 'Un module déjà affecté à un autre enseignant doit d’abord lui être retiré.'}
                </FormHelperText>
              </FormControl>
            </Stack>
          </DialogContent>
          <DialogActions>
            <Button onClick={() => setDialogMode('')} disabled={saving}>Annuler</Button>
            <Button type="submit" variant="contained" disabled={saving}>{saving ? 'Enregistrement…' : 'Enregistrer'}</Button>
          </DialogActions>
        </form>
      </Dialog>

      <Dialog open={Boolean(deactivateTarget)} onClose={() => !saving && setDeactivateTarget(null)}>
        <DialogTitle>Désactiver ce compte enseignant ?</DialogTitle>
        <DialogContent>
          <DialogContentText>
            {deactivateTarget && fullName(deactivateTarget)} ne pourra plus se connecter. Son profil est conservé
            {deactivateTarget?.modules.length
              ? ` et ses modules (${deactivateTarget.modules.map((module) => module.code).join(', ')}) seront libérés.`
              : '.'}
          </DialogContentText>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDeactivateTarget(null)} disabled={saving}>Annuler</Button>
          <Button color="error" variant="contained" onClick={deactivate} disabled={saving}>Désactiver</Button>
        </DialogActions>
      </Dialog>
    </Stack>
  );
}
