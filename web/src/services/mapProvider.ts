import type { DeliveryZone, GeoLocation } from '../types/models';

export interface GeocodeResult {
  label: string;
  location: GeoLocation;
}

export interface RouteResult {
  distanceKm: number;
  etaMinutes: number;
  polyline: GeoLocation[];
}

export interface MapProviderConfig {
  mapboxToken?: string;
}

/**
 * Provider-agnostic map, geocoding, and routing abstraction.
 * Uses Mapbox Geocoding/Directions when VITE_MAPBOX_ACCESS_TOKEN is configured,
 * and falls back to explicit unconfigured status (never fabricating routes or ETAs).
 */
export interface MapProvider {
  readonly name: string;
  isRoutingConfigured(): boolean;
  geocode(query: string): Promise<GeocodeResult[]>;
  reverseGeocode(location: GeoLocation): Promise<string | null>;
  computeRoute(origin: GeoLocation, destination: GeoLocation): Promise<RouteResult | null>;
}

const DEFAULT_DJERBA_CENTER: GeoLocation = { lat: 33.8076, lng: 10.8451 };
const DEFAULT_DJERBA_RADIUS_KM = 25;

export function haversineDistanceKm(a: GeoLocation, b: GeoLocation): number {
  const toRad = (deg: number) => (deg * Math.PI) / 180;
  const r = 6371;
  const dLat = toRad(b.lat - a.lat);
  const dLng = toRad(b.lng - a.lng);
  const sinLat = Math.sin(dLat / 2);
  const sinLng = Math.sin(dLng / 2);
  const h =
    sinLat * sinLat +
    Math.cos(toRad(a.lat)) * Math.cos(toRad(b.lat)) * sinLng * sinLng;
  return 2 * r * Math.asin(Math.sqrt(h));
}

export function isLocationInServiceArea(
  location: GeoLocation,
  zones: DeliveryZone[],
): boolean {
  const activeZones = zones.filter((z) => z.active);
  if (activeZones.length === 0) {
    return haversineDistanceKm(location, DEFAULT_DJERBA_CENTER) <= DEFAULT_DJERBA_RADIUS_KM;
  }
  return activeZones.some(
    (z) => haversineDistanceKm(location, z.center) <= z.radiusKm,
  );
}

export class MapboxMapProvider implements MapProvider {
  readonly name = 'Mapbox';
  private readonly token: string;

  constructor(config?: MapProviderConfig) {
    const envToken = (import.meta as unknown as { env?: Record<string, string | undefined> })?.env
      ?.VITE_MAPBOX_ACCESS_TOKEN;
    this.token = (config?.mapboxToken ?? envToken ?? '').trim();
  }

  isRoutingConfigured(): boolean {
    return this.token.length > 0;
  }

  async geocode(query: string): Promise<GeocodeResult[]> {
    if (!this.isRoutingConfigured() || !query.trim()) return [];
    const url =
      `https://api.mapbox.com/geocoding/v5/mapbox.places/${encodeURIComponent(query.trim())}.json` +
      `?country=tn&proximity=10.8451,33.8076&limit=5&access_token=${encodeURIComponent(this.token)}`;
    const res = await fetch(url);
    if (!res.ok) return [];
    const data = (await res.json()) as {
      features?: Array<{ place_name: string; center: [number, number] }>;
    };
    return (data.features ?? []).map((f) => ({
      label: f.place_name,
      location: { lat: f.center[1], lng: f.center[0] },
    }));
  }

  async reverseGeocode(location: GeoLocation): Promise<string | null> {
    if (!this.isRoutingConfigured()) return null;
    const url =
      `https://api.mapbox.com/geocoding/v5/mapbox.places/${location.lng},${location.lat}.json` +
      `?limit=1&access_token=${encodeURIComponent(this.token)}`;
    const res = await fetch(url);
    if (!res.ok) return null;
    const data = (await res.json()) as {
      features?: Array<{ place_name: string }>;
    };
    return data.features?.[0]?.place_name ?? null;
  }

  async computeRoute(origin: GeoLocation, destination: GeoLocation): Promise<RouteResult | null> {
    if (!this.isRoutingConfigured()) return null;
    const coords = `${origin.lng},${origin.lat};${destination.lng},${destination.lat}`;
    const url =
      `https://api.mapbox.com/directions/v5/mapbox/driving/${coords}` +
      `?geometries=geojson&overview=full&access_token=${encodeURIComponent(this.token)}`;
    const res = await fetch(url);
    if (!res.ok) return null;
    const data = (await res.json()) as {
      routes?: Array<{
        distance: number;
        duration: number;
        geometry?: { coordinates?: Array<[number, number]> };
      }>;
    };
    const route = data.routes?.[0];
    if (!route) return null;
    return {
      distanceKm: Math.round((route.distance / 1000) * 100) / 100,
      etaMinutes: Math.max(1, Math.round(route.duration / 60)),
      polyline: (route.geometry?.coordinates ?? []).map(([lng, lat]) => ({ lat, lng })),
    };
  }
}

export class OsrmMapProvider implements MapProvider {
  readonly name = 'OSRM (OpenStreetMap)';
  private readonly baseUrl: string;

  constructor(baseUrl = 'https://router.project-osrm.org') {
    this.baseUrl = baseUrl.replace(/\/+$/, '');
  }

  isRoutingConfigured(): boolean {
    return true;
  }

  async geocode(): Promise<GeocodeResult[]> {
    return [];
  }

  async reverseGeocode(): Promise<string | null> {
    return null;
  }

  async computeRoute(origin: GeoLocation, destination: GeoLocation): Promise<RouteResult | null> {
    try {
      const coords = `${origin.lng},${origin.lat};${destination.lng},${destination.lat}`;
      const url = `${this.baseUrl}/route/v1/driving/${coords}?overview=full&geometries=geojson`;
      const res = await fetch(url);
      if (!res.ok) return null;
      const data = (await res.json()) as {
        routes?: Array<{
          distance: number;
          duration: number;
          geometry?: { coordinates?: Array<[number, number]> };
        }>;
      };
      const route = data.routes?.[0];
      if (!route) return null;
      return {
        distanceKm: Math.round((route.distance / 1000) * 100) / 100,
        etaMinutes: Math.max(1, Math.round(route.duration / 60)),
        polyline: (route.geometry?.coordinates ?? []).map(([lng, lat]) => ({ lat, lng })),
      };
    } catch {
      return null;
    }
  }
}

const mapboxProvider = new MapboxMapProvider();
export const defaultMapProvider: MapProvider = mapboxProvider.isRoutingConfigured()
  ? mapboxProvider
  : new OsrmMapProvider();

