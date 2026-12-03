import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import {
  FormArray,
  FormControl,
  FormGroup,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatTooltipModule } from '@angular/material/tooltip';
import { Router, RouterLink } from '@angular/router';

import { AmountPipe } from '../../../../shared/pipe/amount.pipe';
import {
  CURRENCIES,
  PAYMENT_METHODS,
  UNITS,
  VAT_RATES,
  calculateAmounts,
} from '../../models/receipt-options';
import { CreateReceiptRequest } from '../../models/receipt.model';
import { isForint } from '../../../../shared/function/currency';
import { errorMessage } from '../../../../shared/function/http-error';
import { vatLabel } from '../../../../shared/function/vat';
import { ReceiptListState } from '../../services/receipt-list-state';
import { ReceiptService } from '../../services/receipt.service';

type ItemForm = FormGroup<{
  name: FormControl<string>;
  quantity: FormControl<number | null>;
  unit: FormControl<string>;
  netUnitPrice: FormControl<number | null>;
  vatRate: FormControl<string>;
}>;

@Component({
  selector: 'app-receipt-form',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatIconModule,
    MatTooltipModule,
    AmountPipe,
  ],
  templateUrl: './receipt-form.component.html',
  styleUrl: './receipt-form.component.scss',
})
export class ReceiptFormComponent {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly receiptService = inject(ReceiptService);
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);

  protected readonly listQueryParams = inject(ReceiptListState).queryParams;

  protected readonly paymentMethods = PAYMENT_METHODS;
  protected readonly currencies = CURRENCIES;
  protected readonly vatRates = VAT_RATES;
  protected readonly units = UNITS;

  /**
   * Idempotencia kulcs. Újrapróbálkozáskor (502, időtúllépés) ugyanaz marad, hogy ne jöjjön létre kétszer a nyugta;
   * 400/422 után újat kap, mert ilyenkor biztosan nem jött létre nyugta, a javított adatokkal új kérés megy. Akkor is
   * újat kap, ha a nyugta már létezett: a felhasználó ezt hibaüzenetben látja, és egy újabb mentés már szándékos új nyugta.
   */
  private callId = newCallId();

  protected readonly saving = signal(false);

  protected readonly form = this.fb.group({
    prefix: ['', [Validators.required, Validators.pattern(/^[A-Z0-9]{1,5}$/)]],
    paymentMethod: ['készpénz', Validators.required],
    currency: ['HUF', Validators.required],
    exchangeBank: ['MNB'],
    exchangeRate: this.fb.control<number | null>(null),
    comment: ['', Validators.maxLength(1000)],
    items: this.fb.array<ItemForm>([this.createItem()]),
  });

  private readonly formValue = toSignal(this.form.valueChanges, {
    initialValue: this.form.getRawValue(),
  });

  protected readonly foreign = computed(() => !isForint(this.formValue().currency));

  protected readonly itemAmounts = computed(() => {
    const value = this.formValue();
    return (value.items ?? []).map((item) =>
      calculateAmounts(
        item.quantity ?? null,
        item.netUnitPrice ?? null,
        item.vatRate ?? null,
        value.currency ?? null,
      ),
    );
  });

  protected readonly totals = computed(() =>
    this.itemAmounts().reduce(
      (sum, a) => ({ net: sum.net + a.net, vat: sum.vat + a.vat, gross: sum.gross + a.gross }),
      { net: 0, vat: 0, gross: 0 },
    ),
  );

  constructor() {
    this.form.controls.currency.valueChanges
      .pipe(takeUntilDestroyed())
      .subscribe((currency) => this.updateExchangeValidators(currency));
  }

  get items(): FormArray<ItemForm> {
    return this.form.controls.items;
  }

  protected addItem(): void {
    this.items.push(this.createItem());
  }

  protected removeItem(index: number): void {
    if (this.items.length > 1) {
      this.items.removeAt(index);
    }
  }

  /** A választott ÁFA-kulcs rövid alakja a mezőben (pl. "27%", "AAM"). */
  protected readonly vatLabel = vatLabel;

  protected uppercasePrefix(): void {
    const control = this.form.controls.prefix;
    const upper = control.value.toUpperCase();
    if (upper !== control.value) {
      control.setValue(upper);
    }
  }

  protected submit(): void {
    if (this.form.invalid || this.saving()) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    const foreign = !isForint(value.currency);
    const request: CreateReceiptRequest = {
      callId: this.callId,
      prefix: value.prefix,
      paymentMethod: value.paymentMethod,
      currency: value.currency,
      exchangeBank: foreign ? value.exchangeBank : null,
      exchangeRate: foreign ? value.exchangeRate : null,
      comment: value.comment.trim() || null,
      items: value.items.map((item) => ({
        name: item.name.trim(),
        quantity: item.quantity!,
        unit: item.unit,
        netUnitPrice: item.netUnitPrice!,
        vatRate: item.vatRate,
      })),
    };

    this.saving.set(true);
    this.receiptService.create(request).subscribe({
      next: ({ receipt, created }) => {
        if (!created) {
          this.saving.set(false);
          this.callId = newCallId();
          this.snackBar.open(`Ez a nyugta már létezik: ${receipt.receiptNumber}`, 'Bezár', {
            panelClass: 'snackbar-error',
          });
          return;
        }
        this.snackBar.open(`Nyugta létrehozva: ${receipt.receiptNumber}`, 'OK', {
          duration: 4000,
          panelClass: 'snackbar-success',
        });
        this.router.navigate(['/receipts', receipt.id]);
      },
      error: (error) => {
        this.saving.set(false);
        if (error instanceof HttpErrorResponse && (error.status === 400 || error.status === 422)) {
          this.callId = newCallId();
        }
        const message =
          error instanceof HttpErrorResponse && error.status === 409
            ? `${CONFLICT_MESSAGE} (${errorMessage(error)})`
            : errorMessage(error);
        this.snackBar.open(message, 'Bezár', { panelClass: 'snackbar-error' });
      },
    });
  }

  private createItem(): ItemForm {
    return this.fb.group({
      name: ['', [Validators.required, Validators.maxLength(255)]],
      quantity: this.fb.control<number | null>(1, [Validators.required, Validators.min(0.0001)]),
      unit: ['db', [Validators.required, Validators.maxLength(32)]],
      netUnitPrice: this.fb.control<number | null>(null, [Validators.required, Validators.min(0)]),
      vatRate: ['27', Validators.required],
    });
  }

  private updateExchangeValidators(currency: string): void {
    const { exchangeBank, exchangeRate } = this.form.controls;
    if (isForint(currency)) {
      exchangeBank.clearValidators();
      exchangeRate.clearValidators();
    } else {
      exchangeBank.setValidators(Validators.required);
      exchangeRate.setValidators([Validators.required, Validators.min(0.0001)]);
    }
    exchangeBank.updateValueAndValidity();
    exchangeRate.updateValueAndValidity();
  }
}

const CONFLICT_MESSAGE =
  'A nyugta valószínűleg már létrejött a Számlázz.hu-n, de nem sikerült elmenteni. ' +
  'Ellenőrizd a Számlázz.hu-n, mielőtt újra kiállítod.';

function newCallId(): string {
  if (typeof crypto !== 'undefined' && 'randomUUID' in crypto) {
    return crypto.randomUUID();
  }
  return `${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 12)}`;
}
