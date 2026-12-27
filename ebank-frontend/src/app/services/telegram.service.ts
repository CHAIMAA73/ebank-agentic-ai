import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { API_URL } from '../config';
import { TelegramLinkStatus } from '../models';

// Liaison du compte Telegram (credit-service via la gateway)
@Injectable({ providedIn: 'root' })
export class TelegramService {
  private http = inject(HttpClient);
  private url = `${API_URL}/api/telegram`;

  status() {
    return this.http.get<TelegramLinkStatus>(`${this.url}/me`);
  }

  generateCode() {
    return this.http.post<TelegramLinkStatus>(`${this.url}/link-code`, {});
  }

  unlink() {
    return this.http.delete<void>(`${this.url}/me`);
  }
}
