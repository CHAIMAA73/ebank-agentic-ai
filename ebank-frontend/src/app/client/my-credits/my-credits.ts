import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { CreditService } from '../../services/credit.service';
import { CreditRequest, statusLabel } from '../../models';

@Component({
  selector: 'app-my-credits',
  imports: [DatePipe, DecimalPipe],
  templateUrl: './my-credits.html',
  styleUrl: './my-credits.css'
})
export class MyCredits implements OnInit {
  private creditService = inject(CreditService);
  credits = signal<CreditRequest[]>([]);
  label = statusLabel;

  ngOnInit(): void {
    this.creditService.mine().subscribe(list => this.credits.set(list));
  }
}
