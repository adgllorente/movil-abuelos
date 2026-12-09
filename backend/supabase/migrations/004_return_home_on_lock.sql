-- ============================================================================
-- 004 — Back to the home screen when the screen turns off, and how WhatsApp opens
--
-- return_home_mode      'off'       stay in the app she was using (old behaviour)
--                       'immediate' the phone goes back to its home screen as soon as
--                                   the screen turns off
--                       'delayed'   the same, but only after return_home_delay_min
--                                   minutes with the screen off
-- return_home_delay_min minutes for 'delayed' (1..60)
-- whatsapp_open_mode    'resume'    the WhatsApp button reopens it where she left it
--                                   (old behaviour)
--                       'home'      the WhatsApp button always opens the chat list
--
-- The 002 policies on public.elders are per row and its grants are per table, so
-- the anon key can already read and update these columns.
--
-- Plain PostgreSQL: works on Supabase and on a self-hosted Postgres + PostgREST.
-- Safe to run more than once.
-- ============================================================================

alter table public.elders add column if not exists return_home_mode text not null default 'immediate';
alter table public.elders add column if not exists return_home_delay_min int not null default 5;
alter table public.elders add column if not exists whatsapp_open_mode text not null default 'resume';

alter table public.elders drop constraint if exists elders_return_home_mode_check;
alter table public.elders add constraint elders_return_home_mode_check
    check (return_home_mode in ('off', 'immediate', 'delayed'));

alter table public.elders drop constraint if exists elders_return_home_delay_min_check;
alter table public.elders add constraint elders_return_home_delay_min_check
    check (return_home_delay_min between 1 and 60);

alter table public.elders drop constraint if exists elders_whatsapp_open_mode_check;
alter table public.elders add constraint elders_whatsapp_open_mode_check
    check (whatsapp_open_mode in ('resume', 'home'));

-- PostgREST caches the schema: ask it to see the new columns now.
notify pgrst, 'reload schema';
