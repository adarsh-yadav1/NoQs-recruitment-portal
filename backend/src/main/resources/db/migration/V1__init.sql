CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE users (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  name text NOT NULL, email text NOT NULL, password_hash text, role text NOT NULL CHECK (role IN ('ADMIN','INTERVIEWER','CANDIDATE')), status text NOT NULL CHECK (status IN ('PENDING','ACTIVE','DISABLED'))
);

CREATE TABLE refresh_tokens (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  user_id uuid NOT NULL REFERENCES users(id), token_hash text NOT NULL UNIQUE, expires_at timestamptz NOT NULL, revoked_at timestamptz
);

CREATE TABLE account_tokens (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  user_id uuid NOT NULL REFERENCES users(id), type text NOT NULL, token_hash text NOT NULL UNIQUE, expires_at timestamptz NOT NULL, used_at timestamptz
);

CREATE TABLE candidate_profiles (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  user_id uuid NOT NULL REFERENCES users(id) UNIQUE, phone text, linkedin_url text, portfolio_url text
);

CREATE TABLE interviewer_profiles (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  user_id uuid NOT NULL REFERENCES users(id) UNIQUE, designation text, expertise text[]
);

CREATE TABLE jobs (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  title text NOT NULL, description text NOT NULL, department text NOT NULL, required_skills text[] NOT NULL, experience text, education text, type text NOT NULL CHECK (type IN ('INTERNSHIP','FULL_TIME')), openings int NOT NULL CHECK (openings > 0), deadline date NOT NULL, status text NOT NULL CHECK (status IN ('DRAFT','OPEN','CLOSED','ARCHIVED')), created_by uuid NOT NULL REFERENCES users(id)
);

CREATE TABLE applications (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  job_id uuid NOT NULL REFERENCES jobs(id), candidate_id uuid NOT NULL REFERENCES candidate_profiles(id), phone text NOT NULL, linkedin_url text, portfolio_url text, additional_info text, status text NOT NULL CHECK (status IN ('APPLIED','UNDER_REVIEW','SHORTLISTED','INTERVIEW_SCHEDULED','INTERVIEW_COMPLETED','SELECTED','REJECTED','WITHDRAWN')), version int NOT NULL DEFAULT 0
);

CREATE TABLE resumes (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  application_id uuid NOT NULL REFERENCES applications(id) UNIQUE, storage_key text NOT NULL UNIQUE, file_name text NOT NULL, mime_type text NOT NULL, size_bytes int NOT NULL CHECK (size_bytes <= 5242880), extracted_text text
);

CREATE TABLE resume_analyses (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  resume_id uuid NOT NULL REFERENCES resumes(id), state text NOT NULL CHECK (state IN ('PENDING','RUNNING','DONE','FAILED')), result jsonb, match_score int CHECK (match_score BETWEEN 0 AND 100), model text, prompt_version text, attempts int NOT NULL DEFAULT 0, error text
);

CREATE TABLE assignments (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  application_id uuid NOT NULL REFERENCES applications(id), interviewer_id uuid NOT NULL REFERENCES interviewer_profiles(id), round_no int NOT NULL CHECK (round_no > 0), assigned_by uuid NOT NULL REFERENCES users(id), UNIQUE (application_id, interviewer_id, round_no)
);

CREATE TABLE slots (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  interviewer_id uuid NOT NULL REFERENCES interviewer_profiles(id), start_at timestamptz NOT NULL, end_at timestamptz NOT NULL, status text NOT NULL CHECK (status IN ('OPEN','BOOKED','REMOVED')), CHECK (end_at > start_at)
);

CREATE TABLE interviews (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  application_id uuid NOT NULL REFERENCES applications(id), slot_id uuid NOT NULL REFERENCES slots(id), round_no int NOT NULL, status text NOT NULL CHECK (status IN ('SCHEDULED','COMPLETED','CANCELLED')), meeting_link text, reschedule_count int NOT NULL DEFAULT 0, cancel_reason text
);

CREATE TABLE feedback (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  interview_id uuid NOT NULL REFERENCES interviews(id) UNIQUE, author_id uuid NOT NULL REFERENCES users(id), technical int NOT NULL CHECK (technical BETWEEN 1 AND 5), communication int NOT NULL CHECK (communication BETWEEN 1 AND 5), problem_solving int NOT NULL CHECK (problem_solving BETWEEN 1 AND 5), subject_knowledge int NOT NULL CHECK (subject_knowledge BETWEEN 1 AND 5), overall int NOT NULL CHECK (overall BETWEEN 1 AND 5), strengths text NOT NULL, weaknesses text NOT NULL, recommendation text NOT NULL CHECK (recommendation IN ('SELECT','HOLD','REJECT')), notes text
);

CREATE TABLE questions (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  interview_id uuid NOT NULL REFERENCES interviews(id), category text NOT NULL, text text NOT NULL, source text NOT NULL, completed boolean NOT NULL DEFAULT false
);

CREATE TABLE notifications (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  user_id uuid NOT NULL REFERENCES users(id), type text NOT NULL, payload jsonb, state text NOT NULL, attempts int NOT NULL DEFAULT 0, sent_at timestamptz
);

CREATE TABLE status_history (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  application_id uuid NOT NULL REFERENCES applications(id), from_status text, to_status text NOT NULL, changed_by uuid NOT NULL REFERENCES users(id)
);

CREATE TABLE audit_log (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  actor_id uuid REFERENCES users(id), action text NOT NULL, target_type text NOT NULL, target_id uuid
);

CREATE UNIQUE INDEX users_email ON users (lower(email));
ALTER TABLE slots ADD CONSTRAINT slots_no_overlap EXCLUDE USING gist
  (interviewer_id WITH =, tstzrange(start_at, end_at) WITH &&) WHERE (status <> 'REMOVED');
CREATE UNIQUE INDEX one_active_application ON applications (job_id, candidate_id) WHERE status <> 'WITHDRAWN';
CREATE UNIQUE INDEX one_booking_per_slot ON interviews (slot_id) WHERE status = 'SCHEDULED';
CREATE UNIQUE INDEX one_booking_per_round ON interviews (application_id, round_no) WHERE status = 'SCHEDULED';
CREATE INDEX ON applications (status, created_at);
CREATE INDEX ON applications (job_id);
CREATE INDEX ON slots (interviewer_id, start_at);
CREATE INDEX ON assignments (interviewer_id);
