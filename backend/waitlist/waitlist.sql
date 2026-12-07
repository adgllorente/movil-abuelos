-- ============================================================================
-- AbueloOS: lista de espera del teléfono ya preparado
--
-- Pega este script entero en el SQL Editor de un proyecto NUEVO de Supabase y
-- pulsa "Run". Se puede ejecutar varias veces sin romper nada (idempotente).
--
-- Qué crea:
--   public.waitlist          una fila por correo (en minúsculas, sin espacios)
--   public.waitlist_admins   correos que pueden ver la lista desde /admin/
--   public.join_waitlist()          apuntarse (la usa la web pública)
--   public.waitlist_admin_list()    ver la lista (solo administradores)
--   public.waitlist_admin_delete()  borrar a alguien (peticiones de baja)
--
-- Seguridad: la web solo lleva la clave pública (anon / publishable). Esa clave
-- NO puede leer ni tocar las tablas: solo puede llamar a estas funciones.
-- Las funciones comprueban todo por su cuenta.
-- ============================================================================

-- 1. Tablas ------------------------------------------------------------------

create table if not exists public.waitlist (
    id              uuid primary key default gen_random_uuid(),
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    email           text not null unique
                    check (email = lower(email) and char_length(email) between 3 and 254),
    name            text check (char_length(name) <= 80),
    province        text check (char_length(province) <= 60),
    for_whom        text check (for_whom in ('madre_padre', 'abuela_abuelo', 'otra_persona')),
    has_android     text check (has_android in ('usa_el_suyo', 'quiere_uno_nuevo', 'no_lo_se')),
    source          text check (char_length(source) <= 60),
    consent_at      timestamptz not null default now(),
    consent_version text not null
);

comment on table public.waitlist is
    'Lista de espera del teléfono AbueloOS ya preparado. Nadie paga nada hasta que esté listo.';
comment on column public.waitlist.consent_version is
    'Versión del texto de consentimiento que aceptó la persona (p. ej. v1-2026-12).';

create index if not exists waitlist_created_at_idx on public.waitlist (created_at desc);

create table if not exists public.waitlist_admins (
    email text primary key check (email = lower(email))
);

comment on table public.waitlist_admins is
    'Correos que pueden ver la lista de espera desde la página /admin/. Se rellena a mano.';

-- Nadie entra directamente a las tablas desde la web: ni anon ni authenticated.
-- RLS activado y sin políticas = cerrado también si alguien añadiera permisos.
alter table public.waitlist        enable row level security;
alter table public.waitlist_admins enable row level security;
revoke all on table public.waitlist        from public, anon, authenticated;
revoke all on table public.waitlist_admins from public, anon, authenticated;


-- 2. Apuntarse -----------------------------------------------------------------
-- Devuelve "ok", "invalid" o "busy".
-- "ok" también si el correo ya estaba apuntado: nunca se revela quién está en la lista.

create or replace function public.join_waitlist(
    p_email       text,
    p_name        text    default null,
    p_province    text    default null,
    p_for_whom    text    default null,
    p_has_android text    default null,
    p_source      text    default null,
    p_consent     boolean default false,
    p_website     text    default null   -- campo trampa: las personas lo dejan vacío
)
returns text
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_email    text;
    v_name     text;
    v_province text;
    v_for      text;
    v_android  text;
    v_source   text;
    v_recent   integer;
begin
    -- Campo trampa relleno: es un robot. Decimos "ok" y no guardamos nada.
    if coalesce(btrim(p_website), '') <> '' then
        return 'ok';
    end if;

    -- Cortes rápidos antes de trabajar con textos enormes.
    if p_email is null or char_length(p_email) > 320
       or char_length(coalesce(p_name, '')) > 200
       or char_length(coalesce(p_province, '')) > 200
       or char_length(coalesce(p_source, '')) > 200
       or char_length(coalesce(p_for_whom, '')) > 40
       or char_length(coalesce(p_has_android, '')) > 40 then
        return 'invalid';
    end if;

    -- Hay que aceptar el aviso de privacidad.
    if p_consent is not true then
        return 'invalid';
    end if;

    -- Correo: sin espacios alrededor y en minúsculas.
    v_email := lower(regexp_replace(p_email, '^[[:space:]]+|[[:space:]]+$', '', 'g'));
    if char_length(v_email) > 254
       or v_email !~ '^[a-z0-9._%+''-]{1,64}@([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?\.)+[a-z]{2,63}$'
       or v_email ~ '\.\.'
       or v_email ~ '^\.'
       or v_email ~ '\.@' then
        return 'invalid';
    end if;

    -- Campos opcionales: espacios y caracteres raros fuera; vacío = sin dato.
    v_name     := nullif(btrim(regexp_replace(coalesce(p_name, ''),     '[[:space:][:cntrl:]]+', ' ', 'g')), '');
    v_province := nullif(btrim(regexp_replace(coalesce(p_province, ''), '[[:space:][:cntrl:]]+', ' ', 'g')), '');
    v_source   := nullif(btrim(regexp_replace(coalesce(p_source, ''),   '[[:space:][:cntrl:]]+', ' ', 'g')), '');
    v_for      := nullif(btrim(coalesce(p_for_whom, '')), '');
    v_android  := nullif(btrim(coalesce(p_has_android, '')), '');

    if char_length(coalesce(v_name, '')) > 80
       or char_length(coalesce(v_province, '')) > 60
       or char_length(coalesce(v_source, '')) > 60
       or (v_for is not null and v_for not in ('madre_padre', 'abuela_abuelo', 'otra_persona'))
       or (v_android is not null and v_android not in ('usa_el_suyo', 'quiere_uno_nuevo', 'no_lo_se')) then
        return 'invalid';
    end if;

    -- Freno contra avalanchas: una apuntada cada vez, y "busy" si en los
    -- últimos 10 minutos ya se han creado más de 60 filas.
    perform pg_advisory_xact_lock(482301);
    select count(*) into v_recent
      from public.waitlist w
     where w.created_at > now() - interval '10 minutes';
    if v_recent > 60 then
        return 'busy';
    end if;

    -- Una fila por correo. Si ya estaba, no se toca nada: así nadie puede
    -- cambiar los datos de otra persona escribiendo su correo.
    insert into public.waitlist
           (email, name, province, for_whom, has_android, source, consent_at, consent_version)
    values (v_email, v_name, v_province, v_for, v_android, coalesce(v_source, 'directo'), now(), 'v1-2026-12')
    on conflict (email) do nothing;

    return 'ok';
end;
$$;


-- 3. Administración ------------------------------------------------------------
-- Solo para usuarios con sesión cuyo correo esté en public.waitlist_admins y
-- que hayan confirmado ese correo (se mira la cuenta real, no solo el token).
-- A cualquier otro se le responde con un error 42501 y sin datos.

create or replace function public.waitlist_is_admin()
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
    select exists (
        select 1
          from auth.users u
          join public.waitlist_admins a on a.email = lower(u.email)
         where u.id = auth.uid()
           and u.email_confirmed_at is not null
           and a.email = lower(coalesce(auth.jwt() ->> 'email', ''))
    );
$$;

create or replace function public.waitlist_admin_list()
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
begin
    if not public.waitlist_is_admin() then
        raise exception 'Esta cuenta no tiene acceso' using errcode = '42501';
    end if;

    return coalesce((
        select jsonb_agg(jsonb_build_object(
                   'id',          w.id,
                   'created_at',  w.created_at,
                   'email',       w.email,
                   'name',        w.name,
                   'province',    w.province,
                   'for_whom',    w.for_whom,
                   'has_android', w.has_android,
                   'source',      w.source
               ) order by w.created_at desc, w.id)
          from public.waitlist w
    ), '[]'::jsonb);
end;
$$;

create or replace function public.waitlist_admin_delete(p_id uuid)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_count integer;
begin
    if not public.waitlist_is_admin() then
        raise exception 'Esta cuenta no tiene acceso' using errcode = '42501';
    end if;

    delete from public.waitlist w where w.id = p_id;
    get diagnostics v_count = row_count;
    return v_count > 0;
end;
$$;


-- 4. Permisos de las funciones -------------------------------------------------
-- Por defecto Supabase deja ejecutar todo a todos: lo cerramos y abrimos solo lo justo.

revoke all on function public.join_waitlist(text, text, text, text, text, text, boolean, text)
    from public, anon, authenticated;
revoke all on function public.waitlist_is_admin()         from public, anon, authenticated;
revoke all on function public.waitlist_admin_list()       from public, anon, authenticated;
revoke all on function public.waitlist_admin_delete(uuid) from public, anon, authenticated;

grant execute on function public.join_waitlist(text, text, text, text, text, text, boolean, text)
    to anon, authenticated;
grant execute on function public.waitlist_admin_list()       to authenticated;
grant execute on function public.waitlist_admin_delete(uuid) to authenticated;

-- Que la API vea los cambios ya mismo.
notify pgrst, 'reload schema';


-- 5. Tu correo de administrador ------------------------------------------------
-- Quita los dos guiones del principio, pon TU correo y ejecuta solo esa línea.
-- Debe ser el mismo correo con el que entrarás en /admin/.
--
-- insert into public.waitlist_admins (email) values (lower('tu-correo@ejemplo.com')) on conflict do nothing;
