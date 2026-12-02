import { isForint } from '../../../shared/function/currency';

export const PAYMENT_METHODS = [
  'készpénz',
  'bankkártya',
  'átutalás',
  'SZÉP kártya',
  'utalvány',
  'ajándékutalvány',
  'utánvét',
  'csekk',
  'PayPal',
  'OTP Simple',
  'barion',
] as const;

export const CURRENCIES = ['HUF', 'EUR', 'USD', 'GBP', 'CHF', 'CZK', 'PLN', 'RON'] as const;

export interface VatOption {
  value: string;
  label: string;
}

export const VAT_RATES: VatOption[] = [
  { value: '27', label: '27%' },
  { value: '18', label: '18%' },
  { value: '5', label: '5%' },
  { value: '0', label: '0%' },
  { value: 'AAM', label: 'AAM – alanyi adómentes' },
  { value: 'TAM', label: 'TAM – tárgyi adómentes' },
  { value: 'EU', label: 'EU – Közösségen belüli' },
  { value: 'EUK', label: 'EUK – Közösségen kívüli' },
  { value: 'MAA', label: 'MAA – mentes az adó alól' },
];

export const UNITS = ['db', 'kg', 'g', 'l', 'm', 'óra', 'csomag'] as const;

const ZERO_RATE_CODES = new Set(['AAM', 'TAM', 'EU', 'EUK', 'MAA', 'ÁKK', 'TAHK', 'TEHK']);

export interface Amounts {
  net: number;
  vat: number;
  gross: number;
}

export function calculateAmounts(
  quantity: number | null,
  netUnitPrice: number | null,
  vatRate: string | null,
  currency: string | null,
): Amounts {
  if (!quantity || netUnitPrice == null || !vatRate) {
    return { net: 0, vat: 0, gross: 0 };
  }
  const decimals = isForint(currency) ? 0 : 2;
  const rate = ZERO_RATE_CODES.has(vatRate) ? 0 : Number(vatRate);
  if (!Number.isFinite(rate)) {
    return { net: 0, vat: 0, gross: 0 };
  }
  const net = round(quantity * netUnitPrice, decimals);
  const vat = round((net * rate) / 100, decimals);
  return { net, vat, gross: round(net + vat, decimals) };
}

function round(value: number, decimals: number): number {
  const factor = 10 ** decimals;
  return Math.round((value + Number.EPSILON) * factor) / factor;
}
