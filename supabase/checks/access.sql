-- Run as project owner in staging and production. Metadata only, no user rows.
begin read only;
with expected(name) as (values ('profiles'),('user_roles'),('quiz_attempts'),('questions'),('duas'),('azkar'))
select name, c.oid is not null as present, c.relrowsecurity as rls_enabled,
  (select count(*) from pg_policy p where p.polrelid=c.oid) as policy_count
from expected left join pg_class c on c.oid = to_regclass('public.'||name);

select p.oid::regprocedure as routine, p.prosecdef as elevated, p.proconfig as settings,
  has_function_privilege('anon', p.oid,'execute') as anonymous,
  has_function_privilege('authenticated', p.oid,'execute') as signed_in
from pg_proc p where p.pronamespace='public'::regnamespace
and (p.prosecdef or p.prorettype='trigger'::regtype) order by 1;

select grantee,table_name,privilege_type from information_schema.role_table_grants
where table_schema='public' and grantee in ('anon','authenticated','PUBLIC')
order by table_name,grantee,privilege_type;
rollback;
