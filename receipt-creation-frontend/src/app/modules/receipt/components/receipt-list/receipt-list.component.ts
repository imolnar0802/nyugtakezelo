import { DatePipe } from '@angular/common';
import { Component, computed, effect, inject, input, linkedSignal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSortModule, Sort } from '@angular/material/sort';
import { MatTableModule } from '@angular/material/table';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';

import { AmountPipe } from '../../../../shared/pipe/amount.pipe';
import {
  DEFAULT_LIST_QUERY,
  PAGE_SIZE_OPTIONS,
  SORT_FIELDS,
  parseListQuery,
  toQueryParams,
} from '../../models/receipt-list-query';
import { Page, ReceiptListQuery, ReceiptSortField, ReceiptSummary } from '../../models/receipt.model';
import { errorMessage } from '../../../../shared/function/http-error';
import { ReceiptListState } from '../../services/receipt-list-state';
import { ReceiptService } from '../../services/receipt.service';

@Component({
  selector: 'app-receipt-list',
  imports: [
    DatePipe,
    RouterLink,
    MatTableModule,
    MatPaginatorModule,
    MatSortModule,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
    AmountPipe,
  ],
  templateUrl: './receipt-list.component.html',
})
export class ReceiptListComponent {
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly receiptService = inject(ReceiptService);
  private readonly listState = inject(ReceiptListState);

  readonly pageParam = input<string | null>(undefined, { alias: 'page' });
  readonly sizeParam = input<string | null>(undefined, { alias: 'size' });
  readonly sortParam = input<string | null>(undefined, { alias: 'sort' });
  readonly directionParam = input<string | null>(undefined, { alias: 'direction' });

  protected readonly query = computed(
    () =>
      parseListQuery({
        page: this.pageParam(),
        size: this.sizeParam(),
        sort: this.sortParam(),
        direction: this.directionParam(),
      }),
    { equal: (a, b) => a.page === b.page && a.size === b.size && a.sort === b.sort && a.direction === b.direction },
  );

  protected readonly receipts = rxResource({
    params: () => this.query(),
    stream: ({ params }) => this.receiptService.list(params),
  });

  protected readonly lastPage = linkedSignal<Page<ReceiptSummary> | undefined, Page<ReceiptSummary> | undefined>({
    source: () => (this.receipts.hasValue() ? this.receipts.value() : undefined),
    computation: (current, previous) => current ?? previous?.value,
  });
  protected readonly rows = computed(() => (this.receipts.error() ? [] : (this.lastPage()?.content ?? [])));
  protected readonly total = computed(() => this.lastPage()?.totalElements ?? 0);

  protected readonly columns: ReceiptSortField[] = [...SORT_FIELDS];
  protected readonly pageSizeOptions = PAGE_SIZE_OPTIONS;
  protected readonly errorMessage = errorMessage;

  constructor() {
    effect(() => this.listState.queryParams.set(toQueryParams(this.query())));

    effect(() => {
      const page = this.receipts.hasValue() ? this.receipts.value() : undefined;
      if (page && page.content.length === 0 && page.page > 0 && page.page >= page.totalPages) {
        this.navigate({ ...this.query(), page: Math.max(page.totalPages - 1, 0) }, true);
      }
    });
  }

  protected onPage(event: PageEvent): void {
    this.navigate({ ...this.query(), page: event.pageIndex, size: event.pageSize });
  }

  protected onSort(sort: Sort): void {
    const custom = sort.direction !== '';
    this.navigate({
      ...this.query(),
      page: 0,
      sort: custom ? (sort.active as ReceiptSortField) : DEFAULT_LIST_QUERY.sort,
      direction: custom ? (sort.direction as 'asc' | 'desc') : DEFAULT_LIST_QUERY.direction,
    });
  }

  protected open(receipt: ReceiptSummary): void {
    this.router.navigate(['/receipts', receipt.id]);
  }

  private navigate(query: ReceiptListQuery, replaceUrl = false): void {
    this.router.navigate([], { relativeTo: this.route, queryParams: toQueryParams(query), replaceUrl });
  }
}
