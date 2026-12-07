-- Read-only verification to run after schema.sql with the private server login.
-- Expected: four tables, RLS=true, browser_direct_access=false.
select current_user as connected_role, session_user as login_role,
       r.rolsuper, r.rolbypassrls
from pg_roles r where r.rolname=current_user;

select c.relname as table_name, c.relrowsecurity as rls_enabled,
       c.relforcerowsecurity as forced_rls, pg_get_userbyid(c.relowner) as owner,
       coalesce(has_table_privilege(to_regrole('anon')::oid,c.oid,
         'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER'),false)
       or coalesce(has_table_privilege(to_regrole('authenticated')::oid,c.oid,
         'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER'),false)
       as browser_direct_access
from pg_class c join pg_namespace n on n.oid=c.relnamespace
where n.nspname='public' and c.relkind='r'
  and c.relname in ('campus_meta','students','courses','enrollments')
order by c.relname;

select schemaname, tablename, policyname, roles, cmd
from pg_policies
where schemaname='public'
  and tablename in ('campus_meta','students','courses','enrollments');
