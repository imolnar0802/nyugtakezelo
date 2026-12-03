import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';

import {
  CreateReceiptRequest,
  CreateReceiptResult,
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

  /** 201: új nyugta; 200: ugyanazzal a hívásazonosítóval már létezett (a saját DB-ben vagy a Számlázz.hu-n). */
  create(request: CreateReceiptRequest): Observable<CreateReceiptResult> {
    return this.http
      .post<ReceiptDetail>(this.baseUrl, request, { observe: 'response' })
      .pipe(map((response) => ({ receipt: response.body!, created: response.status === 201 })));
  }

  pdfUrl(id: number): string {
    return `${this.baseUrl}/${id}/pdf`;
  }
}
