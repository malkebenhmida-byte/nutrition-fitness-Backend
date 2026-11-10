import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import RegisterPro from './pages/RegisterPro';
import LoginPro from './pages/LoginPro';
import ForgotPassword from './pages/ForgotPassword';
import ResetPassword from './pages/ResetPassword';
import MesClients from './pages/MesClients';
import EvolutionClient from './pages/EvolutionClient';
import SeancesSportives from './pages/SeancesSportives';
import PlanNutritionnel from './pages/PlanNutritionnel';
import AdminLogin from './pages/AdminLogin';
import AdminDashboard from './pages/AdminDashboard';

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        {/* Auth pro */}
        <Route path="/register" element={<RegisterPro />} />
        <Route path="/login" element={<LoginPro />} />
        <Route path="/forgot-password" element={<ForgotPassword />} />
        <Route path="/reset-password" element={<ResetPassword />} />

        {/* Pro dashboard */}
        <Route path="/dashboard" element={<MesClients />} />
        <Route path="/clients/:clientId/evolution" element={<EvolutionClient />} />
        <Route path="/clients/:clientId/seances" element={<SeancesSportives />} />
        <Route path="/clients/:clientId/plan" element={<PlanNutritionnel />} />

        {/* Admin */}
        <Route path="/admin" element={<AdminLogin />} />
        <Route path="/admin/dashboard" element={<AdminDashboard />} />

        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    </BrowserRouter>
  );
}
