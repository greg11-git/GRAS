export type UserProfile = {
  id: number;
  nom: string;
  email: string;
  role: string;
};

export type RoomAccess = {
  id: number;
  name: string;
  status: 'ACTIVE' | 'SUSPENDED';
  role: 'OWNER' | 'MANAGER' | 'EMPLOYEE';
  permissions: string[];
};

export type AuthResponse = {
  accessToken?: string;
  token?: string;
  tokenType?: string;
  expiresIn?: number;
};

export type Role = { id: number; nom: string; description?: string | null };

export type Tarif = {
  id: number;
  nom: string;
  dureeMinutes: number;
  prix: number;
  actif: number;
  createdAt?: string;
  updatedAt?: string;
};

export type Poste = {
  id: number;
  code: string;
  nom: string;
  type?: string | null;
  statut: string;
  actif: number;
  tarifs: Tarif[];
  createdAt?: string;
  updatedAt?: string;
};

export type Session = {
  id: number;
  poste?: Poste | null;
  tarif?: Tarif | null;
  createdBy?: UserProfile | null;
  statut: string;
  startedAt?: string | null;
  pausedAt?: string | null;
  endedAt?: string | null;
  dureeInitialMinutes?: number | null;
  tempsRestantsSeconds?: number | null;
  prixApplique?: number | null;
  createdAt?: string;
  updatedAt?: string;
};

export type SessionEvent = {
  id: number;
  sessionId: number;
  eventType: string;
  eventTime: string;
  details?: string | null;
};

export type Device = {
  id: number;
  deviceCode: string;
  poste?: Poste | null;
  mqttClientId?: string | null;
  statut: string;
  lastSeenAt?: string | null;
  createdAt?: string;
  updatedAt?: string;
};

export type PaymentTransaction = {
  id: number;
  session?: Session | null;
  montant: number;
  modePaiement: string;
  statut: string;
  paidAt?: string | null;
  createdAt?: string;
  createdBy?: UserProfile | null;
};

export type DeviceCommand = {
  id: number;
  commandId: string;
  device?: Device | null;
  poste?: Poste | null;
  session?: Session | null;
  commandType: string;
  status: string;
  payload?: string | null;
  sentAt?: string | null;
  acknowledgedAt?: string | null;
  executedAt?: string | null;
  errorMessage?: string | null;
};

export type DashboardSummary = {
  from: string;
  to: string;
  activeSessions: number;
  totalSessions: number;
  paymentsReceived: number;
  revenue: number;
};

export type AppPage = 'platform' | 'room' | 'dashboard' | 'sessions' | 'postes' | 'tarifs' | 'devices' | 'transactions' | 'subscription' | 'users' | 'commands';
