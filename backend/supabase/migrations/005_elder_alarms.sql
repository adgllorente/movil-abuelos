-- ============================================================================
-- 005 — Wake-up alarms she can set herself
--
-- Alarms reuse public.elder_reminders (exact, full-screen, alarm sound, every day
-- at time_hm; deleting = active=false, like medicines):
--   kind          'medication' (every row before this migration) | 'alarm'
--   created_by    'family' (set from AbueloOS Familia) | 'elder' (set on her phone)
--   confirmed_at  when she switched it off ("¡YA ME HE LEVANTADO!"), so the family
--                 sees "Apagada hoy a las 8:31". confirmed_date stays the day.
-- On public.elders:
--   allow_elder_alarms  shows the DESPERTADOR button on her home screen
--   max_elder_alarms    how many alarms she can set herself (1..5)
--
-- The 002 policies are per row and its grants are per table, so the anon key can
-- already read, insert and update these columns (the phone inserts the alarms
-- she sets with created_by = 'elder').
--
-- Plain PostgreSQL: works on Supabase and on a self-hosted Postgres + PostgREST.
-- Safe to run more than once.
-- ============================================================================

alter table public.elder_reminders add column if not exists kind text not null default 'medication';
alter table public.elder_reminders add column if not exists created_by text not null default 'family';
alter table public.elder_reminders add column if not exists confirmed_at timestamptz;

alter table public.elder_reminders drop constraint if exists elder_reminders_kind_check;
alter table public.elder_reminders add constraint elder_reminders_kind_check
    check (kind in ('medication', 'alarm'));

alter table public.elder_reminders drop constraint if exists elder_reminders_created_by_check;
alter table public.elder_reminders add constraint elder_reminders_created_by_check
    check (created_by in ('family', 'elder'));

alter table public.elders add column if not exists allow_elder_alarms boolean not null default true;
alter table public.elders add column if not exists max_elder_alarms int not null default 2;

alter table public.elders drop constraint if exists elders_max_elder_alarms_check;
alter table public.elders add constraint elders_max_elder_alarms_check
    check (max_elder_alarms between 1 and 5);

-- PostgREST caches the schema: ask it to see the new columns now.
notify pgrst, 'reload schema';
