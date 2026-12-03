/** ÁFA-kulcs megjelenítése: a számhoz "%" kerül (pl. "27%", "5.5%"), a kód változatlan marad (pl. "AAM"). */
export function vatLabel(rate: string | null | undefined): string {
  if (!rate) {
    return '';
  }
  return /^\d+(\.\d+)?$/.test(rate) ? `${rate}%` : rate;
}
