import { useSelector } from 'react-redux';
import { useNavigate } from 'react-router-dom';
import { Box, Button, Card, CardContent, Container, Stack, Typography } from '@mui/material';
import BlockIcon from '@mui/icons-material/Block';
import { getHomeRouteByRole } from '../store/authSlice';

function UnauthorizedPage() {
  const { isAuthenticated, role } = useSelector((state) => state.auth);
  const navigate = useNavigate();

  const targetRoute = isAuthenticated ? getHomeRouteByRole(role) : '/login';

  return (
    <Box
      sx={{
        minHeight: '100vh',
        bgcolor: 'background.default',
        display: 'flex',
        alignItems: 'center',
      }}
    >
      <Container maxWidth="xs">
        <Card elevation={3} sx={{ borderRadius: 3 }}>
          <CardContent sx={{ p: 4, textAlign: 'center' }}>
            <Stack spacing={2} alignItems="center">
              <BlockIcon color="error" sx={{ fontSize: 56 }} />
              <Typography variant="h5" fontWeight={700}>
                Accès refusé (403)
              </Typography>
              <Typography variant="body2" color="text.secondary">
                Vous n&apos;avez pas les droits nécessaires pour accéder à cette ressource.
              </Typography>
              <Button variant="contained" onClick={() => navigate(targetRoute, { replace: true })}>
                Retour à mon espace
              </Button>
            </Stack>
          </CardContent>
        </Card>
      </Container>
    </Box>
  );
}

export default UnauthorizedPage;
