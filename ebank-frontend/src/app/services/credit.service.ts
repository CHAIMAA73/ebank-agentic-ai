import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { API_URL } from '../config';
import { CreditRequest, Dashboard } from '../models';

// Appels vers credit-service (via la gateway)
@Injectable({ providedIn: 'root' })
export class CreditService {
  private http = inject(HttpClient);
  private url = `${API_URL}/api/credits`;

  create(amount: number, durationMonths: number) {
    return this.http.post<CreditRequest>(this.url, { amount, durationMonths });
  }

  mine() {
    return this.http.get<CreditRequest[]>(`${this.url}/mine`);
  }

  all(from?: string, to?: string) {
    return this.http.get<CreditRequest[]>(this.url, { params: this.period(from, to) });
  }

  accept(reference: string, reason: string) {
    return this.http.put<CreditRequest>(`${this.url}/${reference}/accept`, { reason });
  }

  reject(reference: string, reason: string) {
    return this.http.put<CreditRequest>(`${this.url}/${reference}/reject`, { reason });
  }

  dashboard(from?: string, to?: string) {
    return this.http.get<Dashboard>(`${this.url}/dashboard`, { params: this.period(from, to) });
  }

  private period(from?: string, to?: string): HttpParams {
    let params = new HttpParams();
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    return params;
  }
}
