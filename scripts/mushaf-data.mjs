// Build one small response per sheet and per surah. No outbound requests or DB in the browser.
import { DatabaseSync } from "node:sqlite";
import { copyFileSync, mkdirSync, writeFileSync } from "node:fs";
import { join } from "node:path";
import assert from "node:assert/strict";
import { SURAH_META } from "./surahs.mjs";

const main = "android-native/app/src/main";
export function loadQuranText(dir) {
  const db = new DatabaseSync(join(main, "assets/quran.db"), { readOnly: true });
  const verses = db.prepare("SELECT surah, number_in_surah AS numberInSurah, text, juz, (SELECT min(w.page) FROM page_lines w WHERE w.surah=a.surah AND w.ayah=a.number_in_surah) AS page FROM ayahs a ORDER BY surah, number_in_surah").all();
  const words = db.prepare("SELECT * FROM page_lines ORDER BY page, line, surah, ayah, position").all();
  db.close();
  mkdirSync(dir, { recursive: true });
  const save = (file, data) => writeFileSync(join(dir, file + ".json"), JSON.stringify(data));
  const pages = Array.from({length:604}, (_, i) => ({
    page:i+1, rows:Array(i<2 ? 8 : 15).fill(null), surah:0, juz:0,
  }));
  const surahs = SURAH_META.map(({number, name}) => ({number,name,ayahs:[]}));
  assert.equal(verses.length,6236);
  for(const [i, verse] of verses.entries()) {
    const { surah, numberInSurah, text, page, juz } = verse;
    const chapter = surahs[surah-1];
    assert.equal(numberInSurah,chapter.ayahs.length+1);
    chapter.ayahs.push({number:i+1,numberInSurah,text:text.trim(),page,juz});
    pages[page-1].juz ||= juz;
  }
  const markers = new Set();
  let openings = 0;
  for (const [i,w] of words.entries()) {
    const p = pages[w.page-1];
    p.surah ||= w.surah;
    assert.ok(w.line >= 1 && w.line <= p.rows.length);
    const verse = surahs[w.surah-1].ayahs[w.ayah-1];
    assert.equal(verse.page, w.page);
    const row = p.rows[w.line-1] ??= { kind:w.position===0 ? "basmala":"line", text:"", surah:w.surah };
    if (w.position===0) {
      assert.ok(w.surah !== 1 && w.surah !== 9 && w.ayah===1 && !row.text);
      openings++;
    }
    row.text += (row.text ? " " : "") + w.word;
    const next = words[i+1];
    if (w.position && (next?.surah !== w.surah || next.ayah !== w.ayah)) {
      markers.add(verse.number);
      // KFGQPC Hafs includes verse signs contextualized with Arabic-Indic digits.
      row.text += " \u06dd" + String(w.ayah).replace(/\d/g,d => "٠١٢٣٤٥٦٧٨٩"[d]);
      if (next?.surah !== w.surah) row.last = true;
    }
  }
  assert.equal(markers.size,6236);
  assert.equal(openings,112);
  const headers = [];
  for(const p of pages) {
    assert.ok(p.surah && p.juz);
    for(const [i,row] of p.rows.entries()) {
      if(row) continue;
      const surah = p.rows[i+1]?.surah;
      assert.ok(surah && surahs[surah-1].ayahs[0].page === p.page, "Missing line on page "+p.page);
      p.rows[i] = {kind:"title",surah,text:surahs[surah-1].name};
      headers.push(surah);
    }
    save(p.page,p);
  }
  assert.deepEqual(headers,SURAH_META.map(s=>s.number));
  for (const s of surahs) {
    assert.equal(s.ayahs.length,SURAH_META[s.number-1].ayahs);
    save("surah-"+s.number,s.ayahs);
  }
  save("starts",surahs.map(s=>s.ayahs[0].page));
  copyFileSync("NOTICE",join(dir,"NOTICE.txt"));
  copyFileSync(join(main,"res/font/kfgqpc_hafs.ttf"),join(dir,"hafs.ttf"));
  copyFileSync(join(main,"assets/licenses/kfgqpc-hafs-EULA.txt"),join(dir,"license.txt"));
  console.log("Mushaf verified • 604 pages, 114 headers, 6236 verses, 112 opening basmalas");
  return {surahs};
}
