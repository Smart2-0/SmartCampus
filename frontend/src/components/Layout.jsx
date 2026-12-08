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
import DashboardIcon from '@mui/icons-material/Dashboard';
import KeyIcon from '@mui/icons-material/Key';
import LogoutIcon from '@mui/icons-material/Logout';
import MenuBookIcon from '@mui/icons-material/MenuBook';
import MenuIcon from '@mui/icons-material/Menu';
import PeopleIcon from '@mui/icons-material/People';
import EventNoteIcon from '@mui/icons-material/EventNote';
import GradeIcon from '@mui/icons-material/Grade';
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
    ...(role === 'ADMIN' ? [{ label: 'Enseignants', path: '/admin/enseignants', icon: <PeopleIcon /> }] : []),
    ...(role === 'ADMIN' ? [{ label: 'Planifier l’emploi du temps', path: '/admin/emploi-du-temps', icon: <EventNoteIcon /> }] : []),
    ...(role === 'ADMIN' || role === 'ENSEIGNANT'
      ? [{ label: 'Saisie des notes', path: '/notes/saisie', icon: <GradeIcon /> }]
      : []),
    ...(role === 'ADMIN' ? [{ label: 'Gestion des comptes', path: '/admin/users', icon: <PeopleIcon /> }] : []),
    ...(role === 'ENSEIGNANT' || role === 'ETUDIANT'
      ? [{ label: 'Emploi du temps', path: '/emploi-du-temps', icon: <EventNoteIcon /> }]
      : []),
    ...(role === 'ETUDIANT'
      ? [{ label: 'Mes notes', path: '/mes-notes', icon: <GradeIcon /> }]
      : []),
    ...(role === 'ETUDIANT' ? [{ label: 'Historique académique', path: '/historique-academique', icon: <SchoolIcon /> }] : []),
    ...(role === 'ADMIN' ? [{ label: 'Historique académique', path: '/admin/historique-academique', icon: <SchoolIcon /> }] : []),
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
            ENSAM Meknès — Espace {roleMeta.label}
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
              sx={{ bgcolor: 'rgba(255,255,255,0.9)', fontWeight: 600 }}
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

