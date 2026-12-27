import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { API_URL } from '../config';
import { AppNotification } from '../models';

// Appels vers notification-service (via la gateway)
@Injectable({ providedIn: 'root' })
export class NotificationService {
  private http = inject(HttpClient);
  private url = `${API_URL}/api/notifications`;

  mine() {
    return this.http.get<AppNotification[]>(`${this.url}/mine`);
  }

  markAsRead(id: number) {
    return this.http.put<AppNotification>(`${this.url}/${id}/read`, {});
  }
}
