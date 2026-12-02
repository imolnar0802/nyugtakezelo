import { MatPaginatorIntl } from '@angular/material/paginator';
import { TestBed } from '@angular/core/testing';

import { HuPaginatorIntl } from './hu-paginator-intl';

describe('HuPaginatorIntl', () => {
  let intl: HuPaginatorIntl;

  beforeEach(() => {
    intl = new HuPaginatorIntl();
  });

  it('magyar feliratokat ad a lapozó gombjaihoz', () => {
    expect(intl.itemsPerPageLabel).toBe('Oldalanként:');
    expect(intl.nextPageLabel).toBe('Következő oldal');
    expect(intl.previousPageLabel).toBe('Előző oldal');
    expect(intl.firstPageLabel).toBe('Első oldal');
    expect(intl.lastPageLabel).toBe('Utolsó oldal');
  });

  it.each([
    [0, 10, 25, '1 – 10 / 25'],
    [1, 10, 25, '11 – 20 / 25'],
    [2, 10, 25, '21 – 25 / 25'],
    [0, 5, 3, '1 – 3 / 3'],
    [0, 10, 10, '1 – 10 / 10'],
  ])('oldal=%i, méret=%i, összes=%i → "%s"', (page, pageSize, length, expected) => {
    expect(intl.getRangeLabel(page, pageSize, length)).toBe(expected);
  });

  it.each([
    [5, 10, 12, '51 – 60 / 12'],
    [1, 10, 10, '11 – 20 / 10'],
  ])('tartományon túli oldalnál nem ad fordított tartományt: oldal=%i, méret=%i, összes=%i → "%s"', (page, pageSize, length, expected) => {
    expect(intl.getRangeLabel(page, pageSize, length)).toBe(expected);
  });

  it('üres listánál "0 / 0"-t ad', () => {
    expect(intl.getRangeLabel(0, 10, 0)).toBe('0 / 0');
  });

  it('0-s oldalméretnél "0 / összes"-t ad', () => {
    expect(intl.getRangeLabel(0, 0, 25)).toBe('0 / 25');
  });

  it('MatPaginatorIntl-ként regisztrálva a lapozó ezt kapja', () => {
    TestBed.configureTestingModule({
      providers: [{ provide: MatPaginatorIntl, useClass: HuPaginatorIntl }],
    });

    const injected = TestBed.inject(MatPaginatorIntl);
    expect(injected).toBeInstanceOf(HuPaginatorIntl);
    expect(injected.getRangeLabel(0, 10, 25)).toBe('1 – 10 / 25');
  });
});
