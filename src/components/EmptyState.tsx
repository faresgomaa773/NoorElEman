import type { ReactNode } from "react";
import type { LucideIcon } from "lucide-react";
import { cn } from "@/lib/utils";

interface EmptyStateProps {
  icon: LucideIcon;
  title: string;
  hint?: string;
  action?: ReactNode;
  /** خطأ في التحميل بياخد نفس الشكل بلون تحذيري، بدل صندوق مختلف كل صفحة. */
  tone?: "default" | "error";
  className?: string;
}

/**
 * حالة فاضية واحدة لكل الموقع: أيقونة، سطر واضح، سطر توضيحي، وفعل واحد
 * لو فيه حاجة معقولة يعملها المستخدم. كانت كل صفحة عندها صندوق نص رمادي
 * بمقاس مختلف، والفرق بين «مفيش نتايج» و«لسه بيحمّل» ما كانش باين.
 */
export function EmptyState({ icon: Icon, title, hint, action, tone = "default", className }: EmptyStateProps) {
  return (
    <div
      role={tone === "error" ? "alert" : undefined}
      className={cn(
        "rounded-2xl border border-dashed px-5 py-10 text-center",
        tone === "error" ? "border-destructive/30 bg-destructive/5" : "border-border bg-card",
        className
      )}
    >
      <span
        className={cn(
          "mx-auto mb-3 flex h-12 w-12 items-center justify-center rounded-2xl",
          tone === "error" ? "bg-destructive/10 text-destructive" : "bg-brand-50 text-primary"
        )}
        aria-hidden="true"
      >
        <Icon className="h-6 w-6" />
      </span>
      <p className="mb-1 font-display text-base font-bold text-ink">{title}</p>
      {hint ? <p className="mx-auto mb-0 max-w-sm text-label text-muted-foreground">{hint}</p> : null}
      {action ? <div className="mt-4 flex justify-center">{action}</div> : null}
    </div>
  );
}
