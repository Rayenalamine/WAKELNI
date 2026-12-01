import type { Timestamp } from 'firebase/firestore';

export type UserRole = 'SUPER_ADMIN' | 'RESTAURANT_ADMIN' | 'CLIENT' | 'COURIER';

export type OrderStatus =
  | 'PLACED'
  | 'ACCEPTED'
  | 'REJECTED'
  | 'CANCELLED'
  | 'PREPARING'
  | 'READY'
  | 'PICKED_UP'
  | 'DELIVERED';

export type PartnerApplicationStatus =
  | 'DRAFT'
  | 'SUBMITTED'
  | 'UNDER_REVIEW'
  | 'NEEDS_INFORMATION'
  | 'APPROVED'
  | 'REJECTED'
  | 'SUSPENDED';

export type LeadStatus = 'PROSPECT' | 'CONTACTED' | 'APPLIED' | 'DECLINED';

export interface GeoLocation {
  lat: number;
  lng: number;
}

export interface Address {
  id?: string;
  label: string;
  street: string;
  city: string;
  apartment?: string;
  floor?: string;
  instructions?: string;
  location: GeoLocation;
}

export interface UserProfile {
  id?: string;
  name: string;
  email: string;
  phone: string;
  role: UserRole;
  restaurantId?: string;
  suspended?: boolean;
  active?: boolean;
  isAvailable?: boolean;
  activeOrderCount?: number;
  favorites?: string[];
  fcmToken?: string;
  language?: string;
  createdAt?: Timestamp;
}

export interface MenuItemOptionChoice {
  id: string;
  label: string;
  priceDelta: number;
}

export interface MenuItemOptionGroup {
  id: string;
  title: string;
  required: boolean;
  maxSelect: number;
  choices: MenuItemOptionChoice[];
}

export interface Restaurant {
  id?: string;
  name: string;
  description: string;
  cuisineCategory?: string;
  address: string;
  location: GeoLocation;
  phone: string;
  openingHours: string;
  isTemporarilyClosed?: boolean;
  prepTimeMinutes?: number;
  imageUrl?: string;
  logoUrl?: string;
  coverUrl?: string;
  ratingAvg?: number;
  ratingCount?: number;
  commissionRate?: number;
  applicationId?: string;
  active: boolean;
  createdAt?: Timestamp;
}

export interface MenuItem {
  id?: string;
  name: string;
  description: string;
  price: number;
  category: string;
  imageUrl?: string;
  available: boolean;
  optionGroups?: MenuItemOptionGroup[];
}

export interface OrderItem {
  menuItemId: string;
  nameSnapshot: string;
  priceSnapshot: number;
  quantity: number;
  selectedOptions?: string[];
  specialInstructions?: string;
}

export interface OrderStatusHistoryEntry {
  status: OrderStatus;
  at: Timestamp;
  by: string;
}

export interface Order {
  id?: string;
  clientId: string;
  clientName: string;
  clientPhone: string;
  restaurantId: string;
  restaurantName?: string;
  courierId: string | null;
  items: OrderItem[];
  subtotal: number;
  deliveryFee: number;
  serviceFee?: number;
  smallOrderFee?: number;
  discountAmount?: number;
  promoCode?: string | null;
  taxAmount?: number;
  distanceKm: number;
  total: number;
  deliveryAddress: Address;
  paymentMethod: 'CASH';
  paymentStatus?: 'PENDING' | 'COLLECTED' | 'REFUNDED';
  status: OrderStatus;
  statusHistory: OrderStatusHistoryEntry[];
  createdAt?: Timestamp;
  updatedAt?: Timestamp;
}

export interface OrderTracking {
  courierId: string;
  lat: number;
  lng: number;
  heading?: number;
  speed?: number;
  updatedAt?: Timestamp;
}

export interface DeliverySettings {
  baseFee: number;
  pricePerKm: number;
  serviceFeeRate?: number;
  smallOrderThreshold?: number;
  smallOrderFee?: number;
  minOrderAmount?: number;
  defaultCommissionRate?: number;
  courierBasePayout?: number;
  courierPerKmPayout?: number;
  currency: 'TND';
}

export interface DeliveryZone {
  id?: string;
  name: string;
  center: GeoLocation;
  radiusKm: number;
  baseFeeOverride?: number;
  active: boolean;
}

export interface RestaurantApplication {
  id?: string;
  applicantUid: string;
  restaurantName: string;
  contactName: string;
  phone: string;
  email: string;
  address: string;
  location: GeoLocation;
  cuisineCategory: string;
  logoUrl?: string;
  coverUrl?: string;
  menuSampleUrls?: string[];
  businessDocUrl?: string;
  termsAccepted: boolean;
  proposedCommissionRate: number;
  status: PartnerApplicationStatus;
  reviewNotes?: string;
  reviewedBy?: string;
  restaurantId?: string;
  createdAt?: Timestamp;
  updatedAt?: Timestamp;
}

export interface RestaurantLead {
  id?: string;
  businessName: string;
  operatingStatus: 'OPERATING' | 'UNVERIFIED' | 'CLOSED';
  address: string;
  location: GeoLocation | null;
  phone?: string;
  websiteOrSocial?: string;
  cuisineCategory: string;
  sourceUrl: string;
  checkedAt: string;
  confidence: 'HIGH' | 'MEDIUM' | 'LOW';
  status: LeadStatus;
  isPartner: false;
  orderingEnabled: false;
  ownerVerified: false;
  commissionRate: null;
  menu: [];
  notes?: string;
}

export interface Promotion {
  id?: string;
  code: string;
  description: string;
  discountType: 'PERCENT' | 'FIXED_TND';
  discountValue: number;
  minSubtotal: number;
  minOrderAmount?: number;
  restaurantId?: string | null;
  active: boolean;
  expiresAt?: Timestamp;
}

export interface Review {
  id?: string;
  orderId: string;
  restaurantId: string;
  clientId: string;
  rating: number;
  comment: string;
  createdAt?: Timestamp;
}

export interface SupportCase {
  id?: string;
  orderId?: string;
  reporterUid: string;
  reporterRole: UserRole;
  category: string;
  subject?: string;
  description: string;
  status: 'OPEN' | 'IN_PROGRESS' | 'RESOLVED' | 'CLOSED';
  adminNotes?: string;
  createdAt?: Timestamp;
  updatedAt?: Timestamp;
}

export interface FinancialLedgerEntry {
  id?: string;
  orderId: string;
  restaurantId: string;
  restaurantName?: string;
  courierId: string | null;
  subtotal: number;
  deliveryFee: number;
  serviceFee: number;
  discountAmount: number;
  customerTotal: number;
  commissionRate: number;
  restaurantCommission: number;
  restaurantNet: number;
  courierPayout: number;
  wakelniGrossRevenue: number;
  reconciliationStatus: 'PENDING_COD' | 'RECONCILED' | 'REFUNDED';
  createdAt?: Timestamp;
}
