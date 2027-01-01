-- Add indexes for foreign-key columns flagged by the Supabase performance advisor.
-- These indexes improve joins and parent-row delete/update checks without changing RLS.
create index if not exists coach_invites_coach_id_idx on public.coach_invites (coach_id);
create index if not exists coach_invites_used_by_idx on public.coach_invites (used_by);
create index if not exists coach_routines_coach_id_idx on public.coach_routines (coach_id);
create index if not exists progress_entries_user_id_idx on public.progress_entries (user_id);
create index if not exists progress_logs_user_id_idx on public.progress_logs (user_id);
create index if not exists training_sessions_user_id_idx on public.training_sessions (user_id);
create index if not exists video_analyses_user_id_idx on public.video_analyses (user_id);
