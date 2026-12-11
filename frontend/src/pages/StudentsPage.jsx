import { useEffect, useState } from 'react';
import { useSelector } from 'react-redux';
import {
  Alert,
  Button,
  Checkbox,
  Chip,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  FormControlLabel,
  IconButton,
  MenuItem,
  Paper,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TablePagination,
  TableRow,
  TextField,
  Typography,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import SearchIcon from '@mui/icons-material/Search';
import DeleteOutlineIcon from '@mui/icons-material/DeleteOutline';
import EditOutlinedIcon from '@mui/icons-material/EditOutlined';
import FilterAltOffOutlinedIcon from '@mui/icons-material/FilterAltOffOutlined';
import HistoryEduIcon from '@mui/icons-material/HistoryEdu';
import VisibilityOutlinedIcon from '@mui/icons-material/VisibilityOutlined';
import { useNavigate } from 'react-router-dom';
import axiosClient from '../api/axiosClient';

const SEARCH_DELAY_MS = 400;

const EMPTY_FORM = {
  nom: '', prenom: '', email: '', motDePasse: '', cne: '', dateNaissance: '',
  statutAcademique: 'INSCRIT', filiereId: '',
};

function errorMessage(error) {
  return error.response?.data?.message || error.message || 'Une erreur est survenue.';
}

function StudentsPage() {
  const { role } = useSelector((state) => state.auth);
  const canManage = role === 'ADMIN';
  const canViewDetails = role === 'ADMIN' || role === 'ENSEIGNANT';
  const navigate = useNavigate();
  const [rows, setRows] = useState([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [filieres, setFilieres] = useState([]);
  const [searchInput, setSearchInput] = useState('');
  const [search, setSearch] = useState('');
  const [filiereId, setFiliereId] = useState('');
  const [includeInactive, setIncludeInactive] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [reload, setReload] = useState(0);
  const [dialogMode, setDialogMode] = useState('');
  const [selectedStudent, setSelectedStudent] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    let active = true;
    const loadStudents = async () => {
      setLoading(true);
      setError('');
      try {
        const params = {
          page,
          size,
          sort: 'nom,asc',
          search: search || undefined,
          filiereId: filiereId ? Number(filiereId) : undefined,
          inclureInactifs: canManage && includeInactive ? true : undefined,
        };
        const { data } = await axiosClient.get('/etudiants', { params });
        if (active) {
          setRows(data.content || []);
          setTotal(data.totalElements || 0);
        }
      } catch (requestError) {
        if (active) setError(errorMessage(requestError));
      } finally {
        if (active) setLoading(false);
      }
    };
    loadStudents();
    return () => { active = false; };
  }, [page, size, search, filiereId, includeInactive, canManage, reload]);

  useEffect(() => {
    axiosClient.get('/filieres')
      .then(({ data }) => setFilieres(data))
      .catch(() => setFilieres([]));
  }, []);

  // Recherche lancee automatiquement apres une courte pause de saisie.
  useEffect(() => {
    const value = searchInput.trim();
    if (value === search) return undefined;
    const timer = setTimeout(() => {
      setPage(0);
      setSearch(value);
    }, SEARCH_DELAY_MS);
    return () => clearTimeout(timer);
  }, [searchInput, search]);

  const applyFilters = (event) => {
    event.preventDefault();
    setPage(0);
    setSearch(searchInput.trim());
  };

  const changeFiliere = (event) => {
    setPage(0);
    setFiliereId(event.target.value);
  };

  const changeIncludeInactive = (event) => {
    setPage(0);
    setIncludeInactive(event.target.checked);
  };

  const hasFilters = Boolean(searchInput || search || filiereId || includeInactive);

  const resetFilters = () => {
    setPage(0);
    setSearchInput('');
    setSearch('');
    setFiliereId('');
    setIncludeInactive(false);
  };

  const openCreate = () => {
    setSelectedStudent(null);
    setForm(EMPTY_FORM);
    setDialogMode('create');
  };

  const openEdit = (student) => {
    setSelectedStudent(student);
    setForm({
      nom: student.nom,
      prenom: student.prenom,
      email: student.email,
      motDePasse: '',
      cne: student.cne,
      dateNaissance: student.dateNaissance,
      statutAcademique: student.statutAcademique,
      filiereId: student.filiereId ? String(student.filiereId) : '',
    });
    setDialogMode('edit');
  };

  const setField = (field) => (event) => {
    setForm((current) => ({ ...current, [field]: event.target.value }));
  };

  const saveStudent = async (event) => {
    event.preventDefault();
    setSaving(true);
    setError('');
    setSuccess('');
    const payload = {
      nom: form.nom,
      prenom: form.prenom,
      email: form.email,
      cne: form.cne,
      dateNaissance: form.dateNaissance,
      statutAcademique: form.statutAcademique,
      filiereId: form.filiereId ? Number(form.filiereId) : null,
    };
    try {
      if (dialogMode === 'create') {
        await axiosClient.post('/etudiants', { ...payload, motDePasse: form.motDePasse });
        setSuccess('Le dossier étudiant et son compte ont été créés.');
      } else {
        await axiosClient.put('/etudiants/' + selectedStudent.id, payload);
        setSuccess('Le dossier étudiant a été modifié.');
      }
      setDialogMode('');
      setReload((value) => value + 1);
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setSaving(false);
    }
  };

  const deleteStudent = async () => {
    if (!deleteTarget) return;
    setSaving(true);
    setError('');
    setSuccess('');
    try {
      await axiosClient.delete('/etudiants/' + deleteTarget.id);
      setDeleteTarget(null);
      setSuccess('Le compte étudiant a été désactivé et son dossier conservé.');
      setReload((value) => value + 1);
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setSaving(false);
    }
  };

  return (
    <Stack spacing={3}>
      <Stack direction="row" justifyContent="space-between" alignItems="center" flexWrap="wrap" gap={2}>
        <div>
          <Typography variant="h4" fontWeight={700}>Étudiants</Typography>
          <Typography color="text.secondary">Rechercher et consulter les dossiers étudiants.</Typography>
        </div>
        {canManage && <Button variant="contained" startIcon={<AddIcon />} onClick={openCreate}>Ajouter un étudiant</Button>}
      </Stack>

      {error && <Alert severity="error" onClose={() => setError('')}>{error}</Alert>}
      {success && <Alert severity="success" onClose={() => setSuccess('')}>{success}</Alert>}

      <Stack component="form" direction={{ xs: 'column', md: 'row' }} spacing={2}
        alignItems={{ md: 'center' }} onSubmit={applyFilters} role="search">
        <TextField label="Rechercher (nom, prénom, email ou CNE)" size="small" value={searchInput}
          onChange={(event) => setSearchInput(event.target.value)} sx={{ minWidth: 300 }}
          InputProps={{ startAdornment: <SearchIcon fontSize="small" sx={{ mr: 1, color: 'text.secondary' }} /> }} />
        <TextField select label="Filière" size="small" value={filiereId} onChange={changeFiliere}
          sx={{ minWidth: 240 }}>
          <MenuItem value="">Toutes les filières</MenuItem>
          {filieres.map((filiere) => (
            <MenuItem key={filiere.id} value={String(filiere.id)}>{filiere.code} — {filiere.intitule}</MenuItem>
          ))}
        </TextField>
        {canManage && (
          <FormControlLabel label="Inclure les comptes désactivés"
            control={<Checkbox checked={includeInactive} onChange={changeIncludeInactive} />} />
        )}
        <Button startIcon={<FilterAltOffOutlinedIcon />} onClick={resetFilters} disabled={!hasFilters}>
          Réinitialiser
        </Button>
      </Stack>
      <Typography variant="body2" color="text.secondary" aria-live="polite">
        {loading ? 'Recherche en cours…' : `${total} étudiant${total > 1 ? 's' : ''} trouvé${total > 1 ? 's' : ''}`}
      </Typography>

      <TableContainer component={Paper}>
        <Table>
          <TableHead>
            <TableRow>
              <TableCell>CNE</TableCell><TableCell>Étudiant</TableCell><TableCell>Email</TableCell>
              <TableCell>Date de naissance</TableCell><TableCell>Filière</TableCell><TableCell>Statut</TableCell>
              {canViewDetails && <TableCell align="right">Actions</TableCell>}
            </TableRow>
          </TableHead>
          <TableBody>
            {loading ? (
              <TableRow><TableCell colSpan={canViewDetails ? 7 : 6} align="center"><CircularProgress size={24} /></TableCell></TableRow>
            ) : rows.length === 0 ? (
              <TableRow><TableCell colSpan={canViewDetails ? 7 : 6} align="center">Aucun étudiant trouvé.</TableCell></TableRow>
            ) : rows.map((student) => (
              <TableRow key={student.id} hover>
                <TableCell>{student.cne}</TableCell>
                <TableCell>{student.prenom} {student.nom}</TableCell>
                <TableCell>{student.email}</TableCell>
                <TableCell>{student.dateNaissance}</TableCell>
                <TableCell>{student.filiereIntitule || 'Non affecté'}</TableCell>
                <TableCell>
                  {student.statutAcademique}
                  {student.actif === false && <Chip size="small" label="Désactivé" sx={{ ml: 1 }} />}
                </TableCell>
                {canViewDetails && <TableCell align="right">
                  <IconButton aria-label={'Consulter la fiche de ' + student.cne}
                    onClick={() => navigate('/etudiants/' + student.id)}>
                    <VisibilityOutlinedIcon />
                  </IconButton>
                  {canManage && <>
                    <IconButton aria-label={'Historique académique de ' + student.cne}
                      onClick={() => navigate('/etudiants/' + student.id + '/historique')}>
                      <HistoryEduIcon />
                    </IconButton>
                    <IconButton aria-label={'Modifier ' + student.cne} onClick={() => openEdit(student)}><EditOutlinedIcon /></IconButton>
                    {student.actif !== false && (
                      <IconButton aria-label={'Désactiver ' + student.cne} color="error" onClick={() => setDeleteTarget(student)}><DeleteOutlineIcon /></IconButton>
                    )}
                  </>}
                </TableCell>}
              </TableRow>
            ))}
          </TableBody>
        </Table>
        <TablePagination component="div" count={total} page={page}
          onPageChange={(_, nextPage) => setPage(nextPage)} rowsPerPage={size}
          onRowsPerPageChange={(event) => { setSize(Number(event.target.value)); setPage(0); }}
          rowsPerPageOptions={[5, 10, 25]} labelRowsPerPage="Lignes par page" />
      </TableContainer>

      <Dialog open={Boolean(dialogMode)} onClose={() => !saving && setDialogMode('')} fullWidth maxWidth="sm">
        <form onSubmit={saveStudent}>
          <DialogTitle>{dialogMode === 'create' ? 'Créer un dossier étudiant' : 'Modifier le dossier étudiant'}</DialogTitle>
          <DialogContent><Stack spacing={2} sx={{ pt: 1 }}>
            <TextField label="Nom" value={form.nom} required onChange={setField('nom')} />
            <TextField label="Prénom" value={form.prenom} required onChange={setField('prenom')} />
            <TextField label="Email" type="email" value={form.email} required onChange={setField('email')} />
            {dialogMode === 'create' && <TextField label="Mot de passe initial" type="password" value={form.motDePasse}
              required inputProps={{ minLength: 8, maxLength: 100 }} onChange={setField('motDePasse')} />}
            <TextField label="CNE" value={form.cne} required onChange={setField('cne')} />
            <TextField label="Date de naissance" type="date" value={form.dateNaissance} required
              InputLabelProps={{ shrink: true }} onChange={setField('dateNaissance')} />
            <TextField label="Statut académique" value={form.statutAcademique} required onChange={setField('statutAcademique')} />
            <TextField select label="Filière" value={form.filiereId} onChange={setField('filiereId')}>
              <MenuItem value="">Non affecté</MenuItem>
              {filieres.map((filiere) => (
                <MenuItem key={filiere.id} value={String(filiere.id)}>{filiere.code} — {filiere.intitule}</MenuItem>
              ))}
            </TextField>
          </Stack></DialogContent>
          <DialogActions>
            <Button onClick={() => setDialogMode('')} disabled={saving}>Annuler</Button>
            <Button type="submit" variant="contained" disabled={saving}>{saving ? 'Enregistrement…' : 'Enregistrer'}</Button>
          </DialogActions>
        </form>
      </Dialog>

      <Dialog open={Boolean(deleteTarget)} onClose={() => !saving && setDeleteTarget(null)}>
        <DialogTitle>Désactiver ce compte étudiant ?</DialogTitle>
        <DialogContent>Le dossier {deleteTarget?.cne} sera conservé pour préserver son historique académique.</DialogContent>
        <DialogActions>
          <Button onClick={() => setDeleteTarget(null)} disabled={saving}>Annuler</Button>
          <Button color="error" variant="contained" onClick={deleteStudent} disabled={saving}>Désactiver</Button>
        </DialogActions>
      </Dialog>
    </Stack>
  );
}

export default StudentsPage;
