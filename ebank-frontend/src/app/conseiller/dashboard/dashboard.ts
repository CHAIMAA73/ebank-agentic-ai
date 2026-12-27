import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CreditService } from '../../services/credit.service';
import { Dashboard as DashboardData } from '../../models';

@Component({
  selector: 'app-dashboard',
  imports: [FormsModule],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css'
})
export class Dashboard implements OnInit {
  private creditService = inject(CreditService);

  data = signal<DashboardData | null>(null);
  from = '';
  to = '';

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.creditService.dashboard(this.from || undefined, this.to || undefined)
      .subscribe(d => this.data.set(d));
  }

  reset(): void {
    this.from = '';
    this.to = '';
    this.load();
  }

  // Affiche le delai moyen en minutes, ou en heures s'il depasse 60 minutes
  formatDelay(minutes: number | null): string {
    if (minutes === null) return '—';
    if (minutes < 60) return `${minutes} min`;
    return `${(minutes / 60).toFixed(1)} h`;
  }
}
