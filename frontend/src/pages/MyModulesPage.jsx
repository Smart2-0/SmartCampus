import { useEffect, useState } from 'react';
import { useSelector } from 'react-redux';
import { useNavigate } from 'react-router-dom';
import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Paper,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material';
import GradingIcon from '@mui/icons-material/Grading';
import axiosClient from '../api/axiosClient';

const errorMessage = (error) => {
  if (error.response?.status === 403 || error.response?.status === 404) {
    return "Aucun profil enseignant n'est associé à ce compte.";
  }
  return error.response?.data?.message || error.message || 'Impossible de charger vos modules.';
};

export default function MyModulesPage() {
  const { user } = useSelector((state) => state.auth);
  const navigate = useNavigate();
  const [modules, setModules] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!user?.id) return undefined;
    let active = true;
    axiosClient.get(`/enseignants/${user.id}/modules`)
      .then(({ data }) => { if (active) setModules(data); })
      .catch((requestError) => { if (active) setError(errorMessage(requestError)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [user?.id]);

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h4" fontWeight={700}>Mes modules</Typography>
        <Typography color="text.secondary">Modules qui vous sont affectés par l'administration.</Typography>
      </Box>
      {error && <Alert severity="error">{error}</Alert>}
      {loading ? (
        <Box display="flex" justifyContent="center" py={4}><CircularProgress /></Box>
      ) : !error && modules.length === 0 ? (
        <Alert severity="info">Aucun module ne vous est encore affecté.</Alert>
      ) : !error && (
        <TableContainer component={Paper}>
          <Table>
            <TableHead>
              <TableRow>
                <TableCell>Code</TableCell>
                <TableCell>Intitulé</TableCell>
                <TableCell>Semestre</TableCell>
                <TableCell>Filière</TableCell>
                <TableCell align="right">Notes</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {modules.map((module) => (
                <TableRow key={module.id}>
                  <TableCell>{module.code}</TableCell>
                  <TableCell>{module.intitule}</TableCell>
                  <TableCell>{module.semestreCode}</TableCell>
                  <TableCell>{module.filiereCode}</TableCell>
                  <TableCell align="right">
                    <Button size="small" startIcon={<GradingIcon />} onClick={() => navigate(`/notes?module=${module.id}`)}>
                      Saisir les notes
                    </Button>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableContainer>
      )}
    </Stack>
  );
}
