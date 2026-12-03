export interface ReceiptSummary {
  id: number;
  receiptNumber: string;
  issueDate: string;
  netTotal: number;
  grossTotal: number;
  currency: string;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export type ReceiptSortField = 'receiptNumber' | 'issueDate' | 'netTotal' | 'grossTotal';

export interface ReceiptListQuery {
  page: number;
  size: number;
  sort: ReceiptSortField;
  direction: 'asc' | 'desc';
}

export interface ReceiptItem {
  name: string;
  quantity: number;
  unit: string;
  netUnitPrice: number;
  vatRate: string;
  netAmount: number;
  vatAmount: number;
  grossAmount: number;
}

export interface VatSummary {
  vatRate: string;
  netAmount: number;
  vatAmount: number;
  grossAmount: number;
}

export interface ReceiptDetail {
  id: number;
  receiptNumber: string;
  szamlazzId: number | null;
  callId: string | null;
  type: string | null;
  reversed: boolean;
  reversedReceiptNumber: string | null;
  issueDate: string;
  prefix: string;
  paymentMethod: string;
  currency: string;
  exchangeBank: string | null;
  exchangeRate: number | null;
  comment: string | null;
  testMode: boolean;
  netTotal: number;
  vatTotal: number;
  grossTotal: number;
  items: ReceiptItem[];
  vatSummaries: VatSummary[];
  hasPdf: boolean;
  createdAt: string;
}

/** Létrehozás eredménye: created=false, ha a nyugta már létezett (a kérés adatai nem kerültek rá). */
export interface CreateReceiptResult {
  receipt: ReceiptDetail;
  created: boolean;
}

export interface CreateReceiptItemRequest {
  name: string;
  quantity: number;
  unit: string;
  netUnitPrice: number;
  vatRate: string;
}

export interface CreateReceiptRequest {
  callId: string;
  prefix: string;
  paymentMethod: string;
  currency: string;
  exchangeBank?: string | null;
  exchangeRate?: number | null;
  comment?: string | null;
  items: CreateReceiptItemRequest[];
}
