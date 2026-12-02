import { VAT_RATES, calculateAmounts } from './receipt-options';

const ZERO = { net: 0, vat: 0, gross: 0 };

describe('calculateAmounts', () => {
  describe('hiányzó adatok', () => {
    it.each([
      ['mennyiség null', null, 100, '27'],
      ['mennyiség 0', 0, 100, '27'],
      ['egységár null', 2, null, '27'],
      ['ÁFA-kulcs null', 2, 100, null],
      ['ÁFA-kulcs üres', 2, 100, ''],
    ])('%s → nulla összegek', (_label, quantity, price, vatRate) => {
      expect(calculateAmounts(quantity, price, vatRate, 'HUF')).toEqual(ZERO);
    });

    it.each(['XYZ', 'abc%', 'Infinity'])('ismeretlen ÁFA-kód (%s) → nulla összegek, nem NaN', (code) => {
      expect(calculateAmounts(2, 500, code, 'HUF')).toEqual(ZERO);
    });

    it('0-s egységár érvényes, nulla összegeket ad', () => {
      expect(calculateAmounts(3, 0, '27', 'HUF')).toEqual(ZERO);
    });
  });

  describe('forint (egészre kerekítés)', () => {
    it.each([
      [2, 500, '27', { net: 1000, vat: 270, gross: 1270 }],
      [1, 1000, '18', { net: 1000, vat: 180, gross: 1180 }],
      [1, 1000, '5', { net: 1000, vat: 50, gross: 1050 }],
      [1, 1000, '0', { net: 1000, vat: 0, gross: 1000 }],
      [3, 333.33, '27', { net: 1000, vat: 270, gross: 1270 }],
      [1, 101, '27', { net: 101, vat: 27, gross: 128 }],
      [1, 1, '27', { net: 1, vat: 0, gross: 1 }],
      [0.5, 3, '27', { net: 2, vat: 1, gross: 3 }],
      [1000, 12345.67, '27', { net: 12345670, vat: 3333331, gross: 15679001 }],
    ])('%f × %f, %s%% → %o', (quantity, price, vatRate, expected) => {
      expect(calculateAmounts(quantity, price, vatRate, 'HUF')).toEqual(expected);
    });

    it('a "Ft" pénznemet is forintként kerekíti', () => {
      expect(calculateAmounts(3, 333.33, '27', 'Ft')).toEqual({ net: 1000, vat: 270, gross: 1270 });
    });

    it('az ÁFA-t a már kerekített nettóból számolja', () => {
      expect(calculateAmounts(0.5, 3, '27', 'HUF').vat).toBe(1);
    });
  });

  describe('deviza (2 tizedesre kerekítés)', () => {
    it.each([
      [3, 3.333, '27', { net: 10, vat: 2.7, gross: 12.7 }],
      [1, 10, '18', { net: 10, vat: 1.8, gross: 11.8 }],
      [2, 7.58, '27', { net: 15.16, vat: 4.09, gross: 19.25 }],
      [0.1, 0.2, '27', { net: 0.02, vat: 0.01, gross: 0.03 }],
    ])('%f × %f, %s%% → %o', (quantity, price, vatRate, expected) => {
      expect(calculateAmounts(quantity, price, vatRate, 'EUR')).toEqual(expected);
    });

    it('lebegőpontos határesetnél felfelé kerekít (1,005 → 1,01)', () => {
      expect(calculateAmounts(1, 1.005, '0', 'EUR').net).toBe(1.01);
    });

    it('pénznem nélkül devizaként (2 tizedesre) kerekít', () => {
      expect(calculateAmounts(3, 3.333, '27', null)).toEqual({ net: 10, vat: 2.7, gross: 12.7 });
    });
  });

  describe('0%-os ÁFA-kódok', () => {
    it.each(['AAM', 'TAM', 'EU', 'EUK', 'MAA', 'ÁKK', 'TAHK', 'TEHK'])('%s → nincs ÁFA', (code) => {
      expect(calculateAmounts(2, 500, code, 'HUF')).toEqual({ net: 1000, vat: 0, gross: 1000 });
    });

    it('a választható ÁFA-kulcsok mindegyikére véges összeget ad', () => {
      for (const { value } of VAT_RATES) {
        const { net, vat, gross } = calculateAmounts(1, 100, value, 'HUF');
        expect([net, vat, gross].every(Number.isFinite), value).toBe(true);
      }
    });
  });
});
