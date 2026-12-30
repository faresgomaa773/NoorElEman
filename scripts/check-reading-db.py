"""Offline integrity and cross-table checks for the immutable Android asset."""
from pathlib import Path
import sqlite3

asset = Path(__file__).resolve().parents[1] / 'android-native/app/src/main/assets/quran.db'
db = sqlite3.connect(asset.as_uri()+'?mode=ro', uri=True)
checks = [
    ('integrity', 'pragma integrity_check', [('ok',)]),
    ('foreign keys', 'pragma foreign_key_check', []),
    ('surahs', 'select count(*), min(number), max(number), sum(ayah_count) from surahs', [(114,1,114,6236)]),
    ('coverage', 'select count(*), count(distinct page), min(page), max(page), count(distinct juz), min(juz), max(juz) from ayahs', [(6236,604,1,604,30,1,30)]),
    ('sequence', '''select s.number from surahs s left join ayahs a on s.number=a.surah
        group by s.number having min(a.number_in_surah)<>1 or max(a.number_in_surah)<>s.ayah_count
        or count(distinct a.number_in_surah)<>s.ayah_count''', []),
    ('juz totals', 'select number from juz where ayah_count<>(select count(*) from ayahs where juz=juz.number)', []),
    ('juz starts', '''select number from juz where not exists
        (select 1 from ayahs a where a.surah=start_surah and a.number_in_surah=start_ayah and a.juz=juz.number)''', []),
    ('layout', 'select count(distinct page), min(page), max(page) from page_lines', [(604,1,604)]),
    ('text', "select count(*) from ayahs where coalesce(trim(text),'')=''", [(0,)]),
]
for label, query, expected in checks:
    result = db.execute(query).fetchall()
    if result != expected:
        raise SystemExit(f'{label} failed: {result[:4]}')
    print(label, 'OK')
db.close()
