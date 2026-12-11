import { useEffect, useState } from 'react';
import { useSelector } from 'react-redux';
import { useNavigate } from 'react-router-dom';
import {
  Alert,
  Box,
  Button,
  Chip,
  CircularProgress,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material';
import GradingIcon from '@mui/icons-material/Grading';
import axiosClient from '../api/axiosClient';
import BarList from '../components/stats/BarList';
import ChartCard from '../components/stats/ChartCard';
import MeterList from '../components/stats/MeterList';
import StatTile from '../components/stats/StatTile';
import { formatMoyenne, formatPourcentage } from '../components/stats/formatStats';
import StatutChip from '../components/notes/StatutChip';
import { STATUT_META } from '../components/notes/noteFormat';
import { apiErrorMessage } from '../utils/apiError';

const ROLE_DESCRIPTION = {
  ADMIN: 'Vue d\'ensemble de l\'établissement : effectifs, résultats et répartition par filière.',
  ENSEIGNANT: 'Vos modules, vos étudiants et l\'avancement de la saisie des notes.',
  ETUDIANT: 'Vos résultats, vos modules validés et votre emploi du temps.',
};

const surVingt = (valeur) => (valeur === null || valeur === undefined ? '—' : `${formatMoyenne(valeur)} / 20`);

function KpiRow({ children }) {
  return (
    <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, 1fr)', lg: 'repeat(4, 1fr)' } }}>
      {children}
    </Box>
  );
}

function DataTable({ columns, rows }) {
  return (
    <Table size="small">
      <TableHead>
        <TableRow>{columns.map((column) => <TableCell key={column} align={column === columns[0] ? 'left' : 'right'}>{column}</TableCell>)}</TableRow>
      </TableHead>
      <TableBody>
        {rows.map((row) => (
          <TableRow key={row[0]}>
            {row.map((cell, index) => <TableCell key={columns[index]} align={index === 0 ? 'left' : 'right'}>{cell}</TableCell>)}
          </TableRow>
        ))}
      </TableBody>
    </Table>
  );
}

function AdminDashboard({ stats, health }) {
  const effectifs = stats.etudiantsParFiliere;
  const max = Math.max(1, ...effectifs.map((item) => item.effectif));
  return (
    <Stack spacing={3}>
      <KpiRow>
        <StatTile label="Étudiants actifs" value={stats.totalEtudiants}
          detail={`${stats.totalFilieres} filière(s) · ${stats.totalModules} module(s)`} />
        <StatTile label="Enseignants actifs" value={stats.totalEnseignants} />
        <StatTile label="Taux de réussite" value={formatPourcentage(stats.tauxReussite)}
          detail="Notes de module avec une moyenne d'au moins 12" />
        <StatTile label="Moyenne générale" value={surVingt(stats.moyenneGenerale)}
          detail={`Sur ${stats.notesCompletes} note(s) de module complète(s)`} />
      </KpiRow>
      <ChartCard
        title="Étudiants actifs par filière"
        subtitle="Du plus grand effectif au plus petit"
        chart={effectifs.length === 0
          ? <Typography color="text.secondary">Aucune filière n'est encore créée.</Typography>
          : (
            <BarList ariaLabel="Étudiants actifs par filière" max={max} items={effectifs.map((item) => ({
              key: item.filiere,
              label: item.filiere,
              value: item.effectif,
              tooltip: `${item.filiere} : ${item.effectif} étudiant(s) actif(s)`,
            }))} />
          )}
        table={<DataTable columns={['Filière', 'Étudiants actifs']} rows={effectifs.map((item) => [item.filiere, item.effectif])} />}
      />
      {health && (
        <Stack direction="row" spacing={1} alignItems="center">
          <Typography variant="body2" color="text.secondary">État du système</Typography>
          <Chip size="small" label={`API : ${health.status}`} color={health.status === 'UP' ? 'success' : 'error'} />
          <Chip size="small" label={`MySQL : ${health.database}`} color={health.database === 'UP' ? 'success' : 'error'} />
        </Stack>
      )}
    </Stack>
  );
}

function TeacherDashboard({ stats }) {
  const navigate = useNavigate();
  return (
    <Stack spacing={3}>
      <KpiRow>
        <StatTile label="Mes modules" value={stats.totalModules} />
        <StatTile label="Étudiants concernés" value={stats.etudiantsConcernes} detail="Inscrits dans les filières de vos modules" />
        <StatTile label="Saisie des notes" value={formatPourcentage(stats.avancementSaisie)}
          detail={`${stats.notesCompletes} / ${stats.notesAttendues} notes complètes (CC et examen)`} />
        <StatTile label="Moyenne de mes modules" value={surVingt(stats.moyenneModules)} />
      </KpiRow>
      <ChartCard
        title="Avancement de la saisie par module"
        subtitle="Étudiants ayant leurs deux notes, sur les étudiants inscrits"
        action={<Button size="small" startIcon={<GradingIcon />} onClick={() => navigate('/notes')}>Saisir les notes</Button>}
        chart={stats.modules.length === 0
          ? <Typography color="text.secondary">Aucun module ne vous est encore affecté.</Typography>
          : (
            <MeterList ariaLabel="Avancement de la saisie par module" items={stats.modules.map((module) => ({
              key: module.moduleId,
              label: module.code,
              sublabel: `${module.intitule} · ${module.semestreCode} ${module.filiereCode}`,
              value: module.notesCompletes,
              total: module.etudiantsInscrits,
            }))} />
          )}
        table={(
          <DataTable columns={['Module', 'Notes complètes', 'Étudiants inscrits', 'Moyenne']}
            rows={stats.modules.map((module) => [module.code, module.notesCompletes, module.etudiantsInscrits, formatMoyenne(module.moyenne)])} />
        )}
      />
    </Stack>
  );
}

function StudentDashboard({ stats }) {
  return (
    <Stack spacing={3}>
      <KpiRow>
        <StatTile label="Moyenne du dernier semestre" value={surVingt(stats.derniereMoyenne)}
          detail={stats.dernierSemestre
            ? <Stack direction="row" spacing={1} alignItems="center" component="span"><span>{stats.dernierSemestre}</span><StatutChip statut={stats.derniereDecision} /></Stack>
            : 'Aucun semestre complet pour l\'instant'} />
        <StatTile label="Modules validés" value={`${stats.modulesValides} / ${stats.modulesNotes}`}
          detail="Moyenne d'au moins 12 sur les modules notés" />
        <StatTile label="Modules en attente de note" value={stats.modulesEnAttente} />
        <StatTile label="Séances par semaine" value={stats.seancesParSemaine} detail="Selon votre emploi du temps" />
      </KpiRow>
      <ChartCard
        title="Mes moyennes par module"
        subtitle="Sur 20 ; le trait vertical marque le seuil d'admission (12)"
        chart={stats.moyennesModules.length === 0
          ? <Typography color="text.secondary">Aucune moyenne de module n'est encore calculée.</Typography>
          : (
            <BarList ariaLabel="Mes moyennes par module" max={20} formatValue={formatMoyenne}
              reference={{ value: 12, label: 'Admis (12)' }}
              items={stats.moyennesModules.map((module) => ({
                key: module.code,
                label: module.code,
                sublabel: module.semestreCode,
                value: module.moyenne,
                tooltip: `${module.code} — ${module.intitule} : ${formatMoyenne(module.moyenne)} / 20 (${STATUT_META[module.statut]?.label ?? 'en attente'})`,
              }))} />
          )}
        table={(
          <DataTable columns={['Module', 'Semestre', 'Moyenne', 'Résultat']}
            rows={stats.moyennesModules.map((module) => [module.code, module.semestreCode, formatMoyenne(module.moyenne),
              STATUT_META[module.statut]?.label ?? '—'])} />
        )}
      />
    </Stack>
  );
}

/**
 * SMAR-19 (US-14) : tableau de bord adapté au profil, 4 indicateurs et 1 graphique calculés par le backend.
 */
function RoleDashboardPage() {
  const { user, role } = useSelector((state) => state.auth);
  const [stats, setStats] = useState(null);
  const [health, setHealth] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    axiosClient.get('/dashboard/stats')
      .then(({ data }) => { if (active) setStats(data); })
      .catch((requestError) => {
        if (active) setError(apiErrorMessage(requestError, 'Impossible de charger le tableau de bord.'));
      })
      .finally(() => { if (active) setLoading(false); });
    if (role === 'ADMIN') {
      axiosClient.get('/health')
        .then(({ data }) => { if (active) setHealth(data); })
        .catch(() => { if (active) setHealth({ status: 'DOWN', database: 'DOWN' }); });
    }
    return () => { active = false; };
  }, [role]);

  return (
    <Stack spacing={3}>
      <Box>
        <Typography variant="h4" fontWeight={700} gutterBottom>
          Bienvenue, {user?.prenom} {user?.nom}
        </Typography>
        <Typography color="text.secondary">{ROLE_DESCRIPTION[role] || 'Espace personnel SmartCampus.'}</Typography>
      </Box>

      {error && <Alert severity="error">{error}</Alert>}
      {loading && <Box display="flex" justifyContent="center" py={8}><CircularProgress aria-label="Chargement du tableau de bord" /></Box>}

      {stats?.profil === 'ADMIN' && <AdminDashboard stats={stats} health={health} />}
      {stats?.profil === 'ENSEIGNANT' && <TeacherDashboard stats={stats} />}
      {stats?.profil === 'ETUDIANT' && <StudentDashboard stats={stats} />}
    </Stack>
  );
}

export default RoleDashboardPage;
