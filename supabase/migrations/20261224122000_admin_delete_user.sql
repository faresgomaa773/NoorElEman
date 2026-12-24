-- ============================================================================
-- S3: حذف المستخدم من اللوحة كان بيحذف صف البروفايل بس.
--
-- الحساب في auth.users كان بيفضل موجود: المستخدم يفضل يقدر يدخل، ويتعمل له
-- بروفايل جديد تلقائيًا من handle_new_user، فالحذف مش بيحذف حاجة فعليًا.
-- الحذف من auth.users محتاج صلاحية عالية مش متاحة للعميل، فبقى عن طريق دالة
-- SECURITY DEFINER بتفحص دور الأدمن الأول.
-- ============================================================================

create or replace function public.admin_delete_user(_user_id uuid)
returns void
language plpgsql
security definer
set search_path = public, auth
as $fn$
begin
  if not public.has_role(auth.uid(), 'admin'::public.app_role) then
    raise exception 'Access denied';
  end if;

  if _user_id = auth.uid() then
    raise exception 'cannot delete your own account';
  end if;

  -- البروفايل والأدوار والدورات بتروح بالـcascade من auth.users
  delete from auth.users where id = _user_id;
end;
$fn$;

revoke all on function public.admin_delete_user(uuid) from public;
revoke all on function public.admin_delete_user(uuid) from anon;
grant execute on function public.admin_delete_user(uuid) to authenticated;
