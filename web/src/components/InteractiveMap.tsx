import { useEffect, useRef } from 'react';
import * as maplibregl from 'maplibre-gl';
import 'maplibre-gl/dist/maplibre-gl.css';
import { Box, Typography } from '@mui/material';
import type { GeoLocation } from '../types/models';

export interface InteractiveMapProps {
  center: GeoLocation;
  zoom?: number;
  marker?: GeoLocation | null;
  secondaryMarker?: GeoLocation | null;
  polyline?: GeoLocation[];
  interactiveSelect?: boolean;
  onSelectLocation?: (location: GeoLocation) => void;
  height?: number | string;
}

const CARTO_VOYAGER_RASTER_STYLE: maplibregl.StyleSpecification = {
  version: 8,
  sources: {
    osm: {
      type: 'raster',
      tiles: ['https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}'],
      tileSize: 256,
      attribution: 'Tiles © Esri — © OpenStreetMap contributors',
    },
  },
  layers: [
    {
      id: 'osm-tiles',
      type: 'raster',
      source: 'osm',
      minzoom: 0,
      maxzoom: 19,
    },
  ],
};

/**
 * Real interactive MapLibre GL vector map for Djerba / Tunisia.
 * Supports draggable pin selection, secondary marker (restaurant/courier), and route polylines.
 */
export function InteractiveMap({
  center,
  zoom = 13,
  marker,
  secondaryMarker,
  polyline = [],
  interactiveSelect = false,
  onSelectLocation,
  height = 320,
}: InteractiveMapProps) {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const mapRef = useRef<maplibregl.Map | null>(null);
  const markerRef = useRef<maplibregl.Marker | null>(null);
  const secondaryRef = useRef<maplibregl.Marker | null>(null);

  useEffect(() => {
    if (!containerRef.current) return;
    const map = new maplibregl.Map({
      container: containerRef.current,
      style: CARTO_VOYAGER_RASTER_STYLE,
      center: [center.lng, center.lat],
      zoom,
    });
    map.addControl(new maplibregl.NavigationControl(), 'top-right');

    if (interactiveSelect && onSelectLocation) {
      map.on('click', (e: maplibregl.MapMouseEvent) => {
        onSelectLocation({ lat: e.lngLat.lat, lng: e.lngLat.lng });
      });
    }

    mapRef.current = map;
    return () => {
      markerRef.current?.remove();
      secondaryRef.current?.remove();
      map.remove();
      mapRef.current = null;
    };
    // Initialize map once per mount; marker/route updates handled below.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    const map = mapRef.current;
    if (!map) return;

    if (marker) {
      if (!markerRef.current) {
        const m = new maplibregl.Marker({
          color: '#CF4318',
          draggable: interactiveSelect,
        })
          .setLngLat([marker.lng, marker.lat])
          .addTo(map);
        if (interactiveSelect && onSelectLocation) {
          m.on('dragend', () => {
            const lngLat = m.getLngLat();
            onSelectLocation({ lat: lngLat.lat, lng: lngLat.lng });
          });
        }
        markerRef.current = m;
      } else {
        markerRef.current.setLngLat([marker.lng, marker.lat]);
      }
    }

    if (secondaryMarker) {
      if (!secondaryRef.current) {
        secondaryRef.current = new maplibregl.Marker({ color: '#2F7D5B' })
          .setLngLat([secondaryMarker.lng, secondaryMarker.lat])
          .addTo(map);
      } else {
        secondaryRef.current.setLngLat([secondaryMarker.lng, secondaryMarker.lat]);
      }
    }
  }, [marker, secondaryMarker, interactiveSelect, onSelectLocation]);

  useEffect(() => {
    const map = mapRef.current;
    if (!map || polyline.length < 2) return;

    const applyRoute = () => {
      const geojson = {
        type: 'Feature' as const,
        properties: {},
        geometry: {
          type: 'LineString' as const,
          coordinates: polyline.map((p) => [p.lng, p.lat]),
        },
      };
      const existing = map.getSource('wakelni-route') as maplibregl.GeoJSONSource | undefined;
      if (existing) {
        existing.setData(geojson);
      } else {
        map.addSource('wakelni-route', { type: 'geojson', data: geojson });
        map.addLayer({
          id: 'wakelni-route-line',
          type: 'line',
          source: 'wakelni-route',
          paint: { 'line-color': '#CF4318', 'line-width': 4 },
        });
      }
    };

    if (map.isStyleLoaded()) {
      applyRoute();
    } else {
      map.once('load', applyRoute);
    }
  }, [polyline]);

  return (
    <Box>
      <Box
        ref={containerRef}
        sx={{
          width: '100%',
          height,
          borderRadius: 2,
          overflow: 'hidden',
          border: '1px solid',
          borderColor: 'divider',
        }}
      />
      <Typography variant="caption" color="text.secondary" sx={{ mt: 0.5, display: 'block' }}>
        Map data © OpenStreetMap contributors • OpenFreeMap
      </Typography>
    </Box>
  );
}

