import { registerLocaleData } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, TestRequest, provideHttpClientTesting } from '@angular/common/http/testing';
import localeHu from '@angular/common/locales/hu';
import { Component, LOCALE_ID } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter, withComponentInputBinding } from '@angular/router';
import { MatPaginatorIntl } from '@angular/material/paginator';
import { RouterTestingHarness } from '@angular/router/testing';

import { HuPaginatorIntl } from '../../../../shared/config/hu-paginator-intl';

import { Page, ReceiptSummary } from '../../models/receipt.model';
import { ReceiptListState } from '../../services/receipt-list-state';
import { ReceiptListComponent } from './receipt-list.component';

registerLocaleData(localeHu);

@Component({ template: 'részletek' })
class DetailStubComponent {}

const RECEIPTS: ReceiptSummary[] = [
  { id: 1, receiptNumber: 'NYGT-2026-1', issueDate: '2026-11-30', netTotal: 1000, grossTotal: 1270, currency: 'HUF' },
  { id: 2, receiptNumber: 'NYGT-2026-2', issueDate: '2026-12-01', netTotal: 10, grossTotal: 12.7, currency: 'EUR' },
];

const DEFAULT_PARAMS = 'page=0&size=10&sort=issueDate&direction=desc';

function page(content: ReceiptSummary[], totalElements = content.length, pageIndex = 0, size = 10): Page<ReceiptSummary> {
  return { content, page: pageIndex, size, totalElements, totalPages: Math.ceil(totalElements / size) };
}

describe('ReceiptListComponent', () => {
  let harness: RouterTestingHarness;
  let httpTesting: HttpTestingController;
  let el: HTMLElement;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter(
          [
            { path: '', component: ReceiptListComponent },
            { path: 'receipts/:id', component: DetailStubComponent },
          ],
          withComponentInputBinding(),
        ),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: LOCALE_ID, useValue: 'hu' },
        { provide: MatPaginatorIntl, useClass: HuPaginatorIntl },
      ],
    });
    httpTesting = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
  });

  afterEach(() => httpTesting.verify());

  async function openList(url = '/'): Promise<void> {
    await harness.navigateByUrl(url, ReceiptListComponent);
    el = harness.routeNativeElement!;
  }

  function expectList(params = DEFAULT_PARAMS): TestRequest {
    const req = httpTesting.expectOne((r) => r.url === '/api/receipts');
    expect(req.request.method).toBe('GET');
    expect(req.request.urlWithParams).toBe(`/api/receipts?${params}`);
    return req;
  }

  async function respond(body: object, status = 200, params = DEFAULT_PARAMS): Promise<void> {
    const req = expectList(params);
    if (status === 200) {
      req.flush(body);
    } else {
      req.flush(body, { status, statusText: 'Error' });
    }
    await harness.fixture.whenStable();
  }

  async function expectUrl(path: string): Promise<void> {
    await vi.waitFor(() => expect(TestBed.inject(Router).url).toBe(path));
    harness.detectChanges();
  }

  function clickNext(): void {
    (el.querySelector('button.mat-mdc-paginator-navigation-next') as HTMLButtonElement).click();
  }

  it('betöltés közben spinnert mutat', async () => {
    await openList();
    expect(el.querySelector('mat-spinner')).toBeTruthy();
    expectList().flush(page([]));
  });

  it('megjeleníti a nyugtákat a kötelező oszlopokkal', async () => {
    await openList();
    await respond(page(RECEIPTS));

    const headers = Array.from(el.querySelectorAll('th')).map((th) => th.textContent?.trim());
    expect(headers).toEqual(['Nyugtaszám', 'Keltezés', 'Nettó összesen', 'Bruttó összesen']);

    const rows = el.querySelectorAll('tr.mat-mdc-row');
    expect(rows.length).toBe(2);
    const firstRow = rows[0].textContent ?? '';
    expect(firstRow).toContain('NYGT-2026-1');
    expect(firstRow).toContain('2026. 11. 30.');
    expect(firstRow).toContain('Ft');
    expect(rows[1].textContent).toContain('EUR');
    expect(el.querySelector('mat-spinner')).toBeNull();
  });

  it('üres listánál üzenetet mutat', async () => {
    await openList();
    await respond(page([]));
    expect(el.textContent).toContain('Még nincs nyugta.');
  });

  it('hiba esetén a backend üzenetét mutatja', async () => {
    await openList();
    await respond({ detail: 'Adatbázis nem elérhető' }, 500);
    expect(el.querySelector('.error-box')?.textContent).toContain('Adatbázis nem elérhető');
  });

  it('a lapozó a backend összes elemszámát mutatja', async () => {
    await openList();
    await respond(page(RECEIPTS, 25));
    expect(el.querySelector('.mat-mdc-paginator-range-label')?.textContent).toContain('25');
  });

  describe('állapot az URL-ben', () => {
    it('lapozáskor az URL-be írja az oldalt, és a backendtől kéri', async () => {
      await openList();
      await respond(page(RECEIPTS, 25));

      clickNext();
      await expectUrl('/?page=1');

      await respond(page([RECEIPTS[0]], 25, 1), 200, 'page=1&size=10&sort=issueDate&direction=desc');
      expect(el.querySelectorAll('tr.mat-mdc-row').length).toBe(1);
    });

    it('rendezéskor az URL-be írja a rendezést, és az első oldalra ugrik', async () => {
      await openList('/?page=1');
      await respond(page(RECEIPTS, 25, 1), 200, 'page=1&size=10&sort=issueDate&direction=desc');

      const grossHeader = Array.from(el.querySelectorAll('th')).find((th) => th.textContent?.includes('Bruttó'));
      (grossHeader as HTMLElement).click();
      await expectUrl('/?sort=grossTotal&direction=asc');

      await respond(page(RECEIPTS, 25), 200, 'page=0&size=10&sort=grossTotal&direction=asc');
    });

    it('az URL paramétereiből tölti be a listát (visszalépés, frissítés)', async () => {
      await openList('/?page=2&size=5&sort=netTotal&direction=asc');
      await respond(page(RECEIPTS, 12, 2, 5), 200, 'page=2&size=5&sort=netTotal&direction=asc');

      expect(el.querySelector('.mat-mdc-paginator-range-label')?.textContent).toContain('11 – 12 / 12');
      expect(el.querySelector('th[aria-sort="ascending"]')?.textContent).toContain('Nettó');
    });

    it('érvénytelen URL paraméterek helyett az alapértelmezést használja', async () => {
      await openList('/?page=-1&size=7&sort=hack&direction=up');
      await respond(page(RECEIPTS));
    });

    it('üres listánál a tartományon túli oldalról az első oldalra (tiszta URL) ugrik', async () => {
      await openList('/?page=5&sort=grossTotal');
      expectList('page=5&size=10&sort=grossTotal&direction=desc').flush(page([], 0, 5));

      await expectUrl('/?sort=grossTotal');
      await respond(page([]), 200, 'page=0&size=10&sort=grossTotal&direction=desc');
      expect(el.textContent).toContain('Még nincs nyugta.');
    });

    it('tartományon túli oldalról az utolsó létező oldalra ugrik', async () => {
      await openList('/?page=99');
      expectList('page=99&size=10&sort=issueDate&direction=desc').flush(page([], 12, 99));

      await expectUrl('/?page=1');
      await respond(page([RECEIPTS[0]], 12, 1), 200, 'page=1&size=10&sort=issueDate&direction=desc');
      expect(el.querySelectorAll('tr.mat-mdc-row').length).toBe(1);
    });

    it('megjegyzi az utolsó lista állapotot a "Vissza a listához" linkekhez', async () => {
      await openList('/?page=1&sort=grossTotal');
      await respond(page(RECEIPTS, 25, 1), 200, 'page=1&size=10&sort=grossTotal&direction=desc');

      expect(TestBed.inject(ReceiptListState).queryParams()).toEqual({ page: 1, sort: 'grossTotal' });
    });

    it('a részletekről a megjegyzett állapottal visszatérve ugyanazt az oldalt mutatja', async () => {
      await openList('/?page=1');
      await respond(page(RECEIPTS, 25, 1), 200, 'page=1&size=10&sort=issueDate&direction=desc');

      (el.querySelector('tr.mat-mdc-row') as HTMLElement).click();
      await expectUrl('/receipts/1');

      const queryParams = TestBed.inject(ReceiptListState).queryParams();
      await harness.navigate(['/'], { queryParams }, ReceiptListComponent);
      expect(TestBed.inject(Router).url).toBe('/?page=1');
      el = harness.routeNativeElement!;
      await respond(page(RECEIPTS, 25, 1), 200, 'page=1&size=10&sort=issueDate&direction=desc');
      expect(el.querySelector('.mat-mdc-paginator-range-label')?.textContent).toContain('11 – 20 / 25');
    });
  });

  describe('hiba lapozás közben', () => {
    it('nem mutatja az előző oldal sorait, de a lapozó használható marad', async () => {
      await openList();
      await respond(page(RECEIPTS, 25));

      clickNext();
      await expectUrl('/?page=1');
      await respond({ detail: 'Időtúllépés' }, 504, 'page=1&size=10&sort=issueDate&direction=desc');

      expect(el.querySelector('.error-box')?.textContent).toContain('Időtúllépés');
      expect(el.querySelectorAll('tr.mat-mdc-row').length).toBe(0);
      expect(el.querySelector('.mat-mdc-paginator-range-label')?.textContent).toContain('11 – 20 / 25');
      const previous = el.querySelector('button.mat-mdc-paginator-navigation-previous') as HTMLButtonElement;
      expect(previous.disabled).toBe(false);

      previous.click();
      await expectUrl('/');
      await respond(page(RECEIPTS, 25));
      expect(el.querySelector('.error-box')).toBeNull();
      expect(el.querySelectorAll('tr.mat-mdc-row').length).toBe(2);
    });
  });

  it('sorra kattintva a részletekre navigál', async () => {
    await openList();
    await respond(page(RECEIPTS));

    (el.querySelectorAll('tr.mat-mdc-row')[1] as HTMLElement).click();

    await expectUrl('/receipts/2');
  });

  it('Enter billentyűre is a részletekre navigál', async () => {
    await openList();
    await respond(page(RECEIPTS));

    el.querySelector('tr.mat-mdc-row')!.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter' }));

    await expectUrl('/receipts/1');
  });
});
