import Link from "next/link";

export function DriverPageLinks({ path, page, hasNext }: {
  path: "/discover" | "/history";
  page: number;
  hasNext: boolean;
}) {
  if (!page && !hasNext) return null;
  return (
    <nav aria-label="Result pages" className="drv-download-actions">
      {page > 0 && <Link className="drv-button" href={`${path}?page=${page - 1}`}>Previous page</Link>}
      <span>Page {page + 1}</span>
      {hasNext && <Link className="drv-button" href={`${path}?page=${page + 1}`}>Next page</Link>}
    </nav>
  );
}
