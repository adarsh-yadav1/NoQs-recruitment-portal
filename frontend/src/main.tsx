import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter, Route, Routes } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import Jobs from './pages/public/Jobs';
import Candidate from './pages/candidate/Home';
import Hr from './pages/hr/Home';
import Interviewer from './pages/interviewer/Home';

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={new QueryClient()}>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<Jobs />} />
          <Route path="/candidate" element={<Candidate />} />
          <Route path="/hr" element={<Hr />} />
          <Route path="/interviewer" element={<Interviewer />} />
        </Routes>
      </BrowserRouter>
    </QueryClientProvider>
  </StrictMode>,
);
