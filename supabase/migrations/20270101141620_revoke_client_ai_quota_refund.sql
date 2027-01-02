-- Only the trusted Edge Function may refund a reserved AI question.
-- The parameterless overload allowed any signed-in user to repeatedly
-- restore their own daily quota and bypass the ten-question limit.
revoke all on function public.release_player_ai_question() from public, anon, authenticated;
grant execute on function public.release_player_ai_question(uuid) to service_role;
