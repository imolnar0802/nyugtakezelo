import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, input } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTableModule } from '@angular/material/table';
import { RouterLink } from '@angular/router';

import { AmountPipe } from '../../../../shared/pipe/amount.pipe';
import { errorMessage } from '../../../../shared/function/http-error';
import { ReceiptListState } from '../../services/receipt-list-state';
import { ReceiptService } from '../../services/receipt.service';

@Component({
  selector: 'app-receipt-detail',
  imports: [
    DatePipe,
    DecimalPipe,
    RouterLink,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
    MatTableModule,
    AmountPipe,
  ],
  templateUrl: './receipt-detail.component.html',
  styleUrl: './receipt-detail.component.scss',
})
export class ReceiptDetailComponent {
  readonly id = input.required<string>();

  private readonly receiptService = inject(ReceiptService);

  protected readonly listQueryParams = inject(ReceiptListState).queryParams;

  protected readonly receipt = rxResource({
    params: () => Number(this.id()),
    stream: ({ params: id }) => this.receiptService.get(id),
  });
  protected readonly itemColumns = [
    'name',
    'quantity',
    'netUnitPrice',
    'vatRate',
    'netAmount',
    'vatAmount',
    'grossAmount',
  ];
  protected readonly vatColumns = ['vatRate', 'netAmount', 'vatAmount', 'grossAmount'];
  protected readonly errorMessage = errorMessage;

  protected pdfUrl(id: number): string {
    return this.receiptService.pdfUrl(id);
  }

  protected vatLabel(rate: string): string {
    return /^\d+(\.\d+)?$/.test(rate) ? `${rate}%` : rate;
  }
}
