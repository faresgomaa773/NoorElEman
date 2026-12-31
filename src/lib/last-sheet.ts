export const sheetKey = "noor.last-mushaf-sheet";
export function savedPage() {
  try {
    const n = Number(localStorage.getItem(sheetKey));
    if (Number.isInteger(n) && n >= 1 && n <= 604) return n;
  } catch { /* storage may be disabled */ }
  return 1;
}
