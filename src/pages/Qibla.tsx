import { CITIES } from "@/lib/prayer-cities";
import { useEffect, useState } from "react";
import { motion } from "framer-motion";
import { MapPin, Loader2, Navigation, RefreshCw, Smartphone } from "lucide-react";
import { IconCompassFilled } from "@tabler/icons-react";
import { Layout } from "@/components/Layout";
import { SEO } from "@/components/SEO";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { toast } from "@/hooks/use-toast";

const KAABA = { lat: 21.4225, lon: 39.8262 };

const calcQiblaBearing = (lat: number, lon: number) => {
  const toRad = (d: number) => (d * Math.PI) / 180;
  const toDeg = (r: number) => (r * 180) / Math.PI;
  const φ1 = toRad(lat);
  const φ2 = toRad(KAABA.lat);
  const Δλ = toRad(KAABA.lon - lon);
  const y = Math.sin(Δλ) * Math.cos(φ2);
  const x = Math.cos(φ1) * Math.sin(φ2) - Math.sin(φ1) * Math.cos(φ2) * Math.cos(Δλ);
  const θ = Math.atan2(y, x);
  return (toDeg(θ) + 360) % 360;
};

const haversineKm = (lat: number, lon: number) => {
  const toRad = (d: number) => (d * Math.PI) / 180;
  const R = 6371;
  const dLat = toRad(KAABA.lat - lat);
  const dLon = toRad(KAABA.lon - lon);
  const a = Math.sin(dLat / 2) ** 2 + Math.cos(toRad(lat)) * Math.cos(toRad(KAABA.lat)) * Math.sin(dLon / 2) ** 2;
  return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
};

const Qibla = () => {
  const [coords, setCoords] = useState<{ lat: number; lon: number } | null>(null);
  const [qiblaBearing, setQiblaBearing] = useState<number | null>(null);
  const [heading, setHeading] = useState<number | null>(null);
  const [loading, setLoading] = useState(false);
  const [city, setCity] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [compassEnabled, setCompassEnabled] = useState(false);

  const requestLocation = () => {
    if (!navigator.geolocation) {
      setError("متصفحك لا يدعم تحديد الموقع.");
      setLoading(false);
      return;
    }
    setLoading(true);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        const lat = pos.coords.latitude;
        const lon = pos.coords.longitude;
        setCity("");
        setCoords({ lat, lon });
        setQiblaBearing(calcQiblaBearing(lat, lon));
        setError(null);
        setLoading(false);
      },
      () => {
        toast({ title: "تعذّر تحديد موقعك", description: "تأكد من السماح بالوصول للموقع." });
        setError("تعذّر تحديد موقعك. الرجاء السماح بالوصول للموقع.");
        setLoading(false);
      },
      { enableHighAccuracy: true, timeout: 10000 }
    );
  };

  useEffect(() => {
    if (!compassEnabled) return;
    const handler = (e: DeviceOrientationEvent & { webkitCompassHeading?: number }) => {
      const value = e.webkitCompassHeading;
      if (typeof value === "number" && value >= 0 && Number.isFinite(value)) setHeading(value);
      else if (e.absolute && e.alpha !== null) setHeading(360 - e.alpha);
    };
    window.addEventListener("deviceorientationabsolute", handler, true);
    window.addEventListener("deviceorientation", handler, true);
    return () => {
      window.removeEventListener("deviceorientationabsolute", handler, true);
      window.removeEventListener("deviceorientation", handler, true);
    };
  }, [compassEnabled]);

  const enableCompass = async () => {
    const DOE = (
      window as Window & {
        DeviceOrientationEvent?: typeof DeviceOrientationEvent & {
          requestPermission?: () => Promise<string>;
        };
      }
    ).DeviceOrientationEvent;
    if (DOE && typeof DOE.requestPermission === "function") {
      try {
        const res = await DOE.requestPermission();
        if (res !== "granted") {
          toast({ title: "تم رفض إذن البوصلة" });
          return;
        }
      } catch {
        toast({ title: "تعذّر تفعيل البوصلة" });
        return;
      }
    }
    if (!DOE) {
      toast({ title: "البوصلة غير متاحة على هذا الجهاز" });
      return;
    }
    setCompassEnabled(true);
    toast({ title: "بانتظار قراءة البوصلة", description: "ضع الهاتف بشكل أفقي." });
  };

  const arrowAngle = qiblaBearing !== null && heading !== null ? qiblaBearing - heading : qiblaBearing || 0;
  const aligned = heading !== null && qiblaBearing !== null && Math.abs(((qiblaBearing - heading + 540) % 360) - 180) < 5;

  return (
    <Layout>
      <SEO />
      <section className="reading-banner relative overflow-hidden text-panel-foreground">
        <div className="absolute inset-0 pattern-arabesque opacity-20" />
        <div className="container relative text-center">
          <IconCompassFilled className="h-12 w-12 mx-auto mb-4 text-accent" />
          <h1 className="mb-3 font-display text-3xl font-bold sm:text-4xl md:text-5xl">اتجاه القبلة</h1>
          <p className="text-panel-foreground/85">حدّد اتجاه الكعبة المشرّفة من موقعك</p>
        </div>
      </section>

      <section className="container max-w-2xl py-5">
        <Card className="mb-4 space-y-3 p-4">
          <p id="location-help" className="text-sm">نستخدم موقعك لحساب اتجاه القبلة على جهازك. يمكنك بدلًا من ذلك اختيار مدينة للحصول على اتجاه تقريبي من مركزها.</p>
          <div className="flex flex-wrap items-center gap-3">
            <Button onClick={requestLocation} disabled={loading} aria-describedby="location-help" variant="emerald">
              <MapPin aria-hidden /> استخدام موقعي
            </Button>
            <select aria-label="اختيار مدينة لتقدير اتجاه القبلة" value={city} disabled={loading}
              className="min-h-11 min-w-0 max-w-full flex-1 rounded-xl border bg-background px-2 text-sm"
              onChange={e => {
                const place = CITIES.find(c => c.id === e.target.value);
                if (!place) return;
                setError(null);
                setCity(place.id);
                setCoords({ lat: place.lat, lon: place.lon });
                setQiblaBearing(calcQiblaBearing(place.lat, place.lon));
              }}>
              <option value="" disabled>اختر مدينة</option>
              {CITIES.filter(c => c.id !== "makkah").map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
          </div>
          {city && <p className="text-sm font-semibold" role="status">الاتجاه تقريبي من مركز المدينة المحددة.</p>}
          <p className="mb-0 text-caption text-muted-foreground">في مكة المكرمة استخدم موقعك الفعلي، لأن الاتجاه يتغير حسب موضعك حول الكعبة.</p>
        </Card>
        {loading && (
          <div className="flex flex-col items-center justify-center py-20 gap-3 text-muted-foreground">
            <Loader2 className="h-10 w-10 animate-spin text-primary" />
            <p>جارٍ تحديد موقعك...</p>
          </div>
        )}

        {error && !loading && (
          <Card className="p-8 text-center">
            <p role="alert" className="mb-4">{error}</p>
            <Button onClick={requestLocation} variant="emerald">
              <RefreshCw className="h-4 w-4" /> إعادة المحاولة
            </Button>
          </Card>
        )}

        {coords && qiblaBearing !== null && !loading && (
          <>
            <Card className="p-3 bg-gradient-card mb-6">
              <div className="relative mx-auto overflow-clip aspect-square w-full max-w-[320px] [container-type:inline-size]">
                {/* Compass dial */}
                <div
                  className="absolute inset-0 rounded-full border-4 border-border bg-background shadow-medium transition-transform duration-300"
                  style={{ transform: heading !== null ? `rotate(${-heading}deg)` : "none" }}
                >
                  {/* Cardinal points */}
                  {[
                    { l: "ش", a: 0, color: "text-destructive" },
                    { l: "ق", a: 90 },
                    { l: "ج", a: 180 },
                    { l: "غ", a: 270 },
                  ].map((p) => (
                    <div
                      key={p.a}
                      className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2"
                      style={{ transform: `translate(-50%, -50%) rotate(${p.a}deg) translateY(-39cqi) rotate(${-p.a}deg)` }}
                    >
                      <span className={`font-display font-bold text-[clamp(14px,6cqi,20px)] ${p.color || "text-foreground"}`}>{p.l}</span>
                    </div>
                  ))}
                  {/* Tick marks */}
                  {Array.from({ length: 24 }).map((_, i) => (
                    <div
                      key={i}
                      className="absolute top-1/2 left-1/2 origin-bottom h-3 w-0.5 bg-muted-foreground/40"
                      style={{ transform: `translate(-50%, -100%) rotate(${i * 15}deg) translateY(-41cqi)` }}
                    />
                  ))}
                </div>

                {/* Qibla arrow */}
                <motion.div
                  className="absolute inset-0 flex items-start justify-center pt-[5cqi]"
                  animate={{ rotate: arrowAngle }}
                  transition={{ type: "spring", damping: 18, stiffness: 90 }}
                >
                  <div className="flex flex-col items-center">
                    <div className={`w-0 h-0 border-l-[14px] border-r-[14px] border-b-[28px] border-l-transparent border-r-transparent ${aligned ? "border-b-success" : "border-b-accent"}`} />
                    <div className={`w-1.5 h-[32cqi] ${aligned ? "bg-success" : "bg-accent"} rounded-b`} />
                  </div>
                </motion.div>

                {/* Center Kaaba */}
                <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-14 h-14 rounded-full bg-foreground border-4 border-accent shadow-glow flex items-center justify-center">
                  <span className="text-accent text-2xl">🕋</span>
                </div>
              </div>

              <div className="text-center mt-6 space-y-2">
                {aligned ? (
                  <p className="font-display text-xl font-bold text-success">أنت موجّه نحو القبلة ✓</p>
                ) : (
                  <p className="text-muted-foreground">{heading === null ? "اعتبر أعلى الدائرة اتجاه الشمال حتى تصل قراءة البوصلة." : "أدر هاتفك حتى يشير السهم إلى أعلى الدائرة."}</p>
                )}
                <div className="flex items-center justify-center gap-4 text-sm text-muted-foreground flex-wrap">
                  <span className="flex items-center gap-1">
                    <Navigation className="h-3.5 w-3.5" />
                    اتجاه القبلة: <strong className="text-foreground">{Math.round(qiblaBearing)}°</strong>
                  </span>
                  <span>المسافة: <strong className="text-foreground">{Math.round(haversineKm(coords.lat, coords.lon))} كم</strong></span>
                </div>
              </div>
            </Card>

            {!compassEnabled && (
              <Card className="p-5 bg-accent/10 border-accent/30">
                <div className="flex items-start gap-3">
                  <Smartphone className="h-5 w-5 text-accent shrink-0 mt-0.5" />
                  <div className="flex-1">
                    <p className="font-medium text-foreground mb-1">فعّل البوصلة لتحديد دقيق</p>
                    <p className="text-sm text-muted-foreground mb-3">
                      على الهاتف، فعّل بوصلة الجهاز ليتحرك السهم حسب اتجاهك مباشرة.
                    </p>
                    <Button onClick={enableCompass} variant="emerald" size="sm">
                      <IconCompassFilled className="h-4 w-4" /> تفعيل البوصلة
                    </Button>
                  </div>
                </div>
              </Card>
            )}

            <div className="flex flex-wrap items-center justify-between gap-3 mt-6 text-sm">
              <div className="flex items-center gap-2 text-muted-foreground">
                <MapPin className="h-4 w-4" />
                {coords.lat.toFixed(3)}, {coords.lon.toFixed(3)}
              </div>
              <Button onClick={requestLocation} variant="outline" size="sm">
                <RefreshCw className="h-4 w-4" /> تحديث الموقع
              </Button>
            </div>
          </>
        )}
      </section>
    </Layout>
  );
};

export default Qibla;
