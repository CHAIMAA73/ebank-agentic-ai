// Types echanges avec credit-service et notification-service
export interface CreditRequest {
  id: number;
  reference: string;
  clientId: string;
  amount: number;
  durationMonths: number;
  channel: 'ANGULAR' | 'TELEGRAM';
  status: 'EN_ATTENTE' | 'ACCEPTEE' | 'REFUSEE';
  createdAt: string;
  decidedAt: string | null;
  decisionReason: string | null;
  decidedBy: string | null;
}

export interface AppNotification {
  id: number;
  reference: string;
  clientId: string;
  status: string;
  message: string;
  createdAt: string;
  read: boolean;
}

export interface Dashboard {
  pending: number;
  accepted: number;
  rejected: number;
  total: number;
  averageDecisionMinutes: number | null;
}

// Etat de la liaison du compte Telegram
export interface TelegramLinkStatus {
  linked: boolean;
  linkedAt: string | null;
  linkCode: string | null;
  codeExpiresAt: string | null;
}

// Libelle lisible d'un statut
export function statusLabel(status: string): string {
  switch (status) {
    case 'EN_ATTENTE': return 'En attente';
    case 'ACCEPTEE': return 'Acceptée';
    case 'REFUSEE': return 'Refusée';
    default: return status;
  }
}
