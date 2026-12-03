import { vatLabel } from './vat';

describe('vatLabel', () => {
  it.each([
    ['27', '27%'],
    ['0', '0%'],
    ['5.5', '5.5%'],
  ])('számnál százalékjelet tesz: %s', (rate, expected) => {
    expect(vatLabel(rate)).toBe(expected);
  });

  it.each(['AAM', 'TAM', 'EUK', 'ÁKK'])('kódot változatlanul hagy: %s', (rate) => {
    expect(vatLabel(rate)).toBe(rate);
  });

  it.each(['', null, undefined])('üres értékre üres szöveg: %s', (rate) => {
    expect(vatLabel(rate)).toBe('');
  });
});
