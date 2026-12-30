// Disposable Postgres only. No network connection, credentials or real users.
import { PGlite } from "@electric-sql/pglite";
import { readdirSync, readFileSync } from "node:fs";
import assert from "node:assert/strict";

const db = new PGlite();
const dir = "supabase/migrations/";
const migrations = readdirSync(dir).filter(f => f.endsWith(".sql")).sort();
const scalar = async sql => Object.values((await db.query(sql)).rows[0])[0];

try {
  await db.exec(`
    create role anon;
    create role authenticated;
    create role service_role;
    create schema auth;
    create table auth.users(id uuid primary key, email text, raw_user_meta_data jsonb, created_at timestamptz default now());
    create function auth.uid() returns uuid language sql stable as $$
      select nullif(current_setting('request.jwt.claim.sub', true),'')::uuid
    $$;
    grant usage on schema auth to authenticated, anon;
  `);
  for (const file of migrations) await db.exec(readFileSync(dir + file, "utf8"));
  const checks = await db.exec(readFileSync("supabase/checks/access.sql", "utf8"));
  const tables = checks.flatMap(result => result.rows).filter(row => "rls_enabled" in row);
  assert.equal(tables.length, 6);
  for (const row of tables) assert.ok(row.present && row.rls_enabled && row.policy_count > 0, row.name);
  const routines = checks.flatMap(result => result.rows).filter(row => "routine" in row);
  assert.deepEqual(routines.filter(r => r.anonymous).map(r => r.routine), ["get_public_questions(integer)"]);

  await db.exec(`
    insert into auth.users(id,email) values ('00000000-0000-0000-0000-000000000001','test@example.invalid');
    insert into public.questions(id,question_text,option_a,option_b,option_c,option_d,correct_answer,points)
    values ('00000000-0000-0000-0000-000000000002','sample','a','b','c','d','a',10);
  `);
  assert.equal(await scalar("select count(*) from public.profiles"), 1);
  await db.exec("set role anon");
  assert.equal(await scalar("select count(*) from public.get_public_questions(1)"), 1);
  await db.exec("reset role; set role authenticated; set request.jwt.claim.sub='00000000-0000-0000-0000-000000000001'");
  assert.equal(await scalar("select public.has_role(auth.uid(),'admin')"), false);
  for (const [answer, points] of [["b", 0], ["a", 10], ["a", 0]]) {
    const { rows } = await db.query("select * from public.submit_quiz_answer('00000000-0000-0000-0000-000000000002',$1)", [answer]);
    assert.equal(rows[0].points_earned, points);
  }
  await db.exec("reset role");
  assert.equal(await scalar("select total_points from public.profiles"), 10);
  console.log(`${migrations.length} migrations, RLS metadata, RPC grants and quiz scoring OK`);
} finally {
  await db.close();
}
