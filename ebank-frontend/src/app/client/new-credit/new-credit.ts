import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DecimalPipe } from '@angular/common';
import { CreditService } from '../../services/credit.service';
import { CreditRequest } from '../../models';

@Component({
  selector: 'app-new-credit',
  imports: [FormsModule, DecimalPipe],
  templateUrl: './new-credit.html',
  styleUrl: './new-credit.css'
})
export class NewCredit {
  private creditService = inject(CreditService);

  amount: number | null = null;
  durationMonths: number | null = null;

  created = signal<CreditRequest | null>(null);
  error = signal<string | null>(null);
  sending = signal(false);

  submit(): void {
    this.error.set(null);
    this.created.set(null);
    if (!this.amount || !this.durationMonths) {
      this.error.set('Veuillez saisir le montant et la duree.');
      return;
    }
    this.sending.set(true);
    this.creditService.create(this.amount, this.durationMonths).subscribe({
      next: credit => {
        this.created.set(credit);
        this.sending.set(false);
        this.amount = null;
        this.durationMonths = null;
      },
      error: err => {
        this.error.set(err.error?.error ?? 'Erreur lors du depot de la demande.');
        this.sending.set(false);
      }
    });
  }
}
