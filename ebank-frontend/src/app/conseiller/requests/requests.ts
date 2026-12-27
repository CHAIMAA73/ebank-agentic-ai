import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe, DecimalPipe } from '@angular/common';
import { CreditService } from '../../services/credit.service';
import { CreditRequest, statusLabel } from '../../models';

@Component({
  selector: 'app-requests',
  imports: [FormsModule, DatePipe, DecimalPipe],
  templateUrl: './requests.html',
  styleUrl: './requests.css'
})
export class Requests implements OnInit {
  private creditService = inject(CreditService);
  label = statusLabel;

  credits = signal<CreditRequest[]>([]);
  onlyPending = signal(true);
  selected = signal<CreditRequest | null>(null);
  message = signal<string | null>(null);
  error = signal<string | null>(null);

  from = '';
  to = '';
  reason = '';

  // Liste affichee : seulement les demandes en attente, ou toutes
  visible = computed(() =>
    this.onlyPending()
      ? this.credits().filter(c => c.status === 'EN_ATTENTE')
      : this.credits());

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.creditService.all(this.from || undefined, this.to || undefined)
      .subscribe(list => this.credits.set(list));
  }

  resetPeriod(): void {
    this.from = '';
    this.to = '';
    this.load();
  }

  open(credit: CreditRequest): void {
    this.selected.set(credit);
    this.reason = '';
    this.error.set(null);
    this.message.set(null);
  }

  decide(accepted: boolean): void {
    const credit = this.selected();
    if (!credit) return;
    if (!this.reason.trim()) {
      this.error.set('Le motif de la decision est obligatoire.');
      return;
    }
    const call = accepted
      ? this.creditService.accept(credit.reference, this.reason)
      : this.creditService.reject(credit.reference, this.reason);
    call.subscribe({
      next: result => {
        this.message.set(`Demande ${result.reference} ${accepted ? 'acceptée' : 'refusée'}.`);
        this.selected.set(null);
        this.load();
      },
      error: err => this.error.set(err.error?.error ?? 'Erreur lors de la decision.')
    });
  }
}
