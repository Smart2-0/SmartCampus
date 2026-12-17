import { useSelector } from 'react-redux';
import { Navigate, Route, Routes } from 'react-router-dom';
import Layout from './components/Layout';
import ProtectedRoute from './components/ProtectedRoute';
import AcademicHistoryPage from './pages/AcademicHistoryPage';
import AdminUsersPage from './pages/AdminUsersPage';
import ChangePasswordPage from './pages/ChangePasswordPage';
import DeliberationPage from './pages/DeliberationPage';
import FormationsPage from './pages/FormationsPage';
import GradeEntryPage from './pages/GradeEntryPage';
import LoginPage from './pages/LoginPage';
import MyModulesPage from './pages/MyModulesPage';
import RoleDashboardPage from './pages/RoleDashboardPage';
import StudentsPage from './pages/StudentsPage';
import StudentDetailPage from './pages/StudentDetailPage';
import TeachersPage from './pages/TeachersPage';
import TimetableAdminPage from './pages/TimetableAdminPage';
import TimetablePage from './pages/TimetablePage';
import UnauthorizedPage from './pages/UnauthorizedPage';
import { getHomeRouteByRole } from './store/authSlice';

function RootRedirect() {
  const { isAuthenticated, role } = useSelector((state) => state.auth);
  if (!isAuthenticated || !role) {
    return <Navigate to="/login" replace />;
  }
  return <Navigate to={getHomeRouteByRole(role)} replace />;
}

function App() {
  return (
    <Routes>
      <Route path="/" element={<RootRedirect />} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/unauthorized" element={<UnauthorizedPage />} />

      <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
        <Route
          path="/admin"
          element={<Layout><RoleDashboardPage /></Layout>}
        />
        <Route
          path="/admin/formations"
          element={<Layout><FormationsPage /></Layout>}
        />
        <Route
          path="/admin/users"
          element={<Layout><AdminUsersPage /></Layout>}
        />
        <Route
          path="/admin/enseignants"
          element={<Layout><TeachersPage /></Layout>}
        />
        <Route
          path="/admin/deliberations"
          element={<Layout><DeliberationPage /></Layout>}
        />
        <Route
          path="/admin/emploi-du-temps"
          element={<Layout><TimetableAdminPage /></Layout>}
        />
        <Route
          path="/admin/historique-academique"
          element={<Layout><AcademicHistoryPage /></Layout>}
        />
        <Route
          path="/etudiants/:id/historique"
          element={<Layout><AcademicHistoryPage /></Layout>}
        />
      </Route>

      <Route element={<ProtectedRoute allowedRoles={['ADMIN', 'ENSEIGNANT']} />}>
        <Route
          path="/etudiants"
          element={<Layout><StudentsPage /></Layout>}
        />
        <Route
          path="/etudiants/:id"
          element={<Layout><StudentDetailPage /></Layout>}
        />
        <Route
          path="/notes"
          element={<Layout><GradeEntryPage /></Layout>}
        />
      </Route>

      <Route element={<ProtectedRoute allowedRoles={['ENSEIGNANT', 'ETUDIANT']} />}>
        <Route
          path="/emploi-du-temps"
          element={<Layout><TimetablePage /></Layout>}
        />
      </Route>

      <Route element={<ProtectedRoute allowedRoles={['ENSEIGNANT']} />}>
        <Route
          path="/enseignant"
          element={<Layout><RoleDashboardPage /></Layout>}
        />
        <Route
          path="/enseignant/modules"
          element={<Layout><MyModulesPage /></Layout>}
        />
      </Route>

      <Route element={<ProtectedRoute allowedRoles={['ETUDIANT']} />}>
        <Route
          path="/etudiant"
          element={<Layout><RoleDashboardPage /></Layout>}
        />
        <Route
          path="/historique-academique"
          element={<Layout><AcademicHistoryPage /></Layout>}
        />
      </Route>

      <Route element={<ProtectedRoute />}>
        <Route
          path="/profil/mot-de-passe"
          element={<Layout><ChangePasswordPage /></Layout>}
        />
      </Route>

      <Route path="*" element={<RootRedirect />} />
    </Routes>
  );
}

export default App;
