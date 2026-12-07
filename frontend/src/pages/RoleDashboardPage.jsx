import { useEffect, useState } from 'react';
import { useSelector } from 'react-redux';
import {
  Alert,
  Box,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  Grid2,
  Stack,
  Typography,
} from '@mui/material';
import CheckCircleOutlineIcon from '@mui/icons-material/CheckCircleOutline';
import SecurityIcon from '@mui/icons-material/Security';
import axiosClient from '../api/axiosClient';

const ROLE_DESCRIPTION = {
  ADMIN: 'Supervision globale : comptes, étudiants, enseignants, filières, emplois du temps et délibérations.',
  ENSEIGNANT: 'Espace pédagogique : emploi du temps personnel, modules assignés et saisie des notes.',
  ETUDIANT: 'Espace étudiant : historique académique, emploi du temps, notes et téléchargement des relevés PDF.',
};

function RoleDashboardPage() {
  const { user, role } = useSelector((state) => state.auth);
  const [health, setHealth] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    let active = true;
    const loadStatus = async () => {
      try {
        const [{ data: healthData }] = await Promise.all([
          axiosClient.get('/health'),
          axiosClient.get('/auth/me'),
        ]);
        if (active) {
          setHealth(healthData);
        }
      } catch (err) {
        if (active) {
          setError(err.response?.data?.message || err.message || 'Erreur API');
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };
    loadStatus();
    return () => {
      active = false;
    };
  }, []);

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h4" fontWeight={700} gutterBottom>
          Bienvenue, {user?.prenom} {user?.nom}
        </Typography>
        <Typography variant="body1" color="text.secondary">
          {ROLE_DESCRIPTION[role] || 'Espace personnel SmartCampus.'}
        </Typography>
      </Box>

      <Grid2 container spacing={3}>
        <Grid2 size={{ xs: 12, md: 6 }}>
          <Card elevation={2} sx={{ borderRadius: 2, height: '100%' }}>
            <CardContent>
              <Stack spacing={1.5}>
                <Stack direction="row" spacing={1} alignItems="center">
                  <SecurityIcon color="primary" />
                  <Typography variant="h6" fontWeight={600}>
                    Session JWT active
                  </Typography>
                </Stack>
                <Typography variant="body2" color="text.secondary">
                  Email : <strong>{user?.email}</strong>
                </Typography>
                <Stack direction="row" spacing={1} alignItems="center">
                  <Typography variant="body2" color="text.secondary">
                    Rôle vérifié :
                  </Typography>
                  <Chip label={role} color="primary" size="small" />
                </Stack>
              </Stack>
            </CardContent>
          </Card>
        </Grid2>

        <Grid2 size={{ xs: 12, md: 6 }}>
          <Card elevation={2} sx={{ borderRadius: 2, height: '100%' }}>
            <CardContent>
              <Stack spacing={1.5}>
                <Typography variant="h6" fontWeight={600}>
                  État API & Base de données
                </Typography>
                {loading ? (
                  <Stack direction="row" spacing={1} alignItems="center">
                    <CircularProgress size={18} />
                    <Typography variant="body2" color="text.secondary">
                      Vérification en cours...
                    </Typography>
                  </Stack>
                ) : error ? (
                  <Alert severity="error">{error}</Alert>
                ) : (
                  <Stack direction="row" spacing={1} flexWrap="wrap">
                    <Chip
                      icon={<CheckCircleOutlineIcon />}
                      label={`API : ${health?.status}`}
                      color="success"
                      size="small"
                    />
                    <Chip
                      label={`MySQL : ${health?.database}`}
                      color={health?.database === 'UP' ? 'success' : 'error'}
                      variant="outlined"
                      size="small"
                    />
                  </Stack>
                )}
              </Stack>
            </CardContent>
          </Card>
        </Grid2>
      </Grid2>
    </Stack>
  );
}

export default RoleDashboardPage;
