import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { NotificationService } from '../../services/notification.service';
import { AppNotification } from '../../models';

@Component({
  selector: 'app-my-notifications',
  imports: [DatePipe],
  templateUrl: './my-notifications.html',
  styleUrl: './my-notifications.css'
})
export class MyNotifications implements OnInit {
  private notificationService = inject(NotificationService);
  notifications = signal<AppNotification[]>([]);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.notificationService.mine().subscribe(list => this.notifications.set(list));
  }

  markAsRead(n: AppNotification): void {
    this.notificationService.markAsRead(n.id).subscribe(() => this.load());
  }
}
