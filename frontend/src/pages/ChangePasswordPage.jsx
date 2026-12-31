import { useState } from 'react';
import {
  Alert,
  Button,
  Card,
  CardContent,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import LockResetIcon from '@mui/icons-material/LockReset';
import axiosClient from '../api/axiosClient';

function ChangePasswordPage() {
  const [form, setForm] = useState({
    ancienMotDePasse: '',
    nouveauMotDePasse: '',
    confirmation: '',
  });
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [saving, setSaving] = useState(false);

  const updateField = (field) => (event) => {
    setForm((current) => ({ ...current, [field]: event.target.value }));
  };

  const submit = async (event) => {
    event.preventDefault();
    setError('');
    setSuccess('');

    if (form.nouveauMotDePasse !== form.confirmation) {
      setError('La confirmation ne correspond pas au nouveau mot de passe.');
      return;
    }

    setSaving(true);
    try {
      const { data } = await axiosClient.put('/auth/password', {
        ancienMotDePasse: form.ancienMotDePasse,
        nouveauMotDePasse: form.nouveauMotDePasse,
      });
      setSuccess(data.message || 'Mot de passe modifié avec succès.');
      setForm({ ancienMotDePasse: '', nouveauMotDePasse: '', confirmation: '' });
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'Le changement de mot de passe a échoué.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <Stack spacing={3} sx={{ width: '100%', maxWidth: 900, mx: 'auto' }}>
      <div>
        <Typography variant="h4" fontWeight={700}>Mot de passe</Typography>
        <Typography color="text.secondary">Modifie le mot de passe de ton compte connecté.</Typography>
      </div>

      {error && <Alert severity="error" onClose={() => setError('')}>{error}</Alert>}
      {success && <Alert severity="success" onClose={() => setSuccess('')}>{success}</Alert>}

      <Card>
        <CardContent>
          <Stack component="form" spacing={2.5} onSubmit={submit}>
            <TextField
              label="Ancien mot de passe"
              type="password"
              autoComplete="current-password"
              value={form.ancienMotDePasse}
              onChange={updateField('ancienMotDePasse')}
              required
            />
            <TextField
              label="Nouveau mot de passe"
              type="password"
              autoComplete="new-password"
              value={form.nouveauMotDePasse}
              onChange={updateField('nouveauMotDePasse')}
              inputProps={{ minLength: 8, maxLength: 100 }}
              helperText="8 caractères minimum."
              required
            />
            <TextField
              label="Confirmer le nouveau mot de passe"
              type="password"
              autoComplete="new-password"
              value={form.confirmation}
              onChange={updateField('confirmation')}
              inputProps={{ minLength: 8, maxLength: 100 }}
              required
            />
            <Button
              type="submit"
              variant="contained"
              startIcon={<LockResetIcon />}
              disabled={saving}
            >
              {saving ? 'Enregistrement...' : 'Modifier le mot de passe'}
            </Button>
          </Stack>
        </CardContent>
      </Card>
    </Stack>
  );
}

export default ChangePasswordPage;
