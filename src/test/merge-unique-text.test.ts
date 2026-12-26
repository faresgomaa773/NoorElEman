import { describe, expect, it } from "vitest";
import { mergeUniqueAzkar, mergeUniqueDuas } from "@/lib/quranAndQuizUtils";

/**
 * التكرار بيتحدد بالنص **كامل**، مش بأول ٢٥ حرف.
 *
 * قبل كده `mergeUniqueAzkar`/`mergeUniqueDuas` كانوا بيشيلوا أي عنصر أول
 * ٢٥ حرف من نصه زي عنصر تاني — يعني أذكار وأدعية مختلفة ببداية مشتركة
 * (وده شائع جدًا في الأذكار) كانت بتختفي من غير أي رسالة.
 */

type Zikr = {
  id: string;
  text: string;
  repeat_count: number;
  virtue: string | null;
  source: string | null;
};

type Dua = {
  id: string;
  title: string;
  text: string;
  category: string;
  source: string | null;
};

const zikr = (id: string, text: string): Zikr => ({
  id,
  text,
  repeat_count: 1,
  virtue: null,
  source: null,
});

const dua = (id: string, title: string, text: string): Dua => ({
  id,
  title,
  text,
  category: "أدعية نبوية",
  source: null,
});

describe("mergeUniqueAzkar — مفيش ذكر بيتشال بسبب بداية مشتركة", () => {
  it("ذكرين بنفس أول ٢٥ حرف ونص مختلف: الاتنين بيفضلوا", () => {
    const a = zikr("a", "اللهم إني أسألك من فضلك ورحمتك فإنه لا يملكها إلا أنت");
    const b = zikr("b", "اللهم إني أسألك من فضلك ورحمتك التي وسعت كل شيء");
    const merged = mergeUniqueAzkar([a], [b]);
    expect(merged.map((z) => z.id)).toEqual(["a", "b"]);
  });

  it("ذكرين بنفس البداية الطويلة (٤٠ حرف) ونص مختلف: الاتنين بيفضلوا", () => {
    const shared = "سبحان الله وبحمده سبحان الله العظيم ";
    const a = zikr("a", `${shared}عدد خلقه`);
    const b = zikr("b", `${shared}رضا نفسه`);
    expect(mergeUniqueAzkar([a], [b]).map((z) => z.id)).toEqual(["a", "b"]);
  });

  it("نفس النص بالحرف بيتشال مرة واحدة", () => {
    const a = zikr("a", "لا إله إلا الله وحده لا شريك له");
    const b = zikr("b", "لا إله إلا الله وحده لا شريك له");
    expect(mergeUniqueAzkar([a], [b]).map((z) => z.id)).toEqual(["a"]);
  });

  it("نفس النص باختلاف تشكيل بيتشال مرة واحدة", () => {
    const a = zikr("a", "لا إله إلا الله وحده لا شريك له");
    const b = zikr("b", "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ");
    expect(mergeUniqueAzkar([a], [b]).map((z) => z.id)).toEqual(["a"]);
  });

  it("نفس النص ببسم الله في الأول بيتشال مرة واحدة", () => {
    const a = zikr("a", "اللهم صل وسلم على نبينا محمد");
    const b = zikr("b", "بسم الله الرحمن الرحيم اللهم صل وسلم على نبينا محمد");
    expect(mergeUniqueAzkar([a], [b]).map((z) => z.id)).toEqual(["a"]);
  });

  it("نفس الـid بيتشال حتى لو النص مختلف", () => {
    const a = zikr("same", "اللهم اغفر لي");
    const b = zikr("same", "اللهم ارحمني");
    expect(mergeUniqueAzkar([a], [b]).map((z) => z.id)).toEqual(["same"]);
  });

  it("نص فاضي أو عنصر مش سليم بيتشال", () => {
    const merged = mergeUniqueAzkar<Zikr>([zikr("a", "   "), zikr("b", "ذكر")], []);
    expect(merged.map((z) => z.id)).toEqual(["b"]);
  });
});

describe("mergeUniqueDuas — مفيش دعاء بيتشال بسبب بداية أو عنوان مشترك", () => {
  it("دعاءين بعنوان واحد ونصين مختلفين: الاتنين بيفضلوا", () => {
    const a = dua("a", "دعاء الاستخارة", "اللهم إني أستخيرك بعلمك وأستقدرك بقدرتك");
    const b = dua("b", "دعاء الاستخارة", "اللهم اهدني في أمري هذا لما تحبه وترضاه");
    expect(mergeUniqueDuas([a], [b]).map((d) => d.id)).toEqual(["a", "b"]);
  });

  it("دعاءين بنفس أول ٢٥ حرف ونص مختلف: الاتنين بيفضلوا", () => {
    const a = dua("a", "دعاء الرزق", "اللهم إني أسألك علما نافعا ورزقا طيبا");
    const b = dua("b", "دعاء العلم", "اللهم إني أسألك علما نافعا وعملا متقبلا");
    expect(mergeUniqueDuas([a], [b]).map((d) => d.id)).toEqual(["a", "b"]);
  });

  it("نفس النص بيتشال مرة واحدة", () => {
    const a = dua("a", "دعاء", "ربنا آتنا في الدنيا حسنة وفي الآخرة حسنة");
    const b = dua("b", "دعاء تاني", "ربنا آتنا في الدنيا حسنة وفي الآخرة حسنة");
    expect(mergeUniqueDuas([a], [b]).map((d) => d.id)).toEqual(["a"]);
  });

  it("التصنيف بيتوحّد للاسم المعتمد", () => {
    const merged = mergeUniqueDuas<Dua>([], [dua("a", "دعاء", "رب اغفر لي")]);
    expect(merged[0].category).toBe("أدعية نبوية");
  });
});
