import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { TelegramService } from '../../services/telegram.service';
import { TelegramLinkStatus } from '../../models';

@Component({
  selector: 'app-telegram-link',
  imports: [DatePipe],
  templateUrl: './telegram-link.html',
  styleUrl: './telegram-link.css'
})
export class TelegramLink implements OnInit {
  private telegramService = inject(TelegramService);

  status = signal<TelegramLinkStatus | null>(null);
  error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.error.set(null);
    this.telegramService.status().subscribe({
      next: s => this.status.set(s),
      error: () => this.error.set('Impossible de charger l\'état de la liaison.')
    });
  }

  generate(): void {
    this.telegramService.generateCode().subscribe({
      next: s => this.status.set(s),
      error: () => this.error.set('Impossible de générer un code.')
    });
  }

  unlink(): void {
    this.telegramService.unlink().subscribe(() => this.load());
  }
}
