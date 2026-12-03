import { useEffect, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  Container,
  Stack,
  Typography,
} from '@mui/material';
import CheckCircleOutlineIcon from '@mui/icons-material/CheckCircleOutline';
import ErrorOutlineIcon from '@mui/icons-material/ErrorOutline';
import RefreshIcon from '@mui/icons-material/Refresh';
import SchoolIcon from '@mui/icons-material/School';
import axiosClient from './api/axiosClient';

function App() {
  const [health, setHealth] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const fetchHealth = async () => {
    setLoading(true);
    setError(null);
    try {
      const { data } = await axiosClient.get('/health');
      setHealth(data);
    } catch (err) {
      setHealth(null);
      setError(err.response?.data?.status || err.message || 'Backend inaccessible');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchHealth();
  }, []);

  return (
    <Box
      sx={{
        minHeight: '100vh',
        bgcolor: 'background.default',
        display: 'flex',
        alignItems: 'center',
        py: 6,
      }}
    >
      <Container maxWidth="sm">
        <Card elevation={3} sx={{ borderRadius: 3 }}>
          <CardContent sx={{ p: 4 }}>
            <Stack spacing={3}>
              <Stack direction="row" spacing={1.5} alignItems="center">
                <SchoolIcon color="primary" sx={{ fontSize: 36 }} />
                <Box>
                  <Typography variant="h4" fontWeight={700}>
                    SmartCampus
                  </Typography>
                  <Typography variant="body2" color="text.secondary">
                    ENSAM Meknès — ILSI-4A • Socle Technique Jour 1
                  </Typography>
                </Box>
              </Stack>

              <Box
                sx={{
                  p: 2.5,
                  borderRadius: 2,
                  bgcolor: 'grey.50',
                  border: '1px solid',
                  borderColor: 'divider',
                }}
              >
                <Stack
                  direction="row"
                  justifyContent="space-between"
                  alignItems="center"
                  mb={1.5}
                >
                  <Typography variant="subtitle1" fontWeight={600}>
                    État du Backend API
                  </Typography>
                  <Button
                    size="small"
                    startIcon={<RefreshIcon />}
                    onClick={fetchHealth}
                    disabled={loading}
                  >
                    Tester
                  </Button>
                </Stack>

                {loading ? (
                  <Stack direction="row" spacing={1.5} alignItems="center">
                    <CircularProgress size={20} />
                    <Typography variant="body2" color="text.secondary">
                      Vérification de GET /api/health...
                    </Typography>
                  </Stack>
                ) : error ? (
                  <Alert severity="error" icon={<ErrorOutlineIcon />}>
                    Erreur de connexion : {error}
                  </Alert>
                ) : (
                  <Stack spacing={1}>
                    <Stack direction="row" spacing={1} alignItems="center">
                      <Chip
                        icon={<CheckCircleOutlineIcon />}
                        label={`API : ${health.status}`}
                        color={health.status === 'UP' ? 'success' : 'warning'}
                        size="small"
                      />
                      <Chip
                        label={`MySQL : ${health.database}`}
                        color={health.database === 'UP' ? 'success' : 'error'}
                        variant="outlined"
                        size="small"
                      />
                    </Stack>
                    <Typography variant="caption" color="text.secondary">
                      Service : {health.service} •{' '}
                      {new Date(health.timestamp).toLocaleString('fr-FR')}
                    </Typography>
                  </Stack>
                )}
              </Box>

              <Typography variant="body2" color="text.secondary">
                Stack active : React.js + Vite + Material-UI + Redux Toolkit + Spring Boot 3 + MySQL 8.
              </Typography>
            </Stack>
          </CardContent>
        </Card>
      </Container>
    </Box>
  );
}

export default App;
