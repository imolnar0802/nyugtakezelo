import { HttpErrorResponse } from '@angular/common/http';

import { ProblemDetail } from '../interface/problem-detail';

export function errorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) {
      return 'A szerver nem érhető el.';
    }
    const problem = error.error as ProblemDetail | null;
    if (problem?.errors && Object.keys(problem.errors).length > 0) {
      const fields = Object.entries(problem.errors)
        .map(([field, message]) => `${field}: ${message}`)
        .join('; ');
      return `${problem.detail ?? 'Érvénytelen kérés'} (${fields})`;
    }
    if (problem?.detail) {
      return problem.szamlazzErrorCode != null
        ? `Számlázz.hu hiba (${problem.szamlazzErrorCode}): ${problem.detail}`
        : problem.detail;
    }
    return `Hiba történt (HTTP ${error.status}).`;
  }
  return 'Váratlan hiba történt.';
}
