import { Params } from '@angular/router';

import { ReceiptListQuery, ReceiptSortField } from './receipt.model';

export const SORT_FIELDS: readonly ReceiptSortField[] = ['receiptNumber', 'issueDate', 'netTotal', 'grossTotal'];
export const PAGE_SIZE_OPTIONS: readonly number[] = [5, 10, 25];
export const DEFAULT_LIST_QUERY: ReceiptListQuery = { page: 0, size: 10, sort: 'issueDate', direction: 'desc' };

export interface ListQueryParams {
  page?: string | null;
  size?: string | null;
  sort?: string | null;
  direction?: string | null;
}

export function parseListQuery(params: ListQueryParams): ReceiptListQuery {
  const page = Number(params.page);
  const size = Number(params.size);
  const sort = params.sort as ReceiptSortField;
  const direction = params.direction;
  return {
    page: Number.isInteger(page) && page >= 0 ? page : DEFAULT_LIST_QUERY.page,
    size: PAGE_SIZE_OPTIONS.includes(size) ? size : DEFAULT_LIST_QUERY.size,
    sort: SORT_FIELDS.includes(sort) ? sort : DEFAULT_LIST_QUERY.sort,
    direction: direction === 'asc' || direction === 'desc' ? direction : DEFAULT_LIST_QUERY.direction,
  };
}

export function toQueryParams(query: ReceiptListQuery): Params {
  const params: Params = {};
  for (const key of Object.keys(DEFAULT_LIST_QUERY) as (keyof ReceiptListQuery)[]) {
    if (query[key] !== DEFAULT_LIST_QUERY[key]) {
      params[key] = query[key];
    }
  }
  return params;
}
