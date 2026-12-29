export type Role = 'ADMIN' | 'AGENT' | 'LIVREUR' | 'CLIENT';
export type UserStatus = 'PENDING' | 'ACTIVE' | 'REJECTED' | 'SUSPENDED';
export type ParcelStatus =
  | 'EN_ATTENTE'
  | 'RAMASSE'
  | 'AU_DEPOT'
  | 'EN_COURS_LIVRAISON'
  | 'REPORTE'
  | 'INJOIGNABLE'
  | 'LIVRE'
  | 'RETOUR_EN_COURS'
  | 'RETOURNE_EXPEDITEUR'
  | 'PAYE';
export type PickupStatus = 'PENDING' | 'ASSIGNED' | 'COLLECTED' | 'CANCELLED';
export type InvoiceStatus = 'DRAFT' | 'ISSUED' | 'PAID';
export type ReconciliationStatus = 'BALANCED' | 'DISCREPANCY';

export const PARCEL_STATUS_ORDER: ParcelStatus[] = [
  'EN_ATTENTE', 'RAMASSE', 'AU_DEPOT', 'EN_COURS_LIVRAISON', 'REPORTE',
  'INJOIGNABLE', 'LIVRE', 'RETOUR_EN_COURS', 'RETOURNE_EXPEDITEUR', 'PAYE'
];

export const PARCEL_STATUS_LABELS: Record<ParcelStatus, string> = {
  EN_ATTENTE: 'En attente',
  RAMASSE: 'Ramassé',
  AU_DEPOT: 'Au dépôt',
  EN_COURS_LIVRAISON: 'En cours de livraison',
  REPORTE: 'Reporté',
  INJOIGNABLE: 'Injoignable',
  LIVRE: 'Livré',
  RETOUR_EN_COURS: 'Retour en cours',
  RETOURNE_EXPEDITEUR: "Retourné à l'expéditeur",
  PAYE: 'Payé'
};

export const PARCEL_STATUS_CLASSES: Record<ParcelStatus, string> = {
  EN_ATTENTE: 'badge-slate',
  RAMASSE: 'badge-sky',
  AU_DEPOT: 'badge-indigo',
  EN_COURS_LIVRAISON: 'badge-blue',
  REPORTE: 'badge-amber',
  INJOIGNABLE: 'badge-orange',
  LIVRE: 'badge-green',
  RETOUR_EN_COURS: 'badge-rose',
  RETOURNE_EXPEDITEUR: 'badge-red',
  PAYE: 'badge-emerald'
};

export const ROLE_LABELS: Record<Role, string> = {
  ADMIN: 'Administrateur',
  AGENT: 'Agent logistique (Dispatch)',
  LIVREUR: 'Livreur',
  CLIENT: 'Client expéditeur'
};

export const USER_STATUS_LABELS: Record<UserStatus, string> = {
  PENDING: 'En attente de validation',
  ACTIVE: 'Actif',
  REJECTED: 'Refusé',
  SUSPENDED: 'Suspendu'
};

export const PICKUP_STATUS_LABELS: Record<PickupStatus, string> = {
  PENDING: 'En attente',
  ASSIGNED: 'Assigné',
  COLLECTED: 'Collecté',
  CANCELLED: 'Annulé'
};

export const INVOICE_STATUS_LABELS: Record<InvoiceStatus, string> = {
  DRAFT: 'Brouillon',
  ISSUED: 'Émise',
  PAID: 'Payée'
};

export const RECONCILIATION_STATUS_LABELS: Record<ReconciliationStatus, string> = {
  BALANCED: 'Équilibrée',
  DISCREPANCY: 'Écart constaté'
};

export interface UserSummary {
  id: number;
  email: string;
  fullName: string;
  phone: string;
  role: Role;
  status: UserStatus;
  companyName?: string | null;
  taxId?: string | null;
  rib?: string | null;
  bankName?: string | null;
  assignedZone?: string | null;
  vehicleInfo?: string | null;
  vip: boolean;
  avatarInitials?: string | null;
  createdAt: string;
}

export interface AuthResponse {
  token: string;
  user: UserSummary;
}

export interface ZoneResponse {
  id: number;
  name: string;
  region: string;
  standardDeliveryFee: number;
  standardReturnFee: number;
  estimatedHours: number;
  active: boolean;
}

export interface CustomPricingResponse {
  id: number;
  clientId: number;
  clientName: string;
  zoneId: number;
  zoneName: string;
  deliveryFee: number;
  returnFee: number;
  standardDeliveryFee: number;
  standardReturnFee: number;
}

export interface PickupAddressResponse {
  id: number;
  clientId: number;
  label: string;
  address: string;
  cityGovernorate: string;
  postalCode?: string | null;
  contactName?: string | null;
  contactPhone?: string | null;
  defaultAddress: boolean;
}

export interface StatusHistoryResponse {
  id: number;
  previousStatus: ParcelStatus | null;
  newStatus: ParcelStatus;
  newStatusLabel: string;
  actorName: string;
  actorRole: string;
  note?: string | null;
  reason?: string | null;
  rescheduledDate?: string | null;
  location?: string | null;
  createdAt: string;
}

export interface ParcelResponse {
  id: number;
  trackingCode: string;
  clientId: number;
  clientName: string;
  clientCompany?: string | null;
  clientPhone: string;
  courierId?: number | null;
  courierName?: string | null;
  courierPhone?: string | null;
  pickupAddressId?: number | null;
  pickupAddressLabel?: string | null;
  pickupAddressText?: string | null;
  zoneId: number;
  zoneName: string;
  zoneRegion: string;
  cityGovernorate: string;
  recipientName: string;
  recipientPhone: string;
  recipientAltPhone?: string | null;
  deliveryAddress: string;
  codAmount: number;
  deliveryFee: number;
  returnFee: number;
  netAmount: number;
  weightKg: number;
  description?: string | null;
  fragile: boolean;
  openable: boolean;
  notes?: string | null;
  status: ParcelStatus;
  statusLabel: string;
  rescheduledDate?: string | null;
  failureReason?: string | null;
  attemptCount: number;
  batchCode?: string | null;
  pickedUpAt?: string | null;
  receivedAtHubAt?: string | null;
  assignedAt?: string | null;
  deliveredAt?: string | null;
  returnedAt?: string | null;
  paidAt?: string | null;
  invoiceId?: number | null;
  reconciliationId?: number | null;
  createdAt: string;
  updatedAt: string;
  history: StatusHistoryResponse[];
}

export interface PublicTrackingEvent {
  status: ParcelStatus;
  statusLabel: string;
  note?: string | null;
  location?: string | null;
  rescheduledDate?: string | null;
  timestamp: string;
}

export interface PublicTrackingResponse {
  trackingCode: string;
  status: ParcelStatus;
  statusLabel: string;
  cityGovernorate: string;
  senderDisplayName: string;
  codAmount: number;
  fragile: boolean;
  openable: boolean;
  rescheduledDate?: string | null;
  createdAt: string;
  updatedAt: string;
  deliveredAt?: string | null;
  events: PublicTrackingEvent[];
}

export interface BulkImportResult {
  batchCode: string;
  totalRows: number;
  importedCount: number;
  errorCount: number;
  errors: string[];
  createdParcels: ParcelResponse[];
}

export interface ScanResponse {
  success: boolean;
  message: string;
  parcel: ParcelResponse | null;
}

export interface PickupResponse {
  id: number;
  code: string;
  clientId: number;
  clientName: string;
  clientCompany?: string | null;
  clientPhone: string;
  pickupAddressId?: number | null;
  addressLabel?: string | null;
  addressText: string;
  cityGovernorate: string;
  assignedCourierId?: number | null;
  assignedCourierName?: string | null;
  requestedDate: string;
  parcelCount: number;
  notes?: string | null;
  status: PickupStatus;
  collectedAt?: string | null;
  createdAt: string;
}

export interface CourierCashSummary {
  courierId: number;
  courierName: string;
  courierPhone: string;
  assignedZone?: string | null;
  unReconciledDeliveredCount: number;
  expectedCashInHand: number;
  activeDeliveryCount: number;
  todayDeliveredCount: number;
  todayCollectedAmount: number;
}

export interface ReconciliationResponse {
  id: number;
  reference: string;
  courierId: number;
  courierName: string;
  agentId: number;
  agentName: string;
  reconciliationDate: string;
  parcelCount: number;
  expectedAmount: number;
  remittedAmount: number;
  discrepancyAmount: number;
  status: ReconciliationStatus;
  notes?: string | null;
  createdAt: string;
}

export interface ClientBalanceSummary {
  clientId: number;
  clientName: string;
  companyName?: string | null;
  rib?: string | null;
  bankName?: string | null;
  pendingDeliveredCount: number;
  pendingReturnedCount: number;
  pendingCodTotal: number;
  pendingDeliveryFees: number;
  pendingReturnFees: number;
  pendingNetPayable: number;
  totalAlreadyPaid: number;
}

export interface InvoiceLineItem {
  trackingCode: string;
  recipientName: string;
  cityGovernorate: string;
  status: string;
  codAmount: number;
  feeApplied: number;
  netLineAmount: number;
}

export interface InvoiceResponse {
  id: number;
  invoiceNumber: string;
  clientId: number;
  clientName: string;
  clientCompany?: string | null;
  clientRib?: string | null;
  clientBankName?: string | null;
  createdByName: string;
  periodStart: string;
  periodEnd: string;
  totalDeliveredCount: number;
  totalReturnedCount: number;
  totalCodCollected: number;
  totalDeliveryFees: number;
  totalReturnFees: number;
  netPayable: number;
  status: InvoiceStatus;
  paidAt?: string | null;
  paymentReference?: string | null;
  notes?: string | null;
  createdAt: string;
  items: InvoiceLineItem[];
}

export interface DailyMetric {
  date: string;
  created: number;
  delivered: number;
  revenue: number;
}

export interface CourierPerformance {
  courierId: number;
  courierName: string;
  assignedZone?: string | null;
  totalAssigned: number;
  delivered: number;
  returned: number;
  successRate: number;
  cashCollected: number;
}

export interface ZonePerformance {
  zoneName: string;
  region: string;
  totalParcels: number;
  delivered: number;
  returned: number;
  successRate: number;
  revenueFees: number;
}

export interface AdminDashboardStats {
  totalParcels: number;
  pendingParcels: number;
  pickedUpParcels: number;
  atHubParcels: number;
  inDeliveryParcels: number;
  postponedParcels: number;
  unreachableParcels: number;
  deliveredParcels: number;
  returnInProgressParcels: number;
  returnedParcels: number;
  paidParcels: number;
  pendingPickups: number;
  pendingClientApprovals: number;
  activeCouriers: number;
  activeClients: number;
  totalRevenueFees: number;
  totalCodDelivered: number;
  cashInCouriersHands: number;
  netPendingToClients: number;
  deliverySuccessRate: number;
  avgDeliveryHours: number;
  statusBreakdown: Record<string, number>;
  courierPerformance: CourierPerformance[];
  zonePerformance: ZonePerformance[];
  dailyTrend: DailyMetric[];
}

export interface ClientDashboardStats {
  totalParcels: number;
  pendingParcels: number;
  inTransitParcels: number;
  postponedParcels: number;
  deliveredParcels: number;
  returnedParcels: number;
  paidParcels: number;
  deliverySuccessRate: number;
  pendingCodBalance: number;
  totalFeesPending: number;
  pendingNetPayable: number;
  totalPaidOut: number;
  statusBreakdown: Record<string, number>;
  dailyTrend: DailyMetric[];
}

export interface AuditLogResponse {
  id: number;
  actorEmail?: string | null;
  actorRole?: string | null;
  action: string;
  entityType: string;
  entityId?: string | null;
  details?: string | null;
  createdAt: string;
}

export interface AgencyInfo {
  name: string;
  address: string;
  phone: string;
  email: string;
  currency: string;
}
