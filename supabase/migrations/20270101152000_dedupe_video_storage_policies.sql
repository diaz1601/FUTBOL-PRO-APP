-- Remove duplicate ownership policies while retaining the equivalent
-- "Players ..." policies already protecting these resources.
drop policy if exists "Users manage their own video analyses" on public.video_analyses;
drop policy if exists "Users delete own football videos" on storage.objects;
drop policy if exists "Users read own football videos" on storage.objects;
drop policy if exists "Users upload own football videos" on storage.objects;
