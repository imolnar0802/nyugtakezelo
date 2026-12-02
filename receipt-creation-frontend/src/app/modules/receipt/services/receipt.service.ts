import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import {
  CreateReceiptRequest,
  Page,
  ReceiptDetail,
  ReceiptListQuery,
  ReceiptSummary,
} from '../models/receipt.model';

@Injectable({ providedIn: 'root' })
export class ReceiptService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/receipts';

  list(query: ReceiptListQuery): Observable<Page<ReceiptSummary>> {
    const params = new HttpParams()
      .set('page', query.page)
      .set('size', query.size)
      .set('sort', query.sort)
      .set('direction', query.direction);
    return this.http.get<Page<ReceiptSummary>>(this.baseUrl, { params });
  }

  get(id: number): Observable<ReceiptDetail> {
    return this.http.get<ReceiptDetail>(`${this.baseUrl}/${id}`);
  }

  create(request: CreateReceiptRequest): Observable<ReceiptDetail> {
    return this.http.post<ReceiptDetail>(this.baseUrl, request);
  }

  pdfUrl(id: number): string {
    return `${this.baseUrl}/${id}/pdf`;
  }
}
