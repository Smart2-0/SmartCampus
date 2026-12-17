import { useEffect, useState } from 'react';
import { useSelector } from 'react-redux';
import { useNavigate, useParams } from 'react-router-dom';
import ArrowBackIcon from '@mui/icons-material/ArrowBack';
import HistoryEduIcon from '@mui/icons-material/HistoryEdu';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  Stack,
  Typography,
} from '@mui/material';
import axiosClient from '../api/axiosClient';

const errorMessage = (error) => {
  if (error.response?.status === 404) return 'Aucun étudiant ne correspond à cet identifiant.';
  return error.response?.data?.message || error.message || 'Impossible de charger la fiche étudiant.';
};

function Detail({ label, value }) {
  return (
    <Box>
      <Typography variant="caption" color="text.secondary">{label}</Typography>
      <Typography variant="body1" fontWeight={500}>{value || 'Non renseigné'}</Typography>
    </Box>
  );
}

export default function StudentDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { role } = useSelector((state) => state.auth);
  const [student, setStudent] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError('');
    axiosClient.get(`/etudiants/${id}`)
      .then(({ data }) => { if (active) setStudent(data); })
      .catch((requestError) => {
        if (active) {
          setStudent(null);
          setError(errorMessage(requestError));
        }
      })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [id]);

  return (
    <Stack spacing={3}>
      <Button startIcon={<ArrowBackIcon />} onClick={() => navigate('/etudiants')} sx={{ alignSelf: 'flex-start' }}>
        Retour à la liste
      </Button>

      {loading ? (
        <Box display="flex" justifyContent="center" py={6}>
          <CircularProgress aria-label="Chargement de la fiche étudiant" />
        </Box>
      ) : error ? (
        <Alert severity="error">{error}</Alert>
      ) : student && (
        <>
          <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" alignItems={{ sm: 'center' }} gap={1}>
            <Box>
              <Typography variant="h4" fontWeight={700}>Fiche étudiant</Typography>
              <Typography color="text.secondary">{student.prenom} {student.nom} · CNE {student.cne}</Typography>
            </Box>
            <Stack direction="row" alignItems="center" gap={1}>
              <Chip label={student.actif ? 'Compte actif' : 'Compte inactif'} color={student.actif ? 'success' : 'default'} />
              {role === 'ADMIN' && (
                <Button variant="outlined" startIcon={<HistoryEduIcon />}
                  onClick={() => navigate('/etudiants/' + student.id + '/historique')}>
                  Historique académique
                </Button>
              )}
            </Stack>
          </Stack>

          <Card variant="outlined">
            <CardContent>
              <Typography variant="h6" mb={2}>Informations personnelles et académiques</Typography>
              <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 3 }}>
                <Detail label="Nom" value={student.nom} />
                <Detail label="Prénom" value={student.prenom} />
                <Detail label="CNE" value={student.cne} />
                <Detail label="Email" value={student.email} />
                <Detail label="Date de naissance" value={student.dateNaissance} />
                <Detail label="Filière" value={student.filiereIntitule} />
                <Detail label="Statut académique" value={student.statutAcademique} />
              </Box>
            </CardContent>
          </Card>
        </>
      )}
    </Stack>
  );
}
