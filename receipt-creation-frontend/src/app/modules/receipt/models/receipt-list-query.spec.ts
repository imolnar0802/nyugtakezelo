import { DEFAULT_LIST_QUERY, parseListQuery, toQueryParams } from './receipt-list-query';

describe('parseListQuery', () => {
  it('üres paraméterekből az alapértelmezést adja', () => {
    expect(parseListQuery({})).toEqual(DEFAULT_LIST_QUERY);
    expect(parseListQuery({ page: null, size: null, sort: null, direction: null })).toEqual(DEFAULT_LIST_QUERY);
  });

  it('érvényes paramétereket átvesz', () => {
    expect(parseListQuery({ page: '3', size: '25', sort: 'grossTotal', direction: 'asc' })).toEqual({
      page: 3,
      size: 25,
      sort: 'grossTotal',
      direction: 'asc',
    });
  });

  it.each([
    ['page', { page: '-1' }],
    ['page', { page: '1.5' }],
    ['page', { page: 'abc' }],
    ['size', { size: '7' }],
    ['size', { size: '1000' }],
    ['sort', { sort: 'id' }],
    ['direction', { direction: 'up' }],
  ])('érvénytelen %s helyett alapértelmezést használ: %o', (_field, params) => {
    expect(parseListQuery(params)).toEqual(DEFAULT_LIST_QUERY);
  });
});

describe('toQueryParams', () => {
  it('az alapállapotból üres paramétert ad (tiszta URL)', () => {
    expect(toQueryParams(DEFAULT_LIST_QUERY)).toEqual({});
  });

  it('csak az alapértelmezéstől eltérő értékeket adja', () => {
    expect(toQueryParams({ ...DEFAULT_LIST_QUERY, page: 2, sort: 'netTotal' })).toEqual({ page: 2, sort: 'netTotal' });
  });

  it('parseListQuery-vel oda-vissza alakítva az eredetit adja', () => {
    const query = { page: 4, size: 5, sort: 'receiptNumber', direction: 'asc' } as const;
    const params = Object.fromEntries(Object.entries(toQueryParams(query)).map(([k, v]) => [k, String(v)]));
    expect(parseListQuery(params)).toEqual(query);
  });
});
