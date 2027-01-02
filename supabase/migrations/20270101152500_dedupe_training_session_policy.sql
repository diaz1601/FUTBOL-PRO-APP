-- Remove the duplicate permissive policy. The remaining policy has the
-- same authenticated user_id ownership predicate for all operations.
drop policy if exists "Users manage their own training sessions" on public.training_sessions;
