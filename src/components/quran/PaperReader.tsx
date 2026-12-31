import { useEffect, useLayoutEffect, useRef, useState } from "react";
import { ChevronLeft, ChevronRight, Moon, Sun, X, ZoomIn, ZoomOut } from "lucide-react";
import { useQuery } from "@tanstack/react-query";
import { SURAH_META } from "../../../scripts/surahs.mjs";
import { toArabicNumerals as digits } from "@/lib/quranAndQuizUtils";
import { sheetKey } from "@/lib/last-sheet";
import "./paper-reader.css";

type Row = { kind: "title" | "line" | "basmala"; text: string; surah: number; last?: boolean };
type Sheet = { page: number; surah: number; juz: number; rows: Row[] };

async function load<T>(file: string, signal: AbortSignal): Promise<T> {
  const res = await fetch("/mushaf/" + file + ".json", { signal });
  if (!res.ok) throw Error("Missing sheet");
  return res.json();
}

// Measure the shaped Arabic run as one unit. Add space between words only.
// Keep the printed line assignment even on a narrow screen or a late font load.
function PageText({ sheet }: { sheet: Sheet }) {
  const body = useRef<HTMLDivElement>(null);
  useLayoutEffect(() => {
    const box = body.current!;
    const lines = Array.from(box.querySelectorAll<HTMLElement>(".folio-verse > span"));
    let active = true;
    const fit = () => {
      if (!active || !box.clientWidth) return;
      const width = box.getBoundingClientRect().width - 1;
      for (const line of lines) {
        line.style.wordSpacing = "normal";
        line.style.transform = "";
      }
      const sizes = lines.map(line => line.getBoundingClientRect().width);
      lines.forEach((line,i) => {
        const spaces = (line.textContent?.match(/ /g) ?? []).length;
        const extra = width - sizes[i];
        if (extra < 0) line.style.transform = "scaleX(" + width / sizes[i] + ")";
        else if (spaces && !line.dataset.center) line.style.wordSpacing = extra / spaces + "px";
      });
    };
    fit();
    const observer = new ResizeObserver(fit);
    observer.observe(box);
    document.fonts?.load("24px Amiri","ب").then(fit, fit);
    return () => { active = false; observer.disconnect(); };
  }, [sheet]);
  return <div className="folio-rows" ref={body}>
    {sheet.rows.map((row,i) => row.kind === "title"
      ? <h2 key={i} className="folio-title"><i/>سُورَةُ {row.text}<i/></h2>
      : <div className="folio-verse" key={i}>
          <span data-center={row.last || row.kind === "basmala" || sheet.page < 3 ? "yes" : undefined}>{row.text}</span>
        </div>)}
  </div>;
}

interface ReaderProps {
  initialPage: number;
  surah?: number;
  onClose: () => void;
  night: boolean;
}
export function PaperReader({ initialPage, surah, onClose, night }: ReaderProps) {
  const dialog = useRef<HTMLDialogElement>(null);
  const touch = useRef<{ x:number; y:number } | null>(null);
  const swipeTime = useRef(0);
  const [page, setPage] = useState<number | null>(surah ? null : initialPage);
  const [dark, setDark] = useState(night);
  const [zoom, setZoom] = useState(false);
  const [focus, setFocus] = useState(false);
  const [badPage, setBadPage] = useState(false);
  const [jump, setJump] = useState(false);
  const [back, setBack] = useState(false);
  const sheet = useQuery({
    queryKey:["paper",page,page ? undefined : surah],
    queryFn:async ({signal}) => {
      const n = page ?? (await load<number[]>("starts",signal))[surah! - 1];
      const data = await load<Sheet>(String(n),signal);
      if (data.page !== n || data.rows?.length !== (n < 3 ? 8 : 15)) throw Error("Incomplete page");
      return data;
    },
    networkMode:"always", staleTime: Infinity, retry: 1,
  });
  const n = sheet.data?.page ?? page;
  const go = (next:number) => {
    if (!Number.isInteger(next) || next < 1 || next > 604) return;
    setBadPage(false);
    setBack(next < (n ?? 1));
    setJump(false);
    setPage(next);
  };
  useLayoutEffect(() => {
    const node = dialog.current!;
    node.showModal();
    return () => node.close();
  }, []);
  useEffect(() => {
    if (!sheet.data) return;
    try { localStorage.setItem(sheetKey, String(sheet.data.page)); } catch { /* optional */ }
  }, [sheet.data]);

  return <dialog className="paper-reader" aria-label="المصحف الشريف" lang="ar" dir="rtl"
    ref={dialog} data-dark={dark} data-zoom={zoom} data-focus={focus} data-back={back}
    onCancel={e => { e.preventDefault(); if (jump) setJump(false); else if (focus) setFocus(false); else onClose(); }}
    onKeyDown={e => {
      if (e.target instanceof HTMLInputElement || !n) return;
      if (e.key === "ArrowLeft") go(n+1);
      if (e.key === "ArrowRight") go(n-1);
    }}>
    {!focus && <div className="folio-toolbar">
      <button onClick={onClose} aria-label="إغلاق المصحف"><X/></button>
      <strong>المصحف الشريف</strong>
      <button aria-label={dark ? "الوضع النهاري" : "الوضع الليلي"} onClick={() => setDark(!dark)}>{dark?<Sun/>:<Moon/>}</button>
      <button aria-label={zoom ? "صفحة كاملة" : "تكبير الصفحة"} onClick={() => setZoom(!zoom)}>{zoom?<ZoomOut/>:<ZoomIn/>}</button>
    </div>}
    <div className="folio-stage" key={String(n)+zoom}
      onTouchStart={e => {
        const t = e.touches[0];
        swipeTime.current = 0;
        touch.current = !zoom && e.touches.length === 1 ? {x:t.clientX,y:t.clientY} : null;
      }}
      onTouchMove={e => { if (e.touches.length > 1) touch.current = null; }}
      onTouchCancel={() => {touch.current=null;}}
      onTouchEnd={e => {
        const start = touch.current;
        touch.current = null;
        if (!start || !n) return;
        const dx = e.changedTouches[0].clientX - start.x;
        const dy = e.changedTouches[0].clientY - start.y;
        if (Math.abs(dx)>44 && Math.abs(dx)>Math.abs(dy)*1.5) {
          swipeTime.current = Date.now();
          go(n + (dx<0 ? 1 : -1));
        }
      }}>
      {sheet.data ? <article className="folio-page" data-opening={sheet.data.page<=2}
        tabIndex={0} aria-label="اضغط لإخفاء الأدوات أو إظهارها"
        onKeyDown={e => { if (e.key === "Enter" || e.key === " ") { e.preventDefault(); setFocus(!focus); } }}
        onClick={() => {
          if (Date.now()-swipeTime.current>350 && !window.getSelection()?.toString()) { setJump(false); setFocus(!focus); }
          swipeTime.current = 0;
        }}>
        <header><span>سورة {SURAH_META[sheet.data.surah-1].name}</span><span>الجزء {digits(sheet.data.juz)}</span></header>
        <div className="folio-frame"><PageText sheet={sheet.data}/></div>
        <footer>{digits(sheet.data.page)}</footer>
      </article> : sheet.isError ? <div role="alert">تعذّر فتح الصفحة. <button onClick={() => sheet.refetch()}>إعادة المحاولة</button></div>
        : <span role="status">جاري فتح المصحف…</span>}
    </div>
    {jump && badPage && <p role="alert" className="folio-problem">اكتب رقمًا من ١ إلى ٦٠٤</p>}
    {focus ? <button className="folio-restore" onClick={() => setFocus(false)}>إظهار الأدوات</button>
      : <div className="folio-pager">
          <button disabled={!n || n===1} onClick={() => n && go(n-1)} aria-label="الصفحة السابقة"><ChevronRight/></button>
          {jump ? <form onSubmit={e => {
            e.preventDefault();
            const value = new FormData(e.currentTarget).get("number")!.toString().replace(/[٠-٩]/g, d=>String("٠١٢٣٤٥٦٧٨٩".indexOf(d)));
            if (+value < 1 || +value > 604) setBadPage(true);
            else go(Number(value));
          }}>
            <input aria-label="رقم الصفحة من ١ إلى ٦٠٤" name="number" autoFocus required maxLength={3}
              inputMode="numeric" pattern="[0-9٠-٩]{1,3}" placeholder="١ – ٦٠٤" />
            <button>اذهب</button>
          </form> :
          <button className="folio-number" onClick={() => {setBadPage(false); setJump(true);}} aria-live="polite">
            صفحة {n ? digits(n) : "…"} من ٦٠٤
          </button>}
          <button disabled={!n || n===604} onClick={() => n && go(n+1)} aria-label="الصفحة التالية"><ChevronLeft/></button>
        </div>}
  </dialog>;
}
