import { useEffect, useMemo, useState, type FormEvent } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { Layout } from "@/components/Layout";
import { SEO } from "@/components/SEO";
import { Button } from "@/components/ui/button";
import { DEFAULT_AZKAR, DEFAULT_DUAS } from "@/data/islamicData";
import { DEFAULT_HADITHS } from "@/data/hadithData";
import { normalizeSearch, searchSection, type SearchResult } from "@/lib/unified-search";
import { SURAH_META } from "../../scripts/surahs.mjs";

const surahs = SURAH_META.map((surah) => ({ id: `surah-${surah.number}`, title: `سورة ${surah.name}`,
  text: surah.englishName, href: `/quran/${surah.slug}` }));
const groups: { name: string; items: SearchResult[] }[] = [
  { name: "الأذكار", items: DEFAULT_AZKAR.map((item) => ({ id: item.id,
    title: item.category === "morning" ? "أذكار الصباح" : "أذكار المساء", text: item.text,
    href: `/${item.category}#content-${item.id}` })) },
  { name: "الأدعية", items: DEFAULT_DUAS.map((item) => ({ id: item.id, title: item.title,
    text: item.text, href: `/duas#content-${item.id}` })) },
  { name: "الأحاديث المختارة", items: DEFAULT_HADITHS.map((item) => ({ id: item.id, title: item.title,
    text: item.text, href: `/hadith#content-${item.id}` })) },
  { name: "أسماء السور", items: surahs },
];

type VerseState = { query: string; status: "ready" | "error"; items: SearchResult[] };

function ResultList({ items }: { items: SearchResult[] }) {
  return <ul className="grid gap-3">{items.map((item) => (
    <li key={item.id} className="rounded-xl border bg-card">
      <Link className="block rounded-xl px-4 py-3 hover:bg-muted focus-visible:outline focus-visible:outline-primary" to={item.href}>
        <span className="block font-semibold text-primary">{item.title}</span>
        <span className="line-clamp-3 text-sm leading-loose text-foreground">{item.text}</span>
      </Link>
    </li>
  ))}</ul>;
}

export default function SearchPage() {
  const [params, setParams] = useSearchParams();
  const query = (params.get("q") ?? "").trim().slice(0, 100);
  const [input, setInput] = useState(query);
  const [retry, setRetry] = useState(0);
  const [verses, setVerses] = useState<VerseState | null>(null);
  const valid = normalizeSearch(query).length >= 2;
  const searchVerses = valid && /\p{Script=Arabic}/u.test(normalizeSearch(query));
  const current = verses?.query === query ? verses : null;
  const results = useMemo(() => valid ? groups.map((group) => ({ ...group, items: searchSection(group.items, query) })) : [], [query, valid]);
  useEffect(() => setInput(query), [query]);

  useEffect(() => {
    if (!searchVerses) return;
    if (!navigator.onLine) {
      setVerses({ query, status: "error", items: [] });
      return;
    }
    const abort = new AbortController();
    const timeout = window.setTimeout(() => {
      abort.abort();
      setVerses({ query, status: "error", items: [] });
    }, 8000);
    const endpoint = `https://api.alquran.cloud/v1/search/${encodeURIComponent(normalizeSearch(query))}/all/quran-simple`;
    async function load() {
      try {
        const response = await fetch(endpoint, { signal: abort.signal });
        const payload = await response.json();
        if (abort.signal.aborted) return;
        if (response.status === 404 && payload?.code === 404) {
          setVerses({ query, status: "ready", items: [] });
          return;
        }
        if (!response.ok || !Array.isArray(payload?.data?.matches)) throw new Error("Search failed");
        const items: SearchResult[] = [];
        for (const match of payload.data.matches.slice(0, 6)) {
          const surah = SURAH_META.find((item) => item.number === match?.surah?.number);
          const ayah = match?.numberInSurah;
          if (!surah || !Number.isInteger(ayah) || ayah < 1 || ayah > surah.ayahs || typeof match.text !== "string") continue;
          items.push({ id: `${surah.number}:${ayah}`, title: `سورة ${surah.name}، الآية ${ayah}`,
            text: match.text, href: `/quran/${surah.slug}#quran-ayah-${ayah}` });
        }
        setVerses({ query, status: "ready", items });
      } catch {
        if (!abort.signal.aborted) setVerses({ query, status: "error", items: [] });
      } finally {
        window.clearTimeout(timeout);
      }
    }
    void load();
    return () => { window.clearTimeout(timeout); abort.abort(); };
  }, [query, retry, searchVerses]);

  function submit(event: FormEvent) {
    event.preventDefault();
    const next = input.trim();
    if (normalizeSearch(next).length < 2) return;
    setVerses(null);
    if (next === query) setRetry((value) => value + 1);
    else setParams({ q: next });
  }

  return <Layout>
    <SEO title="البحث | نور الإيمان" description="ابحث في الأذكار والأدعية والأحاديث المختارة والقرآن." noindex />
    <div className="container max-w-3xl space-y-6 py-10" dir="rtl">
      <h1 className="font-display text-3xl font-bold">البحث في نور الإيمان</h1>
      <form role="search" onSubmit={submit} className="space-y-2">
        <label htmlFor="site-search" className="block text-sm font-medium">كلمات البحث</label>
        <div className="flex gap-2">
          <input id="site-search" type="search" value={input} minLength={2} maxLength={100} required
            onChange={(event) => setInput(event.target.value)} className="h-11 min-w-0 flex-1 rounded-xl border bg-card px-3" />
          <Button type="submit" className="h-11">ابحث</Button>
        </div>
        <p className="text-xs leading-relaxed text-muted-foreground">البحث المحلي يشمل الأذكار والأدعية والأحاديث المختارة وأسماء السور. للبحث في نص الآيات، تُرسل عبارة البحث إلى خدمة AlQuran Cloud.</p>
      </form>
      {valid && results.filter(({ items }) => items.length).map(({ name, items }) => <section key={name} className="space-y-3">
        <h2 className="text-lg font-bold">{name}</h2><ResultList items={items} />
      </section>)}
      {valid && !results.some(({ items }) => items.length) && <p role="status">مفيش نتائج في المحتوى المحلي.</p>}
      {searchVerses && <section aria-labelledby="verse-results" className="space-y-3">
        <h2 id="verse-results" className="text-lg font-bold">آيات القرآن</h2>
        {!current ? <p role="status">جارٍ البحث في الآيات…</p> : current.status === "error" ? <div>
          <p role="status">تعذّر البحث في الآيات. النتائج المحلية لسه متاحة.</p>
          <Button variant="outline" onClick={() => { setVerses(null); setRetry((value) => value + 1); }}>جرّب تاني</Button>
        </div> : current.items.length ? <ResultList items={current.items} /> : <p role="status">مفيش آيات مطابقة لعبارة البحث.</p>}
      </section>}
    </div>
  </Layout>;
}
