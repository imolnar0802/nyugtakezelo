import { Injectable, signal } from '@angular/core';
import { Params } from '@angular/router';

@Injectable({ providedIn: 'root' })
export class ReceiptListState {
  readonly queryParams = signal<Params>({});
}
