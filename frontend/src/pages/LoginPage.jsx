import { useEffect, useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { useNavigate } from 'react-router-dom';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  Container,
  Divider,
  IconButton,
  InputAdornment,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import LockOutlinedIcon from '@mui/icons-material/LockOutlined';
import SchoolIcon from '@mui/icons-material/School';
import Visibility from '@mui/icons-material/Visibility';
import VisibilityOff from '@mui/icons-material/VisibilityOff';
import { clearError, getHomeRouteByRole, loginUser } from '../store/authSlice';

const DEMO_ACCOUNTS = [
  { label: 'Admin', email: 'admin@smartcampus.ma', motDePasse: 'Admin@2026' },
  { label: 'Enseignant', email: 'enseignant@smartcampus.ma', motDePasse: 'Enseignant@2026' },
  { label: 'Étudiant', email: 'etudiant@smartcampus.ma', motDePasse: 'Etudiant@2026' },
];

function LoginPage() {
  const [email, setEmail] = useState('');
  const [motDePasse, setMotDePasse] = useState('');
  const [showPassword, setShowPassword] = useState(false);

  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { isAuthenticated, role, loading, error } = useSelector((state) => state.auth);

  useEffect(() => {
    if (isAuthenticated && role) {
      navigate(getHomeRouteByRole(role), { replace: true });
    }
  }, [isAuthenticated, role, navigate]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    const result = await dispatch(loginUser({ email, motDePasse }));
    if (loginUser.fulfilled.match(result)) {
      navigate(getHomeRouteByRole(result.payload.role), { replace: true });
    }
  };

  const handleFillDemo = (account) => {
    if (error) {
      dispatch(clearError());
    }
    setEmail(account.email);
    setMotDePasse(account.motDePasse);
  };

  return (
    <Box
      sx={{
        minHeight: '100vh',
        bgcolor: 'background.default',
        display: 'flex',
        alignItems: 'center',
        py: 4,
      }}
    >
      <Container maxWidth="xs">
        <Card elevation={4} sx={{ borderRadius: 3 }}>
          <CardContent sx={{ p: 4 }}>
            <Stack spacing={3}>
              <Stack alignItems="center" spacing={1}>
                <Box
                  sx={{
                    width: 52,
                    height: 52,
                    borderRadius: '50%',
                    bgcolor: 'primary.main',
                    color: 'white',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                  }}
                >
                  <SchoolIcon fontSize="medium" />
                </Box>
                <Typography variant="h5" fontWeight={700}>
                  SmartCampus
                </Typography>
                <Typography variant="body2" color="text.secondary" textAlign="center">
                  ENSAM Meknès — Authentification sécurisée JWT
                </Typography>
              </Stack>

              {error && (
                <Alert severity="error" onClose={() => dispatch(clearError())}>
                  {error}
                </Alert>
              )}

              <Box component="form" onSubmit={handleSubmit}>
                <Stack spacing={2}>
                  <TextField
                    label="Adresse email"
                    type="email"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    required
                    fullWidth
                    autoComplete="email"
                    autoFocus
                  />

                  <TextField
                    label="Mot de passe"
                    type={showPassword ? 'text' : 'password'}
                    value={motDePasse}
                    onChange={(e) => setMotDePasse(e.target.value)}
                    required
                    fullWidth
                    autoComplete="current-password"
                    slotProps={{
                      input: {
                        endAdornment: (
                          <InputAdornment position="end">
                            <IconButton
                              aria-label="Afficher ou masquer le mot de passe"
                              onClick={() => setShowPassword((prev) => !prev)}
                              edge="end"
                            >
                              {showPassword ? <VisibilityOff /> : <Visibility />}
                            </IconButton>
                          </InputAdornment>
                        ),
                      },
                    }}
                  />

                  <Button
                    type="submit"
                    variant="contained"
                    size="large"
                    fullWidth
                    disabled={loading}
                    startIcon={loading ? <CircularProgress size={18} color="inherit" /> : <LockOutlinedIcon />}
                    sx={{ py: 1.2, fontWeight: 600 }}
                  >
                    {loading ? 'Connexion...' : 'Se connecter'}
                  </Button>
                </Stack>
              </Box>

              <Divider>
                <Typography variant="caption" color="text.secondary">
                  Comptes de démo
                </Typography>
              </Divider>

              <Stack direction="row" spacing={1} justifyContent="center" flexWrap="wrap">
                {DEMO_ACCOUNTS.map((account) => (
                  <Chip
                    key={account.label}
                    label={account.label}
                    variant="outlined"
                    color="primary"
                    size="small"
                    clickable
                    onClick={() => handleFillDemo(account)}
                  />
                ))}
              </Stack>
            </Stack>
          </CardContent>
        </Card>
      </Container>
    </Box>
  );
}

export default LoginPage;
