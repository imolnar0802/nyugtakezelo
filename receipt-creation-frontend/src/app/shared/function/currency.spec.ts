import { isForint } from './currency';

describe('isForint', () => {
  it.each(['HUF', 'Ft', 'huf', 'Huf', 'FT', 'ft'])('igaz forintnál: %s', (currency) => {
    expect(isForint(currency)).toBe(true);
  });

  it.each(['EUR', 'USD', 'HUFF', ' HUF', '', null, undefined])('hamis minden másnál: %s', (currency) => {
    expect(isForint(currency)).toBe(false);
  });
});
