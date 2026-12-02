import { registerLocaleData } from '@angular/common';
import localeHu from '@angular/common/locales/hu';
import { LOCALE_ID } from '@angular/core';
import { TestBed } from '@angular/core/testing';

import { AmountPipe } from './amount.pipe';

registerLocaleData(localeHu);

const normalize = (s: string) => s.replace(/\s/g, ' ');

describe('AmountPipe', () => {
  let pipe: AmountPipe;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [{ provide: LOCALE_ID, useValue: 'hu' }] });
    pipe = TestBed.runInInjectionContext(() => new AmountPipe());
  });

  it('null és undefined értékre gondolatjelet ad', () => {
    expect(pipe.transform(null, 'HUF')).toBe('–');
    expect(pipe.transform(undefined, 'EUR')).toBe('–');
  });

  it('forintot egészre kerekítve, ezres tagolással, "Ft" jellel formáz', () => {
    expect(normalize(pipe.transform(1143, 'HUF'))).toBe('1 143 Ft');
    expect(normalize(pipe.transform(1234567.6, 'HUF'))).toBe('1 234 568 Ft');
    expect(pipe.transform(0, 'HUF')).toBe('0 Ft');
  });

  it('a "Ft" pénznemet is forintként kezeli', () => {
    expect(pipe.transform(500, 'Ft')).toBe('500 Ft');
  });

  it('devizát 2 tizedesre, tizedesvesszővel, a pénznem kódjával formáz', () => {
    expect(pipe.transform(7.58, 'EUR')).toBe('7,58 EUR');
    expect(pipe.transform(10, 'USD')).toBe('10,00 USD');
    expect(normalize(pipe.transform(1234.567, 'EUR'))).toBe('1 234,57 EUR');
  });

  it('negatív összeget is formáz', () => {
    expect(normalize(pipe.transform(-1270, 'HUF'))).toMatch(/^[-−]1 270 Ft$/);
  });

  it('pénznem nélkül 2 tizedessel, jel nélkül formáz', () => {
    expect(pipe.transform(12.5, null)).toBe('12,50');
    expect(pipe.transform(12.5, undefined)).toBe('12,50');
  });
});
