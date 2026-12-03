import { registerLocaleData } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import localeHu from '@angular/common/locales/hu';
import { LOCALE_ID } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MatSelect } from '@angular/material/select';
import { MatSnackBar } from '@angular/material/snack-bar';
import { By } from '@angular/platform-browser';
import { Router, provideRouter } from '@angular/router';

import { CreateReceiptRequest } from '../../models/receipt.model';
import { ReceiptListState } from '../../services/receipt-list-state';
import { ReceiptFormComponent } from './receipt-form.component';

registerLocaleData(localeHu);

describe('ReceiptFormComponent', () => {
  let fixture: ComponentFixture<ReceiptFormComponent>;
  let component: ReceiptFormComponent;
  let httpTesting: HttpTestingController;
  let snackBar: { open: ReturnType<typeof vi.fn> };
  let navigate: ReturnType<typeof vi.spyOn>;

  beforeEach(async () => {
    snackBar = { open: vi.fn() };

    await TestBed.configureTestingModule({
      imports: [ReceiptFormComponent],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: LOCALE_ID, useValue: 'hu' },
        { provide: MatSnackBar, useValue: snackBar },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ReceiptFormComponent);
    component = fixture.componentInstance;
    httpTesting = TestBed.inject(HttpTestingController);
    navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    await fixture.whenStable();
  });

  afterEach(() => httpTesting.verify());

  const form = () => component['form'];

  function fillValid(): void {
    form().patchValue({ prefix: 'NYGT', comment: '  megjegyzés  ' });
    form().controls.items.at(0).patchValue({ name: '  Kávé  ', quantity: 2, netUnitPrice: 500, vatRate: '27' });
  }

  it('alapértelmezésben egy tétellel és érvénytelen állapotban indul', () => {
    expect(component.items.length).toBe(1);
    expect(form().controls.paymentMethod.value).toBe('készpénz');
    expect(form().controls.currency.value).toBe('HUF');
    expect(form().invalid).toBe(true);
  });

  it('érvénytelen űrlapnál nem küld kérést, és minden mezőt érintettnek jelöl', () => {
    component['submit']();

    httpTesting.expectNone('/api/receipts');
    expect(form().touched).toBe(true);
  });

  it('az előtagot nagybetűsre alakítja és formátumát ellenőrzi', () => {
    form().controls.prefix.setValue('ab1');
    component['uppercasePrefix']();
    expect(form().controls.prefix.value).toBe('AB1');
    expect(form().controls.prefix.valid).toBe(true);

    form().controls.prefix.setValue('ABCDEF');
    expect(form().controls.prefix.hasError('pattern')).toBe(true);
  });

  it('tételt lehet hozzáadni és törölni, de az utolsót nem', () => {
    component['addItem']();
    expect(component.items.length).toBe(2);

    component['removeItem'](1);
    expect(component.items.length).toBe(1);

    component['removeItem'](0);
    expect(component.items.length).toBe(1);
  });

  it('a gombokkal is kezelhetők a tételsorok', async () => {
    const el: HTMLElement = fixture.nativeElement;
    const addButton = Array.from(el.querySelectorAll('button')).find((b) => b.textContent?.includes('Új tétel'))!;
    addButton.click();
    await fixture.whenStable();

    expect(el.querySelectorAll('.item-row').length).toBe(2);
    const deleteButtons = el.querySelectorAll<HTMLButtonElement>('button[aria-label="Tétel törlése"]');
    expect(deleteButtons[0].disabled).toBe(false);
  });

  it('kiszámolja a tételek és az összesen előnézeti összegeit', async () => {
    fillValid();
    component['addItem']();
    component.items.at(1).patchValue({ name: 'Tea', quantity: 1, netUnitPrice: 100, vatRate: '5' });
    await fixture.whenStable();

    expect(component['itemAmounts']()).toEqual([
      { net: 1000, vat: 270, gross: 1270 },
      { net: 100, vat: 5, gross: 105 },
    ]);
    expect(component['totals']()).toEqual({ net: 1100, vat: 275, gross: 1375 });
  });

  it('devizás pénznemnél kötelező a devizabank és az árfolyam', async () => {
    fillValid();
    form().controls.exchangeBank.setValue('');
    form().controls.currency.setValue('EUR');
    await fixture.whenStable();

    expect(component['foreign']()).toBe(true);
    expect(form().controls.exchangeBank.hasError('required')).toBe(true);
    expect(form().controls.exchangeRate.hasError('required')).toBe(true);
    expect(fixture.nativeElement.textContent).toContain('Árfolyam');

    form().controls.currency.setValue('HUF');
    expect(form().controls.exchangeBank.valid).toBe(true);
    expect(form().controls.exchangeRate.valid).toBe(true);
  });

  it('érvényes űrlapnál elküldi a kérést, majd a részletekre navigál', () => {
    fillValid();
    component['submit']();

    expect(component['saving']()).toBe(true);
    const req = httpTesting.expectOne('/api/receipts');
    expect(req.request.method).toBe('POST');
    const body = req.request.body as CreateReceiptRequest;
    expect(body.callId).toBeTruthy();
    expect(body).toEqual({
      callId: body.callId,
      prefix: 'NYGT',
      paymentMethod: 'készpénz',
      currency: 'HUF',
      exchangeBank: null,
      exchangeRate: null,
      comment: 'megjegyzés',
      items: [{ name: 'Kávé', quantity: 2, unit: 'db', netUnitPrice: 500, vatRate: '27' }],
    });

    req.flush({ id: 42, receiptNumber: 'NYGT-2026-42' }, { status: 201, statusText: 'Created' });

    expect(navigate).toHaveBeenCalledWith(['/receipts', 42]);
    expect(snackBar.open).toHaveBeenCalledWith(
      'Nyugta létrehozva: NYGT-2026-42',
      'OK',
      expect.objectContaining({ panelClass: 'snackbar-success' }),
    );
  });

  it('devizás nyugtánál elküldi a devizabankot és az árfolyamot, üres megjegyzést null-ként', () => {
    fillValid();
    form().patchValue({ currency: 'EUR', exchangeBank: 'MNB', exchangeRate: 395.5, comment: '   ' });
    component['submit']();

    const body = httpTesting.expectOne('/api/receipts').request.body as CreateReceiptRequest;
    expect(body.currency).toBe('EUR');
    expect(body.exchangeBank).toBe('MNB');
    expect(body.exchangeRate).toBe(395.5);
    expect(body.comment).toBeNull();
  });

  it('újrapróbálkozáskor ugyanazt a hívásazonosítót küldi (idempotencia)', () => {
    fillValid();
    component['submit']();
    const first = httpTesting.expectOne('/api/receipts');
    const callId = (first.request.body as CreateReceiptRequest).callId;
    first.flush({ detail: 'Hiba' }, { status: 502, statusText: 'Bad Gateway' });

    component['submit']();
    const second = httpTesting.expectOne('/api/receipts');
    expect((second.request.body as CreateReceiptRequest).callId).toBe(callId);
    second.flush({ id: 1, receiptNumber: 'X' }, { status: 201, statusText: 'Created' });
  });

  it('400/422 után új hívásazonosítóval küldi a javított kérést', () => {
    fillValid();
    component['submit']();
    const first = httpTesting.expectOne('/api/receipts');
    const callId = (first.request.body as CreateReceiptRequest).callId;
    first.flush(
      { detail: 'Érvénytelen előtag', szamlazzErrorCode: 337 },
      { status: 422, statusText: 'Unprocessable Content' },
    );

    component['submit']();
    const second = httpTesting.expectOne('/api/receipts');
    expect((second.request.body as CreateReceiptRequest).callId).not.toBe(callId);
    second.flush({ id: 1, receiptNumber: 'X' }, { status: 201, statusText: 'Created' });
  });

  it('200-as válasznál (a nyugta már létezik) az űrlapon marad és hibaüzenetet mutat', () => {
    fillValid();
    component['submit']();
    const first = httpTesting.expectOne('/api/receipts');
    const callId = (first.request.body as CreateReceiptRequest).callId;
    first.flush({ id: 5, receiptNumber: 'NYGT-2026-5' }, { status: 200, statusText: 'OK' });

    expect(navigate).not.toHaveBeenCalled();
    expect(component['saving']()).toBe(false);
    expect(snackBar.open).toHaveBeenCalledWith(
      'Ez a nyugta már létezik: NYGT-2026-5',
      'Bezár',
      expect.objectContaining({ panelClass: 'snackbar-error' }),
    );

    component['submit']();
    const second = httpTesting.expectOne('/api/receipts');
    expect((second.request.body as CreateReceiptRequest).callId).not.toBe(callId);
    second.flush({ id: 6, receiptNumber: 'NYGT-2026-6' }, { status: 201, statusText: 'Created' });
  });

  it('mentés közben nem küld második kérést', () => {
    fillValid();
    component['submit']();
    component['submit']();

    httpTesting
      .expectOne('/api/receipts')
      .flush({ id: 1, receiptNumber: 'X' }, { status: 201, statusText: 'Created' });
  });

  it('hiba esetén hibaüzenetet mutat és újra engedi a mentést', () => {
    fillValid();
    component['submit']();

    httpTesting
      .expectOne('/api/receipts')
      .flush({ detail: 'Érvénytelen agent kulcs', szamlazzErrorCode: 3 }, { status: 502, statusText: 'Bad Gateway' });

    expect(component['saving']()).toBe(false);
    expect(navigate).not.toHaveBeenCalled();
    expect(snackBar.open).toHaveBeenCalledWith(
      'Számlázz.hu hiba (3): Érvénytelen agent kulcs',
      'Bezár',
      expect.objectContaining({ panelClass: 'snackbar-error' }),
    );
  });

  it('409-nél útmutató hibaüzenetet mutat és megtartja a hívásazonosítót', () => {
    fillValid();
    component['submit']();
    const first = httpTesting.expectOne('/api/receipts');
    const callId = (first.request.body as CreateReceiptRequest).callId;
    first.flush(
      { detail: 'A hívásazonosító már létezik', szamlazzErrorCode: 338 },
      { status: 409, statusText: 'Conflict' },
    );

    expect(snackBar.open).toHaveBeenCalledWith(
      expect.stringMatching(
        /^A nyugta valószínűleg már létrejött a Számlázz\.hu-n.*Számlázz\.hu hiba \(338\)/,
      ),
      'Bezár',
      expect.objectContaining({ panelClass: 'snackbar-error' }),
    );

    component['submit']();
    const second = httpTesting.expectOne('/api/receipts');
    expect((second.request.body as CreateReceiptRequest).callId).toBe(callId);
    second.flush({ id: 1, receiptNumber: 'X' }, { status: 201, statusText: 'Created' });
  });

  it('az ÁFA mezőben a rövid alak látszik, a lista a tartalmához igazodik', async () => {
    const vatSelectEl = fixture.debugElement
      .queryAll(By.directive(MatSelect))
      .find((el) => (el.componentInstance as MatSelect).panelClass === 'vat-rate-panel');
    expect(vatSelectEl).toBeDefined();
    expect((vatSelectEl!.componentInstance as MatSelect).panelWidth).toBeNull();

    const valueText = () =>
      (vatSelectEl!.nativeElement as HTMLElement)
        .querySelector('.mat-mdc-select-value-text')
        ?.textContent?.trim();
    expect(valueText()).toBe('27%');

    form().controls.items.at(0).controls.vatRate.setValue('AAM');
    await fixture.whenStable();
    expect(valueText()).toBe('AAM');
  });

  it('a "Vissza a listához" és "Mégse" link a lista megjegyzett állapotára mutat', async () => {
    TestBed.inject(ReceiptListState).queryParams.set({ page: 1, direction: 'asc' });
    await fixture.whenStable();

    const links = Array.from((fixture.nativeElement as HTMLElement).querySelectorAll('a')).filter((a) =>
      /Vissza a listához|Mégse/.test(a.textContent ?? ''),
    );
    expect(links.length).toBe(2);
    for (const link of links) {
      expect(link.getAttribute('href')).toBe('/?page=1&direction=asc');
    }
  });
});
