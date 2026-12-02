export function isForint(currency: string | null | undefined): boolean {
  const normalized = currency?.toLowerCase();
  return normalized === 'huf' || normalized === 'ft';
}
