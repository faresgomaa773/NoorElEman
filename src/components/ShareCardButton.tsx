import { useState } from "react";
import { Share2, Loader2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { useToast } from "@/hooks/use-toast";
import { renderShareCard, shareOrDownload } from "@/lib/share-card";
import { cn } from "@/lib/utils";

interface Props {
  text: string;
  reference: string;
  kind: "ayah" | "hadith";
  className?: string;
  label?: string;
  variant?: "ghost" | "outline" | "default";
}

/** Renders the verse or hadith as an image and hands it to the share sheet. */
export function ShareCardButton({ text, reference, kind, className, label = "شارك كصورة", variant = "outline" }: Props) {
  const [busy, setBusy] = useState(false);
  const { toast } = useToast();

  const share = async () => {
    if (busy) return;
    setBusy(true);
    try {
      const blob = await renderShareCard({ text, reference, kind });
      const result = await shareOrDownload(blob, `nooreleman-${kind}.png`);
      if (result === "downloaded") {
        toast({ title: "اتحفظت الصورة", description: "الصورة نزلت على جهازك وجاهزة للمشاركة." });
      }
    } catch {
      toast({ title: "مش قادر أعمل الصورة", description: "جرّب تاني، أو انسخ النص بدل الصورة.", variant: "destructive" });
    } finally {
      setBusy(false);
    }
  };

  return (
    <Button
      type="button"
      variant={variant}
      size="sm"
      onClick={share}
      disabled={busy}
      aria-label={label}
      className={cn("gap-1.5 h-11 whitespace-nowrap shrink-0", className)}
    >
      {busy ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <Share2 className="h-3.5 w-3.5" />}
      <span>{label}</span>
    </Button>
  );
}
