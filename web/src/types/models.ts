import type { Timestamp } from 'firebase/firestore';

/**
 * All user roles supported across the Wakelni platform (web + mobile).
 */
export type UserRole = 'SUPER_ADMIN' | 'RESTAURANT_ADMIN' | 'CLIENT' | 'COURIER';

/**
 * All possible states in the Wakelni order lifecycle.
 */
export type OrderStatus =
  | 'PLACED'
  | 'ACCEPTED'
  | 'REJECTED'
  | 'CANCELLED'
  | 'PREPARING'
  | 'READY'
  | 'PICKED_UP'
  | 'DELIVERED';

/**
 * Geographic coordinates used for restaurants, client addresses, and courier tracking.
 */
export interface GeoLocation {
  lat: number;
  lng: number;
}

/**
 * Saved delivery address (also used as deliveryAddress snapshot inside orders).
 */
export interface Address {
  id?: string;
  label: string;
  street: string;
  city: string;
  location: GeoLocation;
}

/**
 * Document stored in users/{uid}.
 */
export interface UserProfile {
  id?: string;
  name: string;
  email: string;
  phone: string;
  role: UserRole;
  /** Present only when role is RESTAURANT_ADMIN. */
  restaurantId?: string;
  /** Present for COURIER accounts; defaults to false. */
  suspended?: boolean;
  /** Present for COURIER accounts. */
  isAvailable?: boolean;
  language?: string;
  createdAt?: Timestamp;
}

/**
 * Document stored in restaurants/{id}.
 */
export interface Restaurant {
  id?: string;
  name: string;
  description: string;
  address: string;
  location: GeoLocation;
  phone: string;
  openingHours: string;
  imageUrl?: string;
  active: boolean;
  createdAt?: Timestamp;
}

/**
 * Document stored in restaurants/{restaurantId}/menuItems/{id}.
 */
export interface MenuItem {
  id?: string;
  name: string;
  description: string;
  /** Price in Tunisian Dinars (TND). */
  price: number;
  category: string;
  imageUrl?: string;
  available: boolean;
}

/**
 * Snapshot of a menu item inside an order so price/name changes do not alter past orders.
 */
export interface OrderItem {
  menuItemId: string;
  nameSnapshot: string;
  priceSnapshot: number;
  quantity: number;
}

/**
 * Audit trail entry recorded each time an order status changes.
 */
export interface OrderStatusHistoryEntry {
  status: OrderStatus;
  at: Timestamp;
  by: string;
}

/**
 * Document stored in orders/{id}.
 */
export interface Order {
  id?: string;
  clientId: string;
  /** Snapshots copied from the client profile at order creation. */
  clientName: string;
  clientPhone: string;
  restaurantId: string;
  /** Null until a courier claims the READY order via a Firestore transaction. */
  courierId: string | null;
  items: OrderItem[];
  subtotal: number;
  deliveryFee: number;
  distanceKm: number;
  total: number;
  deliveryAddress: Address;
  paymentMethod: 'CASH';
  status: OrderStatus;
  statusHistory: OrderStatusHistoryEntry[];
  createdAt?: Timestamp;
  updatedAt?: Timestamp;
}

/**
 * Document stored in orderTracking/{orderId}.
 */
export interface OrderTracking {
  courierId: string;
  lat: number;
  lng: number;
  updatedAt?: Timestamp;
}

/**
 * Document stored in settings/delivery.
 */
export interface DeliverySettings {
  baseFee: number;
  pricePerKm: number;
  currency: 'TND';
}

