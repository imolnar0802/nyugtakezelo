import { HttpErrorResponse } from '@angular/common/http';

import { errorMessage } from './http-error';

function httpError(status: number, error: unknown = null): HttpErrorResponse {
  return new HttpErrorResponse({ status, statusText: 'Error', error, url: '/api/receipts' });
}

describe('errorMessage', () => {
  it('nem HTTP hibánál általános üzenetet ad', () => {
    expect(errorMessage(new Error('boom'))).toBe('Váratlan hiba történt.');
    expect(errorMessage('valami')).toBe('Váratlan hiba történt.');
    expect(errorMessage(undefined)).toBe('Váratlan hiba történt.');
  });

  it('0-s státusznál (hálózati hiba) jelzi, hogy a szerver nem érhető el', () => {
    expect(errorMessage(httpError(0))).toBe('A szerver nem érhető el.');
  });

  it('validációs hibáknál a detailt és a mezőhibákat is felsorolja', () => {
    const error = httpError(400, {
      detail: 'Hibás adatok',
      errors: { prefix: 'kötelező', 'items[0].name': 'nem lehet üres' },
    });

    expect(errorMessage(error)).toBe('Hibás adatok (prefix: kötelező; items[0].name: nem lehet üres)');
  });

  it('mezőhibáknál detail hiányában alapértelmezett szöveget használ', () => {
    const error = httpError(400, { errors: { currency: 'ismeretlen' } });

    expect(errorMessage(error)).toBe('Érvénytelen kérés (currency: ismeretlen)');
  });

  it('üres errors objektumnál a detailt adja vissza', () => {
    expect(errorMessage(httpError(400, { detail: 'Hibás kérés', errors: {} }))).toBe('Hibás kérés');
  });

  it('Számlázz.hu hibakóddal előtagolja az üzenetet', () => {
    const error = httpError(502, { detail: 'Érvénytelen agent kulcs', szamlazzErrorCode: 3 });

    expect(errorMessage(error)).toBe('Számlázz.hu hiba (3): Érvénytelen agent kulcs');
  });

  it('a 0-s Számlázz.hu hibakódot is megjeleníti', () => {
    const error = httpError(502, { detail: 'Ismeretlen hiba', szamlazzErrorCode: 0 });

    expect(errorMessage(error)).toBe('Számlázz.hu hiba (0): Ismeretlen hiba');
  });

  it('csak detail esetén a detailt adja vissza', () => {
    expect(errorMessage(httpError(404, { detail: 'A nyugta nem található' }))).toBe('A nyugta nem található');
  });

  it('értelmezhető törzs nélkül a HTTP státuszt mutatja', () => {
    expect(errorMessage(httpError(500))).toBe('Hiba történt (HTTP 500).');
    expect(errorMessage(httpError(503, {}))).toBe('Hiba történt (HTTP 503).');
  });
});
