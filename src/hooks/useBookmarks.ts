import { useCallback, useEffect, useState } from "react";
import {
  BOOKMARKS_CHANGE_EVENT,
  activeBookmarks,
  bookmarkId,
  clearBookmarks,
  readBookmarks,
  removeBookmark,
  toggleBookmark,
  writeBookmarks,
  type Bookmark,
  type BookmarkTarget,
  type BookmarkType,
} from "@/lib/bookmarks";

/**
 * واجهة المفضلة الموحّدة في الواجهة.
 *
 * `bookmarks` هي العناصر الظاهرة بس (من غير آثار الحذف)، و`toggle` بترجّع
 * الحالة بعد التغيير عشان الشاشة تعرف تقول «تمت الإضافة» ولا «تمت الإزالة».
 */
export function useBookmarks() {
  const [items, setItems] = useState<Bookmark[]>(() => readBookmarks());
  const [version, setVersion] = useState(0);

  useEffect(() => {
    const handleSync = () => {
      setItems(readBookmarks());
      setVersion((v) => v + 1);
    };
    window.addEventListener(BOOKMARKS_CHANGE_EVENT, handleSync);
    window.addEventListener("storage", handleSync);
    return () => {
      window.removeEventListener(BOOKMARKS_CHANGE_EVENT, handleSync);
      window.removeEventListener("storage", handleSync);
    };
  }, []);

  const persist = useCallback((next: Bookmark[]) => {
    writeBookmarks(next);
    setItems(next);
    setVersion((v) => v + 1);
    window.dispatchEvent(new Event(BOOKMARKS_CHANGE_EVENT));
  }, []);

  const isBookmarked = useCallback(
    (type: BookmarkType, refId: string): boolean => {
      const id = bookmarkId({ type, refId });
      return items.some((item) => bookmarkId(item) === id && !item.deletedAt);
    },
    [items]
  );

  const toggle = useCallback(
    (type: BookmarkType, refId: string): boolean => {
      const current = readBookmarks();
      const result = toggleBookmark(current, { type, refId });
      persist(result.items);
      return result.added;
    },
    [persist]
  );

  const remove = useCallback(
    (id: string) => {
      persist(removeBookmark(readBookmarks(), id));
    },
    [persist]
  );

  const clear = useCallback(() => {
    persist(clearBookmarks(readBookmarks()));
  }, [persist]);

  return {
    bookmarks: activeBookmarks(items),
    isBookmarked,
    toggle,
    remove,
    clear,
    version,
  };
}

export type { Bookmark, BookmarkTarget, BookmarkType };
