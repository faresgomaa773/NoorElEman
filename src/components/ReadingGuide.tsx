import { guides } from "@/lib/reading-guides.mjs";
export function ReadingGuide({ path }: { path: keyof typeof guides }) {
  const guide = guides[path];
  return <details className="mx-auto my-5 max-w-2xl rounded-2xl border bg-surface p-4 text-ink">
    <summary className="cursor-pointer font-bold leading-loose text-primary">{guide.title}</summary>
    <p className="mt-2 leading-loose">{guide.body}</p>
  </details>;
}
