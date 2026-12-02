import { Routes } from '@angular/router';

export const RECEIPT_ROUTES: Routes = [
  {
    path: '',
    pathMatch: 'full',
    title: 'Nyugták',
    loadComponent: () =>
      import('./components/receipt-list/receipt-list.component').then(
        (m) => m.ReceiptListComponent,
      ),
  },
  {
    path: 'receipts/new',
    title: 'Új nyugta',
    loadComponent: () =>
      import('./components/receipt-form/receipt-form.component').then(
        (m) => m.ReceiptFormComponent,
      ),
  },
  {
    path: 'receipts/:id',
    title: 'Nyugta részletei',
    loadComponent: () =>
      import('./components/receipt-detail/receipt-detail.component').then(
        (m) => m.ReceiptDetailComponent,
      ),
  },
];
