-- No row edits. All application tables, types and auth helper references in these
-- routines are schema qualified. Only builtins need implicit name resolution.
alter function public.admin_delete_user(uuid) set search_path = pg_catalog, pg_temp;
alter function public.admin_get_profiles() set search_path = pg_catalog, pg_temp;
alter function public.admin_get_questions() set search_path = pg_catalog, pg_temp;
alter function public.get_public_questions(integer) set search_path = pg_catalog, pg_temp;
alter function public.submit_quiz_answer(uuid, text) set search_path = pg_catalog, pg_temp;
alter function public.has_role(uuid, public.app_role) set search_path = pg_catalog, pg_temp;
alter function public.handle_new_user() set search_path = pg_catalog, pg_temp;
alter function public.update_updated_at_column() set search_path = pg_catalog, pg_temp;
alter function public.prevent_points_self_update() set search_path = pg_catalog, pg_temp;

-- Trigger entry points are not client RPCs. Keep application RPC grants intact.
revoke execute on function public.handle_new_user() from public, anon, authenticated;
revoke execute on function public.prevent_points_self_update() from public, anon, authenticated;
revoke execute on function public.update_updated_at_column() from public, anon, authenticated;

-- The original bootstrap included these helpers, but a rebuilt project may omit them.
do $scope$
begin
  if to_regprocedure('public.validate_quiz_attempt()') is not null then
    alter function public.validate_quiz_attempt() set search_path = pg_catalog, pg_temp;
    revoke execute on function public.validate_quiz_attempt() from public, anon, authenticated;
  end if;
  if to_regprocedure('public.update_user_points()') is not null then
    alter function public.update_user_points() set search_path = pg_catalog, pg_temp;
    revoke execute on function public.update_user_points() from public, anon, authenticated;
  end if;
end;
$scope$;
