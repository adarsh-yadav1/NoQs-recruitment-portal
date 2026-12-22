import type { AuthUser, Job } from '../types/api';

export interface MockAccount extends AuthUser {
  password: string;
}

export const MOCK_ACCOUNTS: MockAccount[] = [
  {
    id: '11111111-1111-1111-1111-111111111111',
    name: 'Neha Yadav',
    email: 'hr@noqs.in',
    password: 'Password@123',
    role: 'HR',
    profile: { designation: 'HR Lead', phone: '+91 98765 43210' },
  },
  {
    id: '22222222-2222-2222-2222-222222222222',
    name: 'Ravi Sharma',
    email: 'ravi@noqs.in',
    password: 'Password@123',
    role: 'INT',
    profile: {
      designation: 'Senior SDE',
      expertise: ['Java', 'Spring Boot', 'PostgreSQL', 'System Design'],
    },
  },
  {
    id: '33333333-3333-3333-3333-333333333333',
    name: 'Asha Verma',
    email: 'asha@example.com',
    password: 'Password@123',
    role: 'CAN',
    profile: {
      phone: '+91 91234 56789',
      linkedinUrl: 'https://linkedin.com/in/ashaverma',
      portfolioUrl: 'https://github.com/ashaverma',
    },
  },
];

export const MOCK_JOBS: Job[] = [
  {
    id: 'aaaa1111-1111-1111-1111-111111111111',
    title: 'Java Backend Intern',
    description:
      'Build REST APIs, database migrations, and automated tests for NoQs internal platforms using Java 21, Spring Boot, and PostgreSQL.',
    department: 'Engineering',
    requiredSkills: ['Java', 'Spring Boot', 'SQL', 'REST APIs', 'Git'],
    experience: '0-1 years',
    education: 'B.Tech / B.E. / MCA (CS/IT)',
    type: 'INTERNSHIP',
    openings: 3,
    deadline: '2027-01-31',
    status: 'OPEN',
  },
  {
    id: 'aaaa2222-2222-2222-2222-222222222222',
    title: 'React Frontend Intern',
    description:
      'Develop responsive dashboards, role-based portals, and API integrations in React, TypeScript, and modern CSS.',
    department: 'Engineering',
    requiredSkills: ['React', 'TypeScript', 'HTML/CSS', 'REST APIs'],
    experience: '0-1 years',
    education: 'B.Tech / BCA / Equivalent',
    type: 'INTERNSHIP',
    openings: 2,
    deadline: '2027-01-25',
    status: 'OPEN',
  },
  {
    id: 'aaaa3333-3333-3333-3333-333333333333',
    title: 'AI / ML Engineering Intern',
    description:
      'Work on document extraction, LLM prompt pipelines, and structured candidate-job matching workflows.',
    department: 'AI & Data',
    requiredSkills: ['Python', 'LLMs', 'NLP', 'FastAPI', 'PostgreSQL'],
    experience: '0-1 years',
    education: 'B.Tech / M.Tech (CS/AI)',
    type: 'INTERNSHIP',
    openings: 2,
    deadline: '2027-02-10',
    status: 'OPEN',
  },
  {
    id: 'aaaa4444-4444-4444-4444-444444444444',
    title: 'QA & DevOps Engineer',
    description:
      'Own API test suites, Docker Compose environments, CI pipelines, and end-to-end release verification.',
    department: 'Quality & Infra',
    requiredSkills: ['Postman', 'Docker', 'GitHub Actions', 'PostgreSQL', 'Linux'],
    experience: '1-2 years',
    education: 'Any Engineering Graduate',
    type: 'FULL_TIME',
    openings: 1,
    deadline: '2027-02-15',
    status: 'OPEN',
  },
  {
    id: 'aaaa5555-5555-5555-5555-555555555555',
    title: 'UI/UX Product Design Intern',
    description:
      'Design candidate-facing workflows, wireframes, and component systems for internal SaaS tools.',
    department: 'Design',
    requiredSkills: ['Figma', 'Wireframing', 'Design Systems', 'User Research'],
    experience: '0-1 years',
    education: 'Any Design / Engineering Discipline',
    type: 'INTERNSHIP',
    openings: 1,
    deadline: '2026-12-15',
    status: 'CLOSED',
  },
];
