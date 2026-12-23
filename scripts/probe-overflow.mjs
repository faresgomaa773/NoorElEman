import puppeteer from "puppeteer-core";

const url = process.argv[2] ?? "https://nooreleman.site/hadith/sahih-al-bukhari";
const width = Number(process.argv[3] ?? 390);
const out = process.argv[4] ?? "/downloads/web-audit/probe.png";

const browser = await puppeteer.launch({
  executablePath: "/usr/bin/google-chrome",
  headless: "new",
  args: ["--no-sandbox", "--disable-dev-shm-usage"],
});
const page = await browser.newPage();
await page.setViewport({ width, height: 844, deviceScaleFactor: 2, isMobile: width < 800, hasTouch: width < 800 });
await page.goto(url, { waitUntil: "networkidle2", timeout: 45000 });
await new Promise((r) => setTimeout(r, 1500));

const info = await page.evaluate(() => {
  const de = document.documentElement;
  const ol = document.querySelector("ol");
  const chain = [];
  let node = ol;
  while (node && node !== document.body) {
    const cs = getComputedStyle(node);
    const r = node.getBoundingClientRect();
    chain.push({
      tag: node.tagName.toLowerCase(),
      cls: (node.className || "").toString().slice(0, 90),
      rect: [Math.round(r.left), Math.round(r.right)],
      margin: `${cs.marginLeft} / ${cs.marginRight}`,
      padding: `${cs.paddingLeft} / ${cs.paddingRight}`,
      direction: cs.direction,
      overflowX: cs.overflowX,
    });
    node = node.parentElement;
  }
  return {
    innerWidth: window.innerWidth,
    scrollWidth: de.scrollWidth,
    clientWidth: de.clientWidth,
    scrollLeft: de.scrollLeft,
    bodyScrollLeft: document.body.scrollLeft,
    olRect: ol ? (() => { const r = ol.getBoundingClientRect(); return [Math.round(r.left), Math.round(r.right), Math.round(r.width)]; })() : null,
    chain,
  };
});
console.log(JSON.stringify(info, null, 2));
await page.screenshot({ path: out, fullPage: false });
await browser.close();
