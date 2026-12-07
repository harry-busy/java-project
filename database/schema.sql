-- Run once in the Supabase SQL editor before APP_MODE=live.
-- JDBC credentials remain server-side. Browser clients access the Java API only.
begin;
create table if not exists public.campus_meta(id integer primary key check(id=1), revision bigint not null default 0);
insert into public.campus_meta(id,revision) values(1,0) on conflict(id) do nothing;
create table if not exists public.students(
  id text primary key, name text not null, email text not null unique,
  usn text not null unique, department text not null,
  semester integer not null check(semester between 1 and 12),
  student_type text not null default 'Student' check(student_type in ('Student','ScholarshipStudent'))
);
create unique index if not exists students_email_case_insensitive on public.students(lower(email));
create unique index if not exists students_usn_case_insensitive on public.students(upper(usn));
create table if not exists public.courses(
  id text primary key, code text not null unique, title text not null,
  description text not null, category text not null,
  credits integer not null check(credits between 1 and 12),
  capacity integer not null check(capacity between 1 and 1000),
  instructor text not null, schedule text not null, color text not null check(color ~ '^#[0-9a-fA-F]{6}$')
);
create table if not exists public.enrollments(
  id text primary key, student_id text not null references public.students(id),
  course_id text not null references public.courses(id), registered_at text not null,
  status text not null check(status in ('Enrolled','Completed','Withdrawn')),
  grade text not null default '' check(grade in ('','O','A+','A','B+','B','C','P','F')),
  check(status <> 'Completed' or grade <> '')
);
create unique index if not exists one_active_enrollment on public.enrollments(student_id,course_id) where status <> 'Withdrawn';
alter table public.campus_meta enable row level security;
alter table public.students enable row level security;
alter table public.courses enable row level security;
alter table public.enrollments enable row level security;
revoke all on public.campus_meta, public.students, public.courses, public.enrollments from PUBLIC, anon, authenticated;
-- No browser policies: the Java server validates Supabase sessions and the administrator allowlist.
-- All Java writes lock campus_meta(id=1), compare revisions, and commit atomically.
commit;
