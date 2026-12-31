import { useEffect, useState } from 'react';
import { useSelector } from 'react-redux';
import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  FormControl,
  InputLabel,
  MenuItem,
  Paper,
  Select,
  Stack,
  Switch,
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
import LockResetIcon from '@mui/icons-material/LockReset';
import axiosClient from '../api/axiosClient';

const ROLES = ['ADMIN', 'ENSEIGNANT', 'ETUDIANT'];
// Seuls les comptes administrateur se créent ici : enseignants et étudiants ont un profil métier
// (écrans Enseignants et Étudiants).
const EMPTY_ACCOUNT = { nom: '', prenom: '', email: '', motDePasse: '', role: 'ADMIN' };

function getErrorMessage(error) {
  return error.response?.data?.message || error.message || 'Une erreur est survenue.';
}

function AdminUsersPage() {
  const currentUser = useSelector((state) => state.auth.user);
  const [users, setUsers] = useState([]);
  const [roleFilter, setRoleFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [reload, setReload] = useState(0);
  const [createOpen, setCreateOpen] = useState(false);
  const [newAccount, setNewAccount] = useState(EMPTY_ACCOUNT);
  const [resetTarget, setResetTarget] = useState(null);
  const [temporaryPassword, setTemporaryPassword] = useState('');

  useEffect(() => {
    let active = true;
    const loadUsers = async () => {
      setLoading(true);
      setError('');
      try {
        const params = roleFilter ? { role: roleFilter } : {};
        const { data } = await axiosClient.get('/users', { params });
        if (active) setUsers(data);
      } catch (requestError) {
        if (active) setError(getErrorMessage(requestError));
      } finally {
        if (active) setLoading(false);
      }
    };
    loadUsers();
    return () => {
      active = false;
    };
  }, [roleFilter, reload]);

  const runAccountAction = async (userId, action, successMessage) => {
    setError('');
    setSuccess('');
    setBusyId(userId);
    try {
      await action();
      setSuccess(successMessage);
      setReload((value) => value + 1);
      return true;
    } catch (requestError) {
      setError(getErrorMessage(requestError));
      return false;
    } finally {
      setBusyId(null);
    }
  };

  const createAccount = async (event) => {
    event.preventDefault();
    setError('');
    setSuccess('');
    try {
      await axiosClient.post('/users', newAccount);
      setCreateOpen(false);
      setNewAccount(EMPTY_ACCOUNT);
      setSuccess('Le compte a été créé.');
      setReload((value) => value + 1);
    } catch (requestError) {
      setError(getErrorMessage(requestError));
    }
  };

  const resetAccountPassword = async (event) => {
    event.preventDefault();
    if (!resetTarget) return;
    const completed = await runAccountAction(
      resetTarget.id,
      () => axiosClient.put('/users/' + resetTarget.id + '/reset-password', {
        nouveauMotDePasse: temporaryPassword,
      }),
      'Le mot de passe a été réinitialisé.'
    );
    if (completed) {
      setResetTarget(null);
      setTemporaryPassword('');
    }
  };

  return (
    <Stack spacing={3}>
      <Box display="flex" justifyContent="space-between" alignItems="center" gap={2} flexWrap="wrap">
        <Box>
          <Typography variant="h4" fontWeight={700}>Gestion des comptes</Typography>
          <Typography color="text.secondary">Administrer l'accès des comptes et créer des administrateurs.</Typography>
        </Box>
        <Button variant="contained" startIcon={<AddIcon />} onClick={() => setCreateOpen(true)}>
          Créer un administrateur
        </Button>
      </Box>

      {error && <Alert severity="error" onClose={() => setError('')}>{error}</Alert>}
      {success && <Alert severity="success" onClose={() => setSuccess('')}>{success}</Alert>}

      <FormControl size="small" sx={{ maxWidth: 260 }}>
        <InputLabel id="role-filter-label">Filtrer par rôle</InputLabel>
        <Select
          labelId="role-filter-label"
          value={roleFilter}
          label="Filtrer par rôle"
          onChange={(event) => setRoleFilter(event.target.value)}
        >
          <MenuItem value="">Tous les rôles</MenuItem>
          {ROLES.map((role) => <MenuItem key={role} value={role}>{role}</MenuItem>)}
        </Select>
      </FormControl>

      <TableContainer component={Paper} elevation={1}>
        <Table>
          <TableHead>
            <TableRow>
              <TableCell>Nom</TableCell>
              <TableCell>Email</TableCell>
              <TableCell>Rôle</TableCell>
              <TableCell>Compte actif</TableCell>
              <TableCell align="right">Actions</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {loading ? (
              <TableRow><TableCell colSpan={5} align="center"><CircularProgress size={24} /></TableCell></TableRow>
            ) : users.length === 0 ? (
              <TableRow><TableCell colSpan={5} align="center">Aucun compte trouvé.</TableCell></TableRow>
            ) : users.map((user) => (
              <TableRow key={user.id} hover>
                <TableCell>{user.prenom} {user.nom}</TableCell>
                <TableCell>{user.email}</TableCell>
                <TableCell>
                  {user.roleModifiable && user.id !== currentUser?.id ? (
                    <FormControl size="small" sx={{ minWidth: 150 }}>
                      <Select
                        value={user.role}
                        aria-label={'Rôle de ' + user.email}
                        disabled={busyId === user.id}
                        onChange={(event) => runAccountAction(
                          user.id,
                          () => axiosClient.put('/users/' + user.id + '/role', { role: event.target.value }),
                          'Le rôle a été modifié.'
                        )}
                      >
                        {[user.role, 'ADMIN'].map((role) => <MenuItem key={role} value={role}>{role}</MenuItem>)}
                      </Select>
                    </FormControl>
                  ) : (
                    <Tooltip title={
                      user.id === currentUser?.id
                        ? 'Tu ne peux pas modifier ton propre rôle.'
                        : user.role === 'ADMIN'
                          ? 'Un administrateur ne peut pas recevoir de rôle métier : créez le profil depuis Enseignants ou Étudiants.'
                          : 'Le rôle est lié au profil métier et ne peut pas être modifié ici.'
                    }>
                      <span>{user.role}</span>
                    </Tooltip>
                  )}
                </TableCell>
                <TableCell>
                  <Stack direction="row" spacing={1} alignItems="center">
                    <Switch
                      checked={Boolean(user.actif)}
                      inputProps={{ 'aria-label': 'Activer le compte de ' + user.email }}
                      disabled={busyId === user.id || user.id === currentUser?.id}
                      onChange={(event) => runAccountAction(
                        user.id,
                        () => axiosClient.patch('/users/' + user.id + '/status', { actif: event.target.checked }),
                        event.target.checked ? 'Le compte a été activé.' : 'Le compte a été désactivé.'
                      )}
                    />
                    <Chip label={user.actif ? 'Actif' : 'Inactif'} color={user.actif ? 'success' : 'default'} size="small" />
                  </Stack>
                </TableCell>
                <TableCell align="right">
                  <Button
                    size="small"
                    startIcon={<LockResetIcon />}
                    disabled={busyId === user.id}
                    onClick={() => {
                      setResetTarget(user);
                      setTemporaryPassword('');
                    }}
                  >
                    Réinitialiser
                  </Button>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </TableContainer>

      <Dialog open={createOpen} onClose={() => setCreateOpen(false)} fullWidth maxWidth="sm">
        <Box component="form" onSubmit={createAccount}>
          <DialogTitle>Créer un compte administrateur</DialogTitle>
          <DialogContent>
            <Stack spacing={2} sx={{ pt: 1 }}>
              <TextField label="Nom" value={newAccount.nom} required onChange={(e) => setNewAccount({ ...newAccount, nom: e.target.value })} />
              <TextField label="Prénom" value={newAccount.prenom} required onChange={(e) => setNewAccount({ ...newAccount, prenom: e.target.value })} />
              <TextField label="Email" type="email" value={newAccount.email} required onChange={(e) => setNewAccount({ ...newAccount, email: e.target.value })} />
              <TextField label="Mot de passe initial" type="password" value={newAccount.motDePasse} required inputProps={{ minLength: 8 }} onChange={(e) => setNewAccount({ ...newAccount, motDePasse: e.target.value })} />
              <Alert severity="info">
                Les comptes enseignant et étudiant se créent depuis les écrans Enseignants et Étudiants,
                avec leur profil (matricule, CNE, filière…).
              </Alert>
            </Stack>
          </DialogContent>
          <DialogActions>
            <Button onClick={() => setCreateOpen(false)}>Annuler</Button>
            <Button type="submit" variant="contained">Créer</Button>
          </DialogActions>
        </Box>
      </Dialog>

      <Dialog open={Boolean(resetTarget)} onClose={() => setResetTarget(null)} fullWidth maxWidth="xs">
        <Box component="form" onSubmit={resetAccountPassword}>
          <DialogTitle>Réinitialiser le mot de passe</DialogTitle>
          <DialogContent>
            <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
              Nouveau mot de passe temporaire pour {resetTarget?.email}.
            </Typography>
            <TextField
              autoFocus
              fullWidth
              label="Nouveau mot de passe"
              type="password"
              value={temporaryPassword}
              required
              inputProps={{ minLength: 8 }}
              onChange={(e) => setTemporaryPassword(e.target.value)}
            />
          </DialogContent>
          <DialogActions>
            <Button onClick={() => setResetTarget(null)}>Annuler</Button>
            <Button type="submit" variant="contained">Réinitialiser</Button>
          </DialogActions>
        </Box>
      </Dialog>
    </Stack>
  );
}

export default AdminUsersPage;
