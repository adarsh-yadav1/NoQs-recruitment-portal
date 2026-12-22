import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { AuthProvider } from './auth/AuthContext';
import ProtectedRoute from './auth/ProtectedRoute';
import Jobs from './pages/public/Jobs';
import JobDetail from './pages/public/JobDetail';
import Login from './pages/public/Login';
import Register from './pages/public/Register';
import ForgotPassword from './pages/public/ForgotPassword';
import CandidateHome from './pages/candidate/Home';
import HrHome from './pages/hr/Home';
import InterviewerHome from './pages/interviewer/Home';
import './styles/global.css';

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: 1,
      refetchOnWindowFocus: false,
    },
  },
});

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <BrowserRouter>
          <Routes>
            <Route path="/" element={<Navigate to="/jobs" replace />} />
            <Route path="/jobs" element={<Jobs />} />
            <Route path="/jobs/:jobId" element={<JobDetail />} />
            <Route path="/login" element={<Login />} />
            <Route path="/register" element={<Register />} />
            <Route path="/forgot-password" element={<ForgotPassword />} />

            <Route
              path="/candidate/*"
              element={
                <ProtectedRoute allowedRoles={['CAN']}>
                  <CandidateHome />
                </ProtectedRoute>
              }
            />
            <Route
              path="/hr/*"
              element={
                <ProtectedRoute allowedRoles={['HR']}>
                  <HrHome />
                </ProtectedRoute>
              }
            />
            <Route
              path="/interviewer/*"
              element={
                <ProtectedRoute allowedRoles={['INT']}>
                  <InterviewerHome />
                </ProtectedRoute>
              }
            />

            <Route path="*" element={<Navigate to="/jobs" replace />} />
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </QueryClientProvider>
  </StrictMode>,
);
