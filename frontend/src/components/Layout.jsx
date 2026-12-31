import { useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { useLocation, useNavigate } from 'react-router-dom';
import {
  AppBar,
  Box,
  Button,
  Chip,
  Divider,
  Drawer,
  IconButton,
  List,
  ListItem,
  ListItemButton,
  ListItemIcon,
  ListItemText,
  Stack,
  Toolbar,
  Typography,
} from '@mui/material';
import CalendarMonthIcon from '@mui/icons-material/CalendarMonth';
import DashboardIcon from '@mui/icons-material/Dashboard';
import GavelIcon from '@mui/icons-material/Gavel';
import GradingIcon from '@mui/icons-material/Grading';
import HistoryEduIcon from '@mui/icons-material/HistoryEdu';
import KeyIcon from '@mui/icons-material/Key';
import LogoutIcon from '@mui/icons-material/Logout';
import MenuBookIcon from '@mui/icons-material/MenuBook';
import MenuIcon from '@mui/icons-material/Menu';
import CoPresentIcon from '@mui/icons-material/CoPresent';
import PeopleIcon from '@mui/icons-material/People';
import SchoolIcon from '@mui/icons-material/School';
import { getHomeRouteByRole, logout } from '../store/authSlice';

const DRAWER_WIDTH = 240;

const ROLE_LABELS = {
  ADMIN: { label: 'Administrateur', color: 'error' },
  ENSEIGNANT: { label: 'Enseignant', color: 'primary' },
  ETUDIANT: { label: 'Étudiant', color: 'success' },
};

function Layout({ children }) {
  const [mobileOpen, setMobileOpen] = useState(false);
  const { user, role } = useSelector((state) => state.auth);
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const location = useLocation();

  const roleMeta = ROLE_LABELS[role] || { label: role || 'Utilisateur', color: 'default' };
  const homePath = getHomeRouteByRole(role);
  const navItems = [
    { label: 'Tableau de bord', path: homePath, icon: <DashboardIcon /> },
    ...(role === 'ADMIN' || role === 'ENSEIGNANT'
      ? [{ label: 'Étudiants', path: '/etudiants', icon: <SchoolIcon /> }]
      : []),
    ...(role === 'ADMIN'
      ? [{ label: 'Formations', path: '/admin/formations', icon: <MenuBookIcon /> }]
      : []),
    ...(role === 'ADMIN'
      ? [{ label: 'Enseignants', path: '/admin/enseignants', icon: <CoPresentIcon /> }]
      : []),
    ...(role === 'ADMIN'
      ? [{ label: 'Emploi du temps', path: '/admin/emploi-du-temps', icon: <CalendarMonthIcon /> }]
      : []),
    ...(role === 'ENSEIGNANT'
      ? [{ label: 'Mes modules', path: '/enseignant/modules', icon: <MenuBookIcon /> }]
      : []),
    ...(role === 'ENSEIGNANT' || role === 'ETUDIANT'
      ? [{ label: 'Mon emploi du temps', path: '/emploi-du-temps', icon: <CalendarMonthIcon /> }]
      : []),
    ...(role === 'ADMIN' || role === 'ENSEIGNANT'
      ? [{ label: 'Saisie des notes', path: '/notes', icon: <GradingIcon /> }]
      : []),
    ...(role === 'ADMIN'
      ? [{ label: 'Délibérations', path: '/admin/deliberations', icon: <GavelIcon /> }]
      : []),
    ...(role === 'ADMIN'
      ? [{ label: 'Historique académique', path: '/admin/historique-academique', icon: <HistoryEduIcon /> }]
      : []),
    ...(role === 'ETUDIANT'
      ? [{ label: 'Mon historique', path: '/historique-academique', icon: <HistoryEduIcon /> }]
      : []),
    ...(role === 'ADMIN' ? [{ label: 'Gestion des comptes', path: '/admin/users', icon: <PeopleIcon /> }] : []),
    { label: 'Mot de passe', path: '/profil/mot-de-passe', icon: <KeyIcon /> },
  ];

  const handleNavigate = (path) => {
    navigate(path);
    setMobileOpen(false);
  };

  const handleLogout = () => {
    dispatch(logout());
    navigate('/login', { replace: true });
  };

  const drawerContent = (
    <Box>
      <Toolbar sx={{ gap: 1 }}>
        <SchoolIcon color="primary" />
        <Typography variant="h6" fontWeight={700} color="#1E293B" noWrap>
          SmartCampus
        </Typography>
      </Toolbar>
      <Divider />
      <List>
        {navItems.map((item) => (
          <ListItem key={item.path} disablePadding>
            <ListItemButton
              selected={location.pathname === item.path}
              onClick={() => handleNavigate(item.path)}
            >
              <ListItemIcon>{item.icon}</ListItemIcon>
              <ListItemText primary={item.label} />
            </ListItemButton>
          </ListItem>
        ))}
      </List>
    </Box>
  );

  return (
    <Box sx={{ display: 'flex', minHeight: '100vh', bgcolor: 'background.default' }}>
      <AppBar
        position="fixed"
        sx={{
          width: { md: 'calc(100% - ' + DRAWER_WIDTH + 'px)' },
          ml: { md: DRAWER_WIDTH + 'px' },
        }}
      >
        <Toolbar>
          <IconButton
            color="inherit"
            edge="start"
            onClick={() => setMobileOpen(!mobileOpen)}
            sx={{ mr: 2, display: { md: 'none' } }}
          >
            <MenuIcon />
          </IconButton>
          <Typography variant="h6" sx={{ flexGrow: 1 }} noWrap>
            ENSAM Meknès - Espace {roleMeta.label}
          </Typography>
          <Stack direction="row" spacing={1.5} alignItems="center">
            {user && (
              <Typography variant="body2" sx={{ display: { xs: 'none', sm: 'block' } }}>
                {user.prenom} {user.nom}
              </Typography>
            )}
            <Chip
              label={roleMeta.label}
              color={roleMeta.color}
              size="small"
              sx={{
                bgcolor: '#e8f1fb',
                color: '#17324d',
                fontWeight: 600,
                '& .MuiChip-label': { color: '#17324d' },
              }}
            />
            <Button
              color="inherit"
              size="small"
              startIcon={<LogoutIcon />}
              onClick={handleLogout}
            >
              Déconnexion
            </Button>
          </Stack>
        </Toolbar>
      </AppBar>

      <Box component="nav" sx={{ width: { md: DRAWER_WIDTH }, flexShrink: { md: 0 } }}>
        <Drawer
          variant="temporary"
          open={mobileOpen}
          onClose={() => setMobileOpen(false)}
          ModalProps={{ keepMounted: true }}
          sx={{
            display: { xs: 'block', md: 'none' },
            '& .MuiDrawer-paper': { width: DRAWER_WIDTH },
          }}
        >
          {drawerContent}
        </Drawer>
        <Drawer
          variant="permanent"
          sx={{
            display: { xs: 'none', md: 'block' },
            '& .MuiDrawer-paper': { width: DRAWER_WIDTH, boxSizing: 'border-box' },
          }}
          open
        >
          {drawerContent}
        </Drawer>
      </Box>

      <Box
        component="main"
        sx={{
          flexGrow: 1,
          p: 3,
          width: { md: 'calc(100% - ' + DRAWER_WIDTH + 'px)' },
        }}
      >
        <Toolbar />
        {children}
      </Box>
    </Box>
  );
}

export default Layout;
