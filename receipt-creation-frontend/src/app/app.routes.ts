import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadChildren: () => import('./modules/receipt/receipt.routes').then((m) => m.RECEIPT_ROUTES),
  },
  { path: '**', redirectTo: '' },
];
