import { Navigate, Outlet, Route, Routes, useLocation } from 'react-router-dom';
import { useAuth } from './auth/AuthContext';
import { Shell } from './components/Shell';
import { Cases } from './pages/Cases';
import { Login } from './pages/Login';
import { Proof } from './pages/Proof';
import { Rules } from './pages/Rules';
import { Simulate } from './pages/Simulate';
import { Trace } from './pages/Trace';
import { Users } from './pages/Users';
import { Watch } from './pages/Watch';

function RequireAuth() {
  const { user } = useAuth();
  const location = useLocation();
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  return <Outlet />;
}

export function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route element={<RequireAuth />}>
        <Route element={<Shell />}>
          <Route index element={<Watch />} />
          <Route path="trace" element={<Trace />} />
          <Route path="cases" element={<Cases />} />
          <Route path="rules" element={<Rules />} />
          <Route path="proof" element={<Proof />} />
          <Route path="simulate" element={<Simulate />} />
          <Route path="users" element={<Users />} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
