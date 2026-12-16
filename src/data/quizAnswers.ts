/**
 * The quiz answer key: which option is correct, and the explanation that is
 * shown after a player answers.
 *
 * This file is server-side content. It is imported only by the seed scripts
 * (`scripts/export-content-sql.mjs`, `scripts/generate-question-seed.mjs`) and
 * by tests. Importing it from anything that ships to the browser would put the
 * whole key back into the published bundle, which is exactly what it exists to
 * prevent — `src/test/quiz-answer-key.test.ts` fails if that happens.
 *
 * The database is the runtime source of truth for answers: `submit_quiz_answer`
 * looks them up in `public.questions` and returns the result for the question
 * the player just answered.
 */
export interface QuizAnswer {
  correct_answer: "a" | "b" | "c" | "d";
  explanation: string;
}

export const QUIZ_ANSWERS: Record<string, QuizAnswer> = {
  "1ffd0962-6ae2-58fa-94fb-9e4f273b0808": {
    correct_answer: "a",
    explanation: "آية الكرسي في سورة البقرة (آية 255) هي أعظم آية في كتاب الله كما ثبت في صحيح مسلم.",
  },
  "1ea42f9a-72c3-539e-9794-5a4ad0da0afd": {
    correct_answer: "b",
    explanation: "قال النبي ﷺ عن سورة الإخلاص (قل هو الله أحد): «والذي نفسي بيده إنها لتعدل ثلث القرآن» رواه البخاري.",
  },
  "6eaa3b3c-73ab-5063-9ac5-2305cbe46191": {
    correct_answer: "b",
    explanation: "سورة التوبة (براءة) هي السورة الوحيدة التي لم تبدأ بـ (بسم الله الرحمن الرحيم).",
  },
  "65df58b2-a7a5-5a64-a71c-b73fc851bed1": {
    correct_answer: "b",
    explanation: "وقعت غزوة بدر الكبرى في السابع عشر من شهر رمضان في السنة الثانية للهجرة.",
  },
  "fd433d35-27fa-5c53-965a-8bcd5b85bf93": {
    correct_answer: "c",
    explanation: "أبو بكر الصديق رضي الله عنه هو رفيق النبي ﷺ في الهجرة وفي غار ثور كما ذكر الله في سورة التوبة: ﴿إِذْ هُمَا فِي الْغَارِ﴾.",
  },
  "4638d66f-be8f-517e-9697-16bfc0900ddb": {
    correct_answer: "a",
    explanation: "يكبّر المصلي في الركعة الأولى من صلاة العيد سبع تكبيرات وفي الثانية خمس تكبيرات سوى تكبيرة الانتقال.",
  },
  "f3decd79-d6f7-542d-8b50-8395bf6b013f": {
    correct_answer: "b",
    explanation: "قال النبي ﷺ: «إن لكل أمة أميناً، وإن أميننا أيتها الأمة أبو عبيدة بن الجراح» متفق عليه.",
  },
  "3aea14ae-8898-5f83-90ef-006aad694927": {
    correct_answer: "b",
    explanation: "سورة النمل بدأت بالبسملة، ووردت فيها البسملة مرة ثانية في قوله تعالى: ﴿إِنَّهُ مِن سُلَيْمَانَ وَإِنَّهُ بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ﴾.",
  },
  "c7a5c7ae-6812-5a97-a98d-705ad08977f3": {
    correct_answer: "c",
    explanation: "ثبت في الصحيحين عن النبي ﷺ أن الصلاة الوسطى هي صلاة العصر.",
  },
  "64fdb3e3-ed7b-5eb1-84e8-500926519614": {
    correct_answer: "a",
    explanation: "ذُكر اسم الصحابي زيد بن حارثة رضي الله عنه في سورة الأحزاب آية 37: ﴿فَلَمَّا قَضَىٰ زَيْدٌ مِّنْهَا وَطَرًا﴾.",
  },
  "8c8c968e-4122-5084-9a10-26c8790fd283": {
    correct_answer: "b",
    explanation: "أطول آية في القرآن الكريم هي آية الدَّين (رقم 282) في سورة البقرة، وتسمى آية المداينة.",
  },
  "d523a4b1-0f52-5988-bd75-8df7c5d58c61": {
    correct_answer: "a",
    explanation: "اشتُهرت سورة يس عند العلماء بلقب «قلب القرآن» لما اشتملت عليه من دلائل التوحيد والبعث والنشور.",
  },
  "f9b763dc-595e-5d8f-8059-94d1bfcb4eda": {
    correct_answer: "b",
    explanation: "قال النبي ﷺ: «إن سورةً من القرآن ثلاثون آية شفعت لرجل حتى غُفر له، وهي سورة تبارك الذي بيده الملك».",
  },
  "ff95072f-a2ed-5dd3-b935-3aca9eeddf45": {
    correct_answer: "a",
    explanation: "مجموع سور القرآن الكريم 114 سورة، تبدأ بسورة الفاتحة وتختتم بسورة الناس.",
  },
  "79ccdf08-6549-5ac3-947c-2a19b754df08": {
    correct_answer: "b",
    explanation: "خُتمت سورة الأعلى بقوله تعالى: ﴿صُحُفِ إِبْرَاهِيمَ وَمُوسَىٰ﴾ عليهم السلام.",
  },
  "a48e1acc-f46e-5db1-91e0-6d4e0d3fd865": {
    correct_answer: "b",
    explanation: "مسجد قباء هو أول مسجد أُسس على التقوى في الإسلام حين وصل النبي ﷺ إلى المدينة المنورة.",
  },
  "35420ee4-a4c4-5183-9294-adb68753b2c6": {
    correct_answer: "c",
    explanation: "كان فتح مكة المكرمة في شهر رمضان من السنة الثامنة للهجرة.",
  },
  "330179c8-c51b-5284-a41e-e59ac95dd756": {
    correct_answer: "b",
    explanation: "أشار الصحابي الجليل سلمان الفارسي رضي الله عنه بحفر الخندق في غزوة الأحزاب سنة 5 هـ.",
  },
  "70e3d7ce-3c8f-5e57-b13a-9024f3026c35": {
    correct_answer: "c",
    explanation: "بُعث النبي ﷺ ونزل عليه الوحي في غار حراء وهو في تمام الأربعين من عمره الشريف.",
  },
  "ee8a947a-9625-5744-9649-eefb182a3c68": {
    correct_answer: "c",
    explanation: "أذن النبي ﷺ لأصحابه بالهجرة الأولى إلى أرض الحبشة لأن بها ملكاً عادلاً لا يُظلم عنده أحد (النجاشي).",
  },
  "f009b621-37f1-5fb4-a879-687ff3cd8e3f": {
    correct_answer: "b",
    explanation: "موسى عليه السلام هو كليم الله، قال تعالى: ﴿وَكَلَّمَ اللَّهُ مُوسَىٰ تَكْلِيمًا﴾.",
  },
  "381f0a84-0614-50f3-9d0a-b2ad73f05977": {
    correct_answer: "b",
    explanation: "هو نبي الله يونس بن متّى عليه السلام (ذو النون) الذي سبّح الله في بطن الحوت فنجّاه الله من الغم.",
  },
  "16b265c7-9461-5102-b744-4cd711594ab4": {
    correct_answer: "a",
    explanation: "سخّر الله لسليمان عليه السلام الريح والجن وعلّمه منطق الطير كما ورد في سورتي النمل وسبأ.",
  },
  "22901212-ab71-5acf-88e6-528d7ce6ce81": {
    correct_answer: "a",
    explanation: "أولو العزم من الرسل خمسة جُمعوا في آيتي الأحزاب (7) والشورى (13): نوح وإبراهيم وموسى وعيسى ومحمد عليهم الصلاة والسلام.",
  },
  "824f59e0-2c87-5882-a058-c85cc52759f0": {
    correct_answer: "b",
    explanation: "أثنى الله على نبيه أيوب عليه السلام بقوله: ﴿إِنَّا وَجَدْنَاهُ صَابِرًا نِّعْمَ الْعَبْدُ إِنَّهُ أَوَّابٌ﴾.",
  },
  "8737e3f9-4eef-5eea-a180-c6bd077cebc7": {
    correct_answer: "b",
    explanation: "نصاب الذهب عشرون مثقالاً، ويعادل في الموازين المعاصرة 85 جراماً من الذهب الخالص عيار 24.",
  },
  "97d50957-d292-5735-af76-28b8858bf54b": {
    correct_answer: "b",
    explanation: "صلاة الوتر سنة مؤكدة عند جمهور العلماء، ولم يكن النبي ﷺ يدعها في حضر ولا سفر.",
  },
  "881b823c-007c-54b2-99a2-5c9b6bd95779": {
    correct_answer: "b",
    explanation: "قال النبي ﷺ: «الحج عرفة» فالوقوف بعرفة هو الركن الأعظم الذي لا يصح الحج بدونه.",
  },
  "49f9c4d0-2dbe-5a92-baa5-95e051bf6ce9": {
    correct_answer: "a",
    explanation: "قال النبي ﷺ عن صيام يوم عرفة: «أحتسب على الله أن يكفّر السنة التي قبله والسنة التي بعده» رواه مسلم.",
  },
  "37651637-fbce-5f27-b8d1-0d1b19d057fb": {
    correct_answer: "d",
    explanation: "حصر الله مصارف الزكاة في ثمانية أصناف في الآية 60 من سورة التوبة.",
  },
  "126608e6-3c94-5dc5-8d8f-f8d82d1cd02b": {
    correct_answer: "a",
    explanation: "قال النبي ﷺ عند وفاة سعد بن معاذ رضي الله عنه: «اهتز عرش الرحمن لموت سعد بن معاذ» متفق عليه.",
  },
  "4a7ab985-122d-514c-8179-2a7089edfb24": {
    correct_answer: "b",
    explanation: "لُقّب الخليفة الراشد عثمان بن عفان رضي الله عنه بذي النورين لأنه تزوج رقية ثم أم كلثوم ابنتي النبي ﷺ.",
  },
  "71c95d84-bb77-5337-8dc1-c0c189b00ed9": {
    correct_answer: "a",
    explanation: "مصعب بن عمير رضي الله عنه هو أول سفير في الإسلام، أرسله النبي ﷺ بعد بيعة العقبة الأولى ليقرئ أهل المدينة.",
  },
  "bab10f49-0759-500e-8d5c-d7d94f011a5d": {
    correct_answer: "b",
    explanation: "كُلّف كاتب الوحي الصحابي الجليل زيد بن ثابت رضي الله عنه بمهمة جمع القرآن الكريم لكمال حفظه وضبطه.",
  },
  "df25e525-cf52-5a01-9342-99944d66b62e": {
    correct_answer: "a",
    explanation: "دعا النبي ﷺ لابن عمه عبد الله بن عباس رضي الله عنهما بقوله: «اللهم فقهه في الدين وعلمه التأويل».",
  },
  "bff9fe82-a5d0-54de-ab9d-1187e03fffab": {
    correct_answer: "c",
    explanation: "مراتب الدين ثلاث: الإسلام ثم الإيمان وأعلاها الإحسان، وهو «أن تعبد الله كأنك تراه، فإن لم تكن تراه فإنه يراك».",
  },
  "afb590ef-20b0-5df5-b2ac-322cd9149c5d": {
    correct_answer: "c",
    explanation: "إسرافيل عليه السلام هو الملك الموكل بالنفخ في الصور بأمر الله تعالى يوم القيامة.",
  },
  "c86f5a3b-6320-52fe-abf0-462cc3ee26cb": {
    correct_answer: "b",
    explanation: "قال النبي ﷺ: «إن أول ما يحاسب به العبد يوم القيامة من عمله صلاته، فإن صلحت فقد أفلح وأنجح».",
  },
  "bb53d4d1-632f-5ff6-adc7-1bc1f6208ba1": {
    correct_answer: "a",
    explanation: "ختم الإمام البخاري صحيحه بحديث أبي هريرة: «كلمتان خفيفتان على اللسان، ثقيلتان في الميزان، حبيبتان إلى الرحمن: سبحان الله وبحمده، سبحان الله العظيم».",
  },
  "6ead9897-606e-5ee2-bd70-08105c261866": {
    correct_answer: "b",
    explanation: "قال النبي ﷺ لأبي موسى الأشعري رضي الله عنه: «ألا أدلك على كنز من كنوز الجنة؟ لا حول ولا قوة إلا بالله» متفق عليه.",
  },
};
