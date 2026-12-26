-- D6: get_public_questions كانت بترجّع **كل** أسئلة الكويز لكل زائر.
-- الجدول بيكبر، والرد بيكبر معاه، والعميل بيعرض ٥–١٠ أسئلة في الجولة.
--
-- الفايدة هنا هي سقف عدد الصفوف اللي بتتبعت (حجم الرد). الفرز بـrandom()
-- لسه بيمس الجدول كله، لأن random() volatile ومش بيستخدم أي index — يعني
-- زمن التنفيذ على السيرفر مش هو اللي بيتحسّن، واللي بيتحسّن هو اللي بيتنقل
-- على شبكة المستخدم.
--
-- ملاحظة: الدالة القديمة من غير وسيط بتتشال عمدًا، عشان محدش يقدر ينده
-- النسخة غير المحدودة ويلفّ على السقف.
drop function if exists public.get_public_questions();

-- create or replace (مش create) عشان تشغيل الملف مرتين ما يرميش "already exists"
create or replace function public.get_public_questions(limit_count integer default 200)
returns table (
  id uuid,
  category text,
  question_text text,
  option_a text,
  option_b text,
  option_c text,
  option_d text,
  points integer
)
language sql
stable
security definer
set search_path = public
as $fn$
  select q.id, q.category, q.question_text, q.option_a, q.option_b, q.option_c,
         q.option_d, q.points
  from public.questions q
  order by random()
  -- سقف صريح: مفيش قيمة تكبر الرد أكتر من ٥٠٠ صف، وأي قيمة غلط بترجع ٢٠٠.
  limit greatest(1, least(coalesce(limit_count, 200), 500));
$fn$;

revoke all on function public.get_public_questions(integer) from public;
grant execute on function public.get_public_questions(integer) to anon, authenticated;
