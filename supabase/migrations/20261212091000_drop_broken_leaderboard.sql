-- The leaderboard view has been returning nothing since profiles was locked
-- down to its owner: it was recreated WITH (security_invoker = true) and the
-- profiles policy now only allows auth.uid() = id, so the view is filtered to
-- the caller's own row and can never list anyone else.
--
-- Nothing in the app reads it (the only reference is the generated type), so it
-- is dropped here instead of being replaced by a public endpoint that would
-- expose every visitor's display name. If a leaderboard is wanted later, it
-- should be a deliberate decision: a SECURITY DEFINER function returning a
-- nickname and points only, with opt-in, and its own migration.
--
-- Run once, in the Supabase SQL editor or with `supabase db push`.

DROP VIEW IF EXISTS public.leaderboard;
