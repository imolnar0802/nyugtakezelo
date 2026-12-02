import { formatNumber } from '@angular/common';
import { LOCALE_ID, Pipe, PipeTransform, inject } from '@angular/core';

import { isForint } from '../function/currency';

@Pipe({ name: 'amount' })
export class AmountPipe implements PipeTransform {
  private readonly locale = inject(LOCALE_ID);

  transform(value: number | null | undefined, currency: string | null | undefined): string {
    if (value == null) {
      return '–';
    }
    const forint = isForint(currency);
    const formatted = formatNumber(value, this.locale, forint ? '1.0-0' : '1.2-2');
    return `${formatted} ${forint ? 'Ft' : (currency ?? '')}`.trim();
  }
}
