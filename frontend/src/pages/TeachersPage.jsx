import { useEffect, useState } from 'react';
import {
  Alert, Button, Card, CardContent, CircularProgress, Dialog, DialogActions, DialogContent,
  DialogTitle, FormControl, InputLabel, MenuItem, Select, Stack, TextField, Typography,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import axiosClient from '../api/axiosClient';

const EMPTY = { nom: '', prenom: '', email: '', motDePasse: '' };
const message = (error) => error.response?.data?.message || error.message || 'Une erreur est survenue.';

export default function TeachersPage() {
  const [teachers, setTeachers] = useState([]);
  const [modules, setModules] = useState([]);
  const [form, setForm] = useState(EMPTY);
  const [editing, setEditing] = useState(null);
  const [selectedModules, setSelectedModules] = useState([]);
  const [dialog, setDialog] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const load = async () => {
    setLoading(true);
    try {
      const [teachersResponse, modulesResponse] = await Promise.all([
        axiosClient.get('/enseignants'), axiosClient.get('/modules'),
      ]);
      setTeachers(teachersResponse.data);
      setModules(modulesResponse.data);
    } catch (err) { setError(message(err)); } finally { setLoading(false); }
  };

  useEffect(() => { load(); }, []);

  const openCreate = () => { setEditing(null); setForm(EMPTY); setSelectedModules([]); setDialog(true); };
  const openEdit = (teacher) => {
    setEditing(teacher);
    setForm({ nom: teacher.nom, prenom: teacher.prenom, email: teacher.email, motDePasse: '' });
    setSelectedModules(teacher.modules.map((module) => module.id));
    setDialog(true);
  };

  const save = async (event) => {
    event.preventDefault(); setError(''); setSuccess('');
    try {
      let teacher = editing;
      if (editing) {
        const { data } = await axiosClient.put(`/enseignants/${editing.id}`, {
          nom: form.nom, prenom: form.prenom, email: form.email,
        }); teacher = data;
      } else {
        const { data } = await axiosClient.post('/enseignants', form); teacher = data;
      }
      await axiosClient.put(`/enseignants/${teacher.id}/modules`, { moduleIds: selectedModules.map(Number) });
      setDialog(false); setSuccess('Le profil enseignant et ses affectations ont été enregistrés.'); await load();
    } catch (err) { setError(message(err)); }
  };

  const deactivate = async (teacher) => {
    setError(''); setSuccess('');
    try { await axiosClient.delete(`/enseignants/${teacher.id}`); setSuccess('Compte enseignant désactivé.'); await load(); }
    catch (err) { setError(message(err)); }
  };

  return (
    <Stack spacing={3}>
      <Stack direction="row" justifyContent="space-between" alignItems="center">
        <div><Typography variant="h4" fontWeight={700}>Enseignants</Typography>
          <Typography color="text.secondary">Gérer les profils et les modules affectés.</Typography></div>
        <Button variant="contained" startIcon={<AddIcon />} onClick={openCreate}>Créer un enseignant</Button>
      </Stack>
      {error && <Alert severity="error" onClose={() => setError('')}>{error}</Alert>}
      {success && <Alert severity="success" onClose={() => setSuccess('')}>{success}</Alert>}
      {loading ? <CircularProgress /> : teachers.map((teacher) => (
        <Card key={teacher.id} variant="outlined"><CardContent>
          <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" gap={2}>
            <div><Typography variant="h6">{teacher.prenom} {teacher.nom}</Typography>
              <Typography color="text.secondary">{teacher.email} · {teacher.actif ? 'Actif' : 'Inactif'}</Typography>
              <Typography sx={{ mt: 1 }}>Modules : {teacher.modules.map((module) => module.code).join(', ') || 'Aucun'}</Typography></div>
            <Stack direction="row" alignItems="center" gap={1}>
              <Button onClick={() => openEdit(teacher)}>Modifier / affecter</Button>
              {teacher.actif && <Button color="error" onClick={() => deactivate(teacher)}>Désactiver</Button>}
            </Stack>
          </Stack>
        </CardContent></Card>
      ))}
      <Dialog open={dialog} onClose={() => setDialog(false)} fullWidth maxWidth="sm">
        <DialogTitle>{editing ? 'Modifier le profil et les modules' : 'Créer un enseignant'}</DialogTitle>
        <form onSubmit={save}><DialogContent><Stack spacing={2} sx={{ pt: 1 }}>
          <TextField required label="Nom" value={form.nom} onChange={(e) => setForm({ ...form, nom: e.target.value })} />
          <TextField required label="Prénom" value={form.prenom} onChange={(e) => setForm({ ...form, prenom: e.target.value })} />
          <TextField required type="email" label="Email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
          {!editing && <TextField required type="password" label="Mot de passe initial" inputProps={{ minLength: 8 }} value={form.motDePasse} onChange={(e) => setForm({ ...form, motDePasse: e.target.value })} />}
          <FormControl><InputLabel id="modules-label">Modules</InputLabel><Select labelId="modules-label" multiple value={selectedModules}
            label="Modules" onChange={(e) => setSelectedModules(e.target.value)} renderValue={(ids) => ids.map((id) => modules.find((m) => m.id === id)?.code || id).join(', ')}>
            {modules.map((module) => <MenuItem key={module.id} value={module.id}>{module.code} — {module.intitule}</MenuItem>)}
          </Select></FormControl>
        </Stack></DialogContent><DialogActions><Button onClick={() => setDialog(false)}>Annuler</Button><Button type="submit" variant="contained">Enregistrer</Button></DialogActions></form>
      </Dialog>
    </Stack>
  );
}
