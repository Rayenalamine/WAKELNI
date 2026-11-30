import type { DeliveryZone, GeoLocation } from '../types/models';
import { haversineDistanceKm } from './mapProvider';

/**
 * Default Djerba operational delivery zones used as baseline configuration.
 */
export const DEFAULT_DJERBA_ZONES: DeliveryZone[] = [
  {
    id: 'zone-houmt-souk',
    name: 'Houmt Souk',
    center: { lat: 33.8758, lng: 10.8575 },
    radiusKm: 10,
    active: true,
  },
  {
    id: 'zone-midoun-tourist',
    name: 'Midoun & Tourist Zone',
    center: { lat: 33.8081, lng: 10.9923 },
    radiusKm: 12,
    active: true,
  },
  {
    id: 'zone-aghir-ajim',
    name: 'Aghir & Ajim',
    center: { lat: 33.745, lng: 10.84 },
    radiusKm: 15,
    active: true,
  },
];

export function findMatchingDeliveryZone(
  location: GeoLocation,
  zones: DeliveryZone[],
): DeliveryZone | null {
  const active = zones.filter((z) => z.active);
  for (const zone of active) {
    if (haversineDistanceKm(location, zone.center) <= zone.radiusKm) {
      return zone;
    }
  }
  return null;
}

export function isCourierEligibleForDispatch(params: {
  suspended?: boolean;
  isAvailable?: boolean;
  activeOrderCount?: number;
  maxConcurrentOrders?: number;
}): boolean {
  const maxOrders = params.maxConcurrentOrders ?? 2;
  return (
    params.suspended === false &&
    params.isAvailable === true &&
    (params.activeOrderCount ?? 0) < maxOrders
  );
}

