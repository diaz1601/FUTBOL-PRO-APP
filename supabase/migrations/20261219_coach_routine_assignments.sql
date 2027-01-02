create table if not exists public.coach_routines (
  id uuid primary key default gen_random_uuid(),
  coach_id uuid not null references auth.users(id) on delete cascade,
  player_id uuid not null references auth.users(id) on delete cascade,
  title text not null check (length(trim(title)) between 1 and 120),
  instructions text not null check (length(trim(instructions)) between 1 and 12000),
  status text not null default 'assigned' check (status in ('assigned','completed')),
  created_at timestamptz not null default now(),
  completed_at timestamptz,
  check (coach_id <> player_id)
);
create index if not exists coach_routines_player_created_idx
  on public.coach_routines(player_id, created_at desc);
alter table public.coach_routines enable row level security;
revoke all on public.coach_routines from anon, public;
grant select, insert on public.coach_routines to authenticated;
grant update(status, completed_at) on public.coach_routines to authenticated;
drop policy if exists "Coach and player can read assigned routines" on public.coach_routines;
create policy "Coach and player can read assigned routines"
  on public.coach_routines for select to authenticated
  using ((select auth.uid()) = coach_id or (select auth.uid()) = player_id);
drop policy if exists "Coach can assign routines to linked players" on public.coach_routines;
create policy "Coach can assign routines to linked players"
  on public.coach_routines for insert to authenticated
  with check (
    (select auth.uid()) = coach_id
    and exists (
      select 1 from public.coach_player_links l
      where l.coach_id = (select auth.uid())
        and l.player_id = coach_routines.player_id
        and l.status = 'active'
    )
  );
drop policy if exists "Player can mark own assigned routine completed" on public.coach_routines;
create policy "Player can mark own assigned routine completed"
  on public.coach_routines for update to authenticated
  using ((select auth.uid()) = player_id)
  with check ((select auth.uid()) = player_id and status in ('assigned','completed'));
