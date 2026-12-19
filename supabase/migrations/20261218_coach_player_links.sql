-- FUTBOL PRO: secure coach/player invitations
create schema if not exists app_private;
revoke all on schema app_private from public, anon;
grant usage on schema app_private to authenticated;

create table if not exists public.coach_invites (
  id uuid primary key default gen_random_uuid(),
  coach_id uuid not null references auth.users(id) on delete cascade,
  code text not null unique,
  expires_at timestamptz not null default (now() + interval '7 days'),
  used_by uuid references auth.users(id) on delete set null,
  used_at timestamptz,
  created_at timestamptz not null default now()
);
create table if not exists public.coach_player_links (
  id uuid primary key default gen_random_uuid(),
  coach_id uuid not null references auth.users(id) on delete cascade,
  player_id uuid not null references auth.users(id) on delete cascade,
  status text not null default 'active' check (status in ('active','revoked')),
  created_at timestamptz not null default now(),
  unique (coach_id, player_id),
  check (coach_id <> player_id)
);
create unique index if not exists one_active_coach_per_player
  on public.coach_player_links(player_id) where status = 'active';
alter table public.coach_invites enable row level security;
alter table public.coach_player_links enable row level security;
revoke all on public.coach_invites from anon, authenticated, public;
revoke all on public.coach_player_links from anon, authenticated, public;

-- Privileged implementation is kept in a non-exposed schema.
create or replace function app_private.create_coach_invite_internal()
returns text language plpgsql security definer set search_path = ''
as $$
declare new_code text;
begin
  if auth.uid() is null then raise exception 'Debes iniciar sesión.'; end if;
  new_code := upper(substr(encode(gen_random_bytes(8), 'hex'), 1, 8));
  insert into public.coach_invites(coach_id, code) values (auth.uid(), new_code);
  return new_code;
end;
$$;

create or replace function app_private.accept_coach_invite_internal(invite_code text)
returns text language plpgsql security definer set search_path = ''
as $$
declare invitation public.coach_invites%rowtype;
begin
  if auth.uid() is null then raise exception 'Debes iniciar sesión.'; end if;
  select * into invitation from public.coach_invites
  where code = upper(trim(invite_code)) and used_at is null and expires_at > now()
  for update;
  if not found then raise exception 'El código no existe, expiró o ya fue utilizado.'; end if;
  if invitation.coach_id = auth.uid() then raise exception 'No puedes vincularte contigo mismo.'; end if;
  if exists (select 1 from public.coach_player_links where player_id = auth.uid() and status = 'active') then
    raise exception 'Esta cuenta ya tiene un entrenador vinculado.';
  end if;
  insert into public.coach_player_links(coach_id, player_id, status) values (invitation.coach_id, auth.uid(), 'active');
  update public.coach_invites set used_by = auth.uid(), used_at = now() where id = invitation.id;
  return 'Entrenador vinculado correctamente.';
end;
$$;

create or replace function app_private.get_coach_players_internal()
returns table(user_id uuid, display_name text, linked_at timestamptz)
language sql security definer set search_path = ''
as $$
  select u.id,
         coalesce(p.display_name, u.raw_user_meta_data->>'display_name', 'Jugador')::text,
         l.created_at
  from public.coach_player_links l
  join auth.users u on u.id = l.player_id
  left join public.profiles p on p.id = l.player_id
  where l.coach_id = auth.uid() and l.status = 'active'
  order by l.created_at desc;
$$;

revoke all on function app_private.create_coach_invite_internal() from public, anon;
revoke all on function app_private.accept_coach_invite_internal(text) from public, anon;
revoke all on function app_private.get_coach_players_internal() from public, anon;
grant execute on function app_private.create_coach_invite_internal() to authenticated;
grant execute on function app_private.accept_coach_invite_internal(text) to authenticated;
grant execute on function app_private.get_coach_players_internal() to authenticated;

-- Public RPC entry points run as invoker and only delegate to the guarded helpers.
create or replace function public.create_coach_invite()
returns text language sql security invoker set search_path = ''
as $$ select app_private.create_coach_invite_internal(); $$;
create or replace function public.accept_coach_invite(invite_code text)
returns text language sql security invoker set search_path = ''
as $$ select app_private.accept_coach_invite_internal(invite_code); $$;
create or replace function public.get_coach_players()
returns table(user_id uuid, display_name text, linked_at timestamptz)
language sql security invoker set search_path = ''
as $$ select * from app_private.get_coach_players_internal(); $$;
revoke all on function public.create_coach_invite() from public, anon;
revoke all on function public.accept_coach_invite(text) from public, anon;
revoke all on function public.get_coach_players() from public, anon;
grant execute on function public.create_coach_invite() to authenticated;
grant execute on function public.accept_coach_invite(text) to authenticated;
grant execute on function public.get_coach_players() to authenticated;
