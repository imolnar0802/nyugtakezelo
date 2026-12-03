import { HttpErrorResponse, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { CreateReceiptRequest, CreateReceiptResult, Page, ReceiptDetail, ReceiptSummary } from '../models/receipt.model';
import { ReceiptService } from './receipt.service';

const SUMMARIES: ReceiptSummary[] = [
  { id: 1, receiptNumber: 'NYGT-2026-1', issueDate: '2026-11-30', netTotal: 1000, grossTotal: 1270, currency: 'HUF' },
];

const DETAIL = {
  id: 7,
  receiptNumber: 'NYGT-2026-7',
  items: [],
  vatSummaries: [],
} as unknown as ReceiptDetail;

const CREATE_REQUEST: CreateReceiptRequest = {
  callId: 'call-1',
  prefix: 'NYGT',
  paymentMethod: 'készpénz',
  currency: 'HUF',
  exchangeBank: null,
  exchangeRate: null,
  comment: null,
  items: [{ name: 'Kávé', quantity: 2, unit: 'db', netUnitPrice: 500, vatRate: '27' }],
};

describe('ReceiptService', () => {
  let service: ReceiptService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ReceiptService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpTesting.verify());

  it('list(): GET /api/receipts a lapozási és rendezési paraméterekkel, és visszaadja az oldalt', () => {
    const page: Page<ReceiptSummary> = { content: SUMMARIES, page: 1, size: 5, totalElements: 6, totalPages: 2 };
    let result: Page<ReceiptSummary> | undefined;
    service.list({ page: 1, size: 5, sort: 'grossTotal', direction: 'asc' }).subscribe((r) => (result = r));

    const req = httpTesting.expectOne((r) => r.url === '/api/receipts');
    expect(req.request.method).toBe('GET');
    expect(req.request.body).toBeNull();
    expect(req.request.urlWithParams).toBe('/api/receipts?page=1&size=5&sort=grossTotal&direction=asc');
    req.flush(page);

    expect(result).toEqual(page);
  });

  it('get(): GET /api/receipts/{id} és visszaadja a részleteket', () => {
    let result: ReceiptDetail | undefined;
    service.get(7).subscribe((r) => (result = r));

    const req = httpTesting.expectOne('/api/receipts/7');
    expect(req.request.method).toBe('GET');
    req.flush(DETAIL);

    expect(result).toEqual(DETAIL);
  });

  it('create(): POST /api/receipts a kérés törzsével, és visszaadja a létrejött nyugtát', () => {
    let result: CreateReceiptResult | undefined;
    service.create(CREATE_REQUEST).subscribe((r) => (result = r));

    const req = httpTesting.expectOne('/api/receipts');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(CREATE_REQUEST);
    req.flush(DETAIL, { status: 201, statusText: 'Created' });

    expect(result).toEqual({ receipt: DETAIL, created: true });
  });

  it('create(): 200-as válasznál jelzi, hogy a nyugta már létezett', () => {
    let result: CreateReceiptResult | undefined;
    service.create(CREATE_REQUEST).subscribe((r) => (result = r));

    httpTesting.expectOne('/api/receipts').flush(DETAIL, { status: 200, statusText: 'OK' });

    expect(result).toEqual({ receipt: DETAIL, created: false });
  });

  it('hiba esetén HttpErrorResponse-t ad tovább a ProblemDetail törzzsel', () => {
    let error: HttpErrorResponse | undefined;
    service.get(99).subscribe({ error: (e) => (error = e) });

    httpTesting
      .expectOne('/api/receipts/99')
      .flush({ status: 404, detail: 'A nyugta nem található' }, { status: 404, statusText: 'Not Found' });

    expect(error).toBeInstanceOf(HttpErrorResponse);
    expect(error?.status).toBe(404);
    expect(error?.error.detail).toBe('A nyugta nem található');
  });

  it('create() hibánál a Számlázz.hu hibakódot is továbbadja', () => {
    let error: HttpErrorResponse | undefined;
    service.create(CREATE_REQUEST).subscribe({ error: (e) => (error = e) });

    httpTesting
      .expectOne('/api/receipts')
      .flush({ detail: 'Érvénytelen agent kulcs', szamlazzErrorCode: 3 }, { status: 502, statusText: 'Bad Gateway' });

    expect(error?.status).toBe(502);
    expect(error?.error.szamlazzErrorCode).toBe(3);
  });

  it('pdfUrl(): a PDF letöltési útvonalát adja HTTP hívás nélkül', () => {
    expect(service.pdfUrl(7)).toBe('/api/receipts/7/pdf');
  });
});
