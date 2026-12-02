/** GraphQL Int page numbers are zero-based. */
export function driverPageIndex(value: string | string[] | undefined): number {
  if (typeof value !== "string" || !/^\d+$/.test(value)) return 0;
  const index = Number(value);
  return index <= 2_147_483_647 ? index : 0;
}
