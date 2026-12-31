// Run against a production preview. The app must not rely on a third-party
// request to display a printed sheet or a chapter.
import assert from "node:assert/strict";
import puppeteer from "puppeteer-core";

const base = process.env.BASE || "http://127.0.0.1:4173";
const browser = await puppeteer.launch({
  executablePath: process.env.CHROME_PATH || "/usr/bin/google-chrome",
  args: ["--no-sandbox", "--disable-dev-shm-usage", "--hide-scrollbars"],
});
try {
  const page = await browser.newPage();
  const errors = [];
  page.on("console",m => { if(m.text().startsWith("[{")) console.log(m.text()); });
  page.on("pageerror", error => errors.push(error.message));
  await page.setBypassServiceWorker(true);
  await page.setRequestInterception(true);
  page.on("request", r => {
    const u = new URL(r.url());
    if (u.protocol.startsWith("http") && u.origin !== new URL(base).origin) void r.abort();
    else void r.continue();
  });
  const viewport = {width:360,height:760,isMobile:true,hasTouch:true};
  await page.setViewport(viewport);
  await page.emulateMediaFeatures([{name:"prefers-reduced-motion",value:"reduce"}]);

  async function verify(n) {
    await page.waitForFunction(value => document.querySelector(".folio-page footer")?.textContent === value,
      { timeout:15000 }, n.toLocaleString("ar-EG"));
    const layout = await page.evaluate(async () => {
      await document.fonts.ready;
      await document.fonts.load("24px Amiri","ب");
      await new Promise(r=>requestAnimationFrame(()=>requestAnimationFrame(r)));
      const paper = document.querySelector(".folio-page");
      const edge = paper.getBoundingClientRect();
      const rect = paper.querySelector(".folio-frame").getBoundingClientRect();
      const lines = [...paper.querySelectorAll(".folio-verse span")];
      return {
        fits:edge.left>=-1 && edge.top>=-1 && edge.right<=innerWidth+1 && edge.bottom<=innerHeight+1,
        rows:paper.querySelectorAll(".folio-rows > *").length,
        motion:paper.getAnimations().length,
        clipped:lines.filter(el=>{
          const b = el.getBoundingClientRect();
          const outside = b.left<rect.left || b.right>rect.right || b.bottom>rect.bottom || b.top<rect.top;
          if (outside) console.log(JSON.stringify([b.toJSON(),rect.toJSON(),el.style.cssText]));
          return outside;
        }).length,
      };
    });
    assert.deepEqual(layout, {fits:true,rows:n<3?8:15,motion:0,clipped:0},"Page "+n+" "+JSON.stringify(layout));
  }
  await page.goto(base+"/quran?page=1");
  await verify(1);
  assert.equal(await page.$$eval('.folio-verse',lines=>lines.length),7);
  assert.equal(await page.$eval('link[rel="canonical"]',el=>el.href),"https://nooreleman.site/quran");
  await page.click('.folio-page');
  await page.waitForSelector('[data-focus=true]');
  await page.click('.folio-page');
  await page.keyboard.press("ArrowLeft");
  await verify(2);
  await page.touchscreen.touchStart(290,370);
  await page.touchscreen.touchMove(130,373);
  await page.touchscreen.touchEnd();
  await verify(3);
  await page.setViewport({...viewport,width:844,height:390});
  await verify(3);
  await page.setViewport(viewport);
  await page.click(".folio-number");
  await page.type("dialog input","٦٠٥");
  await page.keyboard.press("Enter");
  await page.waitForSelector(".folio-problem");
  await page.$eval("dialog input",el=>{ el.focus(); el.select(); });
  await page.keyboard.press("Backspace");
  await page.type("dialog input","٦٠٤");
  assert.equal(await page.$eval("dialog input",el=>el.value),"٦٠٤");
  await page.keyboard.press("Enter");
  await verify(604);
  assert.equal(await page.$$eval(".folio-title",nodes=>nodes.length),3);
  await page.click('button[aria-label="الوضع الليلي"]');
  await page.waitForSelector('dialog[data-dark=true]');
  await page.click('button[aria-label="تكبير الصفحة"]');
  await page.waitForSelector('dialog[data-zoom=true]');
  await page.click('button[aria-label="صفحة كاملة"]');
  await verify(604);
  await page.keyboard.press("Escape");
  await page.waitForSelector(".paper-reader",{hidden:true});
  assert.equal(await page.$$eval('main a[href^="/quran/"]',links=>new Set(links.map(a=>a.href)).size),114);
  await page.click(".paper-open");
  await verify(604);
  await page.goto(base+"/quran/9-at-tawba");
  await page.waitForSelector(".paper-open");
  await page.click(".paper-open");
  await verify(187);
  assert.ok(!await page.$eval(".folio-rows",el=>el.innerText.includes("بِسْمِ")));
  assert.deepEqual(errors,[]);
  console.log("Mushaf OK · page fit, RTL controls, swipe, contrast modes, zoom, reduced motion, saved place and 114 chapter links.");
} finally {
  await browser.close();
}
