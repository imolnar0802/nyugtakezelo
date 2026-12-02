import { registerLocaleData } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import localeHu from '@angular/common/locales/hu';
import { LOCALE_ID } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { ReceiptDetail } from '../../models/receipt.model';
import { ReceiptListState } from '../../services/receipt-list-state';
import { ReceiptDetailComponent } from './receipt-detail.component';

registerLocaleData(localeHu);

const RECEIPT: ReceiptDetail = {
  id: 5,
  receiptNumber: 'NYGT-2026-5',
  szamlazzId: 123456,
  callId: 'call-abc',
  type: 'NY',
  reversed: false,
  reversedReceiptNumber: null,
  issueDate: '2026-12-01',
  prefix: 'NYGT',
  paymentMethod: 'készpénz',
  currency: 'HUF',
  exchangeBank: null,
  exchangeRate: null,
  comment: 'Teszt megjegyzés',
  testMode: true,
  netTotal: 2000,
  vatTotal: 540,
  grossTotal: 2540,
  items: [
    { name: 'Kávé', quantity: 2, unit: 'db', netUnitPrice: 500, vatRate: '27', netAmount: 1000, vatAmount: 270, grossAmount: 1270 },
    { name: 'Tea', quantity: 1, unit: 'db', netUnitPrice: 1000, vatRate: '27', netAmount: 1000, vatAmount: 270, grossAmount: 1270 },
  ],
  vatSummaries: [{ vatRate: '27', netAmount: 2000, vatAmount: 540, grossAmount: 2540 }],
  hasPdf: true,
  createdAt: '2026-12-01T10:15:00Z',
};

describe('ReceiptDetailComponent', () => {
  let fixture: ComponentFixture<ReceiptDetailComponent>;
  let httpTesting: HttpTestingController;
  let el: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ReceiptDetailComponent],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: LOCALE_ID, useValue: 'hu' },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ReceiptDetailComponent);
    httpTesting = TestBed.inject(HttpTestingController);
    el = fixture.nativeElement;
    fixture.componentRef.setInput('id', '5');
    fixture.detectChanges();
  });

  afterEach(() => httpTesting.verify());

  async function respond(body: object, status = 200): Promise<void> {
    const req = httpTesting.expectOne('/api/receipts/5');
    expect(req.request.method).toBe('GET');
    if (status === 200) {
      req.flush(body);
    } else {
      req.flush(body, { status, statusText: 'Error' });
    }
    await fixture.whenStable();
  }

  it('betöltés közben spinnert mutat', () => {
    expect(el.querySelector('mat-spinner')).toBeTruthy();
    httpTesting.expectOne('/api/receipts/5').flush(RECEIPT);
  });

  it('megjeleníti az alapadatokat', async () => {
    await respond(RECEIPT);

    expect(el.querySelector('h1')?.textContent).toContain('NYGT-2026-5');
    expect(el.querySelector('h1')?.textContent).toContain('teszt');
    const fields = el.querySelector('.fields')?.textContent ?? '';
    for (const value of ['NYGT', 'készpénz', 'HUF', '123456', 'call-abc', 'Teszt megjegyzés', 'Nyugta', '2026. 12. 01.']) {
      expect(fields).toContain(value);
    }
  });

  it('megjeleníti a tételeket, az ÁFA-összesítőt és a végösszegeket', async () => {
    await respond(RECEIPT);

    const tables = el.querySelectorAll('table');
    expect(tables.length).toBe(2);
    const itemRows = tables[0].querySelectorAll('tr.mat-mdc-row');
    expect(itemRows.length).toBe(2);
    expect(itemRows[0].textContent).toContain('Kávé');
    expect(itemRows[0].textContent).toContain('27%');
    expect(tables[1].querySelectorAll('tr.mat-mdc-row').length).toBe(1);

    const totals = el.querySelector('.totals')?.textContent?.replace(/\s/g, ' ') ?? '';
    expect(totals).toMatch(/2\s000 Ft/);
    expect(totals).toMatch(/540 Ft/);
    expect(totals).toMatch(/2\s540 Ft/);
  });

  it('PDF linket mutat, ha van tárolt PDF', async () => {
    await respond(RECEIPT);
    const pdf = Array.from(el.querySelectorAll('a')).find((a) => a.textContent?.includes('PDF'));
    expect(pdf?.getAttribute('href')).toBe('/api/receipts/5/pdf');
  });

  it('nem mutat PDF linket, ha nincs PDF', async () => {
    await respond({ ...RECEIPT, hasPdf: false });
    expect(Array.from(el.querySelectorAll('a')).some((a) => a.textContent?.includes('PDF'))).toBe(false);
  });

  it('devizás és sztornózott nyugtánál a kiegészítő mezőket is mutatja', async () => {
    await respond({
      ...RECEIPT,
      currency: 'EUR',
      exchangeBank: 'MNB',
      exchangeRate: 395.5,
      reversed: true,
      type: 'SN',
      reversedReceiptNumber: 'NYGT-2026-4',
      szamlazzId: null,
    });

    expect(el.querySelector('h1')?.textContent).toContain('sztornózott');
    const fields = el.querySelector('.fields')?.textContent ?? '';
    expect(fields).toContain('Sztornó nyugta');
    expect(fields).toContain('MNB');
    expect(fields).toContain('395,5');
    expect(fields).toContain('NYGT-2026-4');
    expect(fields).toContain('lokális teszt adat');
  });

  it('hiba esetén a backend üzenetét mutatja', async () => {
    await respond({ detail: 'A nyugta nem található' }, 404);
    expect(el.querySelector('.error-box')?.textContent).toContain('A nyugta nem található');
  });

  it('a "Vissza a listához" link a lista megjegyzett lapozási/rendezési állapotára mutat', async () => {
    TestBed.inject(ReceiptListState).queryParams.set({ page: 2, sort: 'grossTotal' });
    await respond(RECEIPT);

    const back = Array.from(el.querySelectorAll('a')).find((a) => a.textContent?.includes('Vissza a listához'));
    expect(back?.getAttribute('href')).toBe('/?page=2&sort=grossTotal');
  });
});
