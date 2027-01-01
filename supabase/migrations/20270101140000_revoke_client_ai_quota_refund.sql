-- Only the trusted Edge Function may refund a reserved AI question.
-- The no-argument overload derives auth.uid(), but exposing it lets clients
-- repeatedly refund their own daily quota outside the server's failure flow.
revoke execute on function public.release_player_ai_question() from public, anon, authenticated;
