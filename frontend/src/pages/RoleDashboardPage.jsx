import { useCallback, useEffect, useState } from 'react';
import { useSelector } from 'react-redux';
import { Alert, Box, Button, Card, CardContent, Grid2, LinearProgress, Skeleton, Stack, Typography } from '@mui/material';
import RefreshIcon from '@mui/icons-material/Refresh';
import axiosClient from '../api/axiosClient';

const number = (value) => value == null ? '—' : new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 2 }).format(value);
const percent = (value) => value == null ? '—' : number(value) + ' %';
const statusLabel = { ADMIS: 'Admis', RATTRAPAGE: 'Rattrapage', AJOURNE: 'Ajourné' };

function Kpi({ label, value, helper }) {
  return <Card sx={{ height: '100%', borderRadius: 3 }}><CardContent>
    <Typography color="text.secondary" variant="body2">{label}</Typography>
    <Typography variant="h4" fontWeight={700} sx={{ my: 1 }}>{value}</Typography>
    {helper && <Typography variant="caption" color="text.secondary">{helper}</Typography>}
  </CardContent></Card>;
}

function ModuleBars({ items }) {
  if (!items?.length) return <Typography color="text.secondary">Aucune donnée de notes disponible.</Typography>;
  const maximum = Math.max(20, ...items.map((item) => item.moyenne || 0));
  return <Stack spacing={1.5}>{items.map((item) => <Box key={item.moduleId}>
    <Stack direction="row" justifyContent="space-between" spacing={2}>
      <Typography variant="body2">{item.code} — {item.intitule}</Typography>
      <Typography variant="body2" fontWeight={600}>{item.moyenne == null ? '—' : number(item.moyenne) + ' / 20'}</Typography>
    </Stack>
    <LinearProgress variant="determinate" value={Math.min(100, 100 * (item.moyenne || 0) / maximum)} sx={{ mt: .75, height: 9, borderRadius: 5 }} />
  </Box>)}</Stack>;
}

function StudentRadar({ items }) {
  const graded = (items || []).filter((item) => item.moyenne != null).slice(0, 8);
  if (graded.length < 3) return <ModuleBars items={graded} />;
  const cx = 150; const cy = 115; const radius = 82;
  const point = (index, value) => { const angle = -Math.PI / 2 + (2 * Math.PI * index) / graded.length; const r = radius * Math.max(0, Math.min(20, value || 0)) / 20; return [cx + r * Math.cos(angle), cy + r * Math.sin(angle)]; };
  const polygon = graded.map((item, i) => point(i, item.moyenne).join(',')).join(' ');
  const labels = graded.map((item, i) => { const [x,y] = point(i, 20); return <text key={item.moduleId} x={x} y={y} textAnchor="middle" fontSize="9" fill="currentColor">{item.code}</text>; });
  return <Box sx={{ overflowX: 'auto' }}><svg viewBox="0 0 300 235" role="img" aria-label="Radar des moyennes par module" style={{ width: '100%', maxWidth: 420, color: '#475569' }}>
    {[.25,.5,.75,1].map((scale) => <circle key={scale} cx={cx} cy={cy} r={radius * scale} fill="none" stroke="#cbd5e1" />)}
    {graded.map((item, i) => { const [x,y] = point(i, 20); return <line key={item.moduleId} x1={cx} y1={cy} x2={x} y2={y} stroke="#cbd5e1" />; })}
    <polygon points={polygon} fill="rgba(37, 99, 235, .2)" stroke="#2563eb" strokeWidth="2" />{labels}
  </svg></Box>;
}

function AdminDashboard({ data }) {
  return <>
    <Grid2 container spacing={2.5}>
      <Grid2 size={{ xs: 12, sm: 6, lg: 3 }}><Kpi label="Étudiants actifs" value={number(data.nombreEtudiants)} /></Grid2>
      <Grid2 size={{ xs: 12, sm: 6, lg: 3 }}><Kpi label="Enseignants actifs" value={number(data.nombreEnseignants)} /></Grid2>
      <Grid2 size={{ xs: 12, sm: 6, lg: 3 }}><Kpi label="Filières" value={number(data.nombreFilieres)} /></Grid2>
      <Grid2 size={{ xs: 12, sm: 6, lg: 3 }}><Kpi label="Taux de réussite" value={percent(data.tauxReussiteGlobal)} helper={'Moyenne générale : '+(data.moyenneGenerale == null ? '—' : number(data.moyenneGenerale)+' / 20')} /></Grid2>
    </Grid2>
    <Card sx={{ borderRadius: 3 }}><CardContent><Typography variant="h6" fontWeight={700} gutterBottom>Indicateurs par filière</Typography>
      {!data.statsParFiliere?.length ? <Typography color="text.secondary">Aucune filière enregistrée.</Typography> : <Stack spacing={2}>
        {data.statsParFiliere.map((item) => <Box key={item.filiereId}>
          <Stack direction="row" justifyContent="space-between" gap={1}><Typography fontWeight={600}>{item.code} — {item.intitule}</Typography><Typography variant="body2">{number(item.nombreEtudiants)} étudiants · moy. {number(item.moyenneGenerale)} · réussite {percent(item.tauxReussite)}</Typography></Stack>
          <LinearProgress variant="determinate" value={Math.min(100, item.tauxReussite || 0)} sx={{ mt: 1, height: 8, borderRadius: 4 }} />
        </Box>)}
      </Stack>}</CardContent></Card>
  </>;
}

function TeacherDashboard({ data }) {
  return <>
    <Grid2 container spacing={2.5}>
      <Grid2 size={{ xs: 12, sm: 6, lg: 3 }}><Kpi label="Modules affectés" value={number(data.nombreModulesEnseignes)} helper="Selon les affectations pédagogiques" /></Grid2>
      <Grid2 size={{ xs: 12, sm: 6, lg: 3 }}><Kpi label="Étudiants suivis" value={number(data.nombreEtudiantsSuivis)} /></Grid2>
      <Grid2 size={{ xs: 12, sm: 6, lg: 3 }}><Kpi label="Moyenne des notes saisies" value={data.moyenneModulesEnseignes == null ? '—' : number(data.moyenneModulesEnseignes) + ' / 20'} /></Grid2>
      <Grid2 size={{ xs: 12, sm: 6, lg: 3 }}><Kpi label="Taux de réussite" value={percent(data.tauxReussiteModulesEnseignes)} helper="Admis / notes délibérées" /></Grid2>
    </Grid2>
    <Card sx={{ borderRadius: 3 }}><CardContent><Typography variant="h6" fontWeight={700} gutterBottom>Moyenne par module</Typography><ModuleBars items={data.statsParModule} /></CardContent></Card>
  </>;
}

function StudentDashboard({ data }) {
  return <>
    <Grid2 container spacing={2.5}>
      <Grid2 size={{ xs: 12, sm: 6, lg: 3 }}><Kpi label="Semestre affiché" value={data.semestreCode || '—'} /></Grid2>
      <Grid2 size={{ xs: 12, sm: 6, lg: 3 }}><Kpi label="Moyenne du semestre" value={data.moyenneSemestreCourant == null ? '—' : number(data.moyenneSemestreCourant) + ' / 20'} /></Grid2>
      <Grid2 size={{ xs: 12, sm: 6, lg: 3 }}><Kpi label="Décision" value={statusLabel[data.statutSemestreCourant] || 'En attente'} /></Grid2>
      <Grid2 size={{ xs: 12, sm: 6, lg: 3 }}><Kpi label="Modules validés" value={number(data.nombreModulesValides) + ' / ' + number(data.nombreModulesTotal)} helper={percent(data.progressionSemestre)} /></Grid2>
    </Grid2>
    <Card sx={{ borderRadius: 3 }}><CardContent><Typography variant="h6" fontWeight={700} gutterBottom>Progression du semestre</Typography>
      <LinearProgress variant="determinate" value={Math.max(0, Math.min(100, data.progressionSemestre || 0))} sx={{ height: 12, borderRadius: 6 }} />
      <Typography variant="caption" color="text.secondary">Progression calculée comme modules admis / modules du semestre.</Typography>
    </CardContent></Card>
    <Card sx={{ borderRadius: 3 }}><CardContent><Typography variant="h6" fontWeight={700} gutterBottom>Profil des notes par module</Typography><StudentRadar items={data.statsParModule} /></CardContent></Card>
  </>;
}

function RoleDashboardPage() {
  const { user, role } = useSelector((state) => state.auth);
  const [data, setData] = useState(null); const [loading, setLoading] = useState(true); const [error, setError] = useState(null);
  const load = useCallback(async (initial = false) => {
    if (initial) setLoading(true);
    try { const response = await axiosClient.get('/dashboard/stats'); setData(response.data); setError(null); }
    catch (err) { setError(err.response?.data?.message || 'Impossible de charger les statistiques.'); }
    finally { if (initial) setLoading(false); }
  }, []);
  useEffect(() => { load(true); const timer = window.setInterval(() => load(false), 60000); return () => window.clearInterval(timer); }, [load]);
  return <Stack spacing={3}>
    <Box><Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" alignItems={{ sm: 'center' }} gap={1}>
      <Box><Typography variant="h4" fontWeight={700} gutterBottom>Tableau de bord</Typography><Typography color="text.secondary">Bonjour {user?.prenom} {user?.nom} — indicateurs de votre espace {role?.toLowerCase()}.</Typography></Box>
      <Button onClick={() => load(false)} startIcon={<RefreshIcon />} variant="outlined">Actualiser</Button>
    </Stack></Box>
    {error && <Alert severity="error" action={<Button color="inherit" size="small" onClick={() => load(false)}>Réessayer</Button>}>{error}</Alert>}
    {loading ? <Grid2 container spacing={2.5}>{[0,1,2,3].map((n) => <Grid2 key={n} size={{ xs: 12, sm: 6, lg: 3 }}><Skeleton variant="rounded" height={132} /></Grid2>)}</Grid2> : data && (role === 'ADMIN' ? <AdminDashboard data={data} /> : role === 'ENSEIGNANT' ? <TeacherDashboard data={data} /> : <StudentDashboard data={data} />)}
    {data?.genereLe && <Typography variant="caption" color="text.secondary">Données calculées à {new Date(data.genereLe).toLocaleTimeString('fr-FR')} · actualisation automatique toutes les 60 s.</Typography>}
  </Stack>;
}

export default RoleDashboardPage;
