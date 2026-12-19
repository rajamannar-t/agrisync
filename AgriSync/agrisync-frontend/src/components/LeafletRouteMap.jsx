import React from 'react';
import { MapContainer, TileLayer, Marker, Popup, Polyline, useMapEvents } from 'react-leaflet';
import L from 'leaflet';

// Fix default marker icons under Vite bundling
delete L.Icon.Default.prototype._getIconUrl;
L.Icon.Default.mergeOptions({
  iconRetinaUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon-2x.png',
  iconUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon.png',
  shadowUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-shadow.png',
});

function ClickHandler({ onPickLocation }) {
  useMapEvents({
    click(e) {
      if (onPickLocation) {
        onPickLocation({ lat: Number(e.latlng.lat.toFixed(6)), lng: Number(e.latlng.lng.toFixed(6)) });
      }
    },
  });
  return null;
}

export default function LeafletRouteMap({
  farmPosition = [16.3067, 80.4365],
  machineryList = [],
  selectedMachinery = null,
  routePolyline = [],
  onSelectMachinery = null,
  onPickLocation = null,
  height = '420px',
}) {
  return (
    <div className="rounded-xl overflow-hidden border border-[#DCE3DC] bg-white" style={{ height }}>
      <MapContainer center={farmPosition} zoom={10} style={{ height: '100%', width: '100%' }} scrollWheelZoom>
        <TileLayer
          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
          url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
        />
        <ClickHandler onPickLocation={onPickLocation} />

        {farmPosition && (
          <Marker position={farmPosition}>
            <Popup>
              <strong>Selected Farm Location</strong><br />
              {farmPosition[0].toFixed(4)}, {farmPosition[1].toFixed(4)}
            </Popup>
          </Marker>
        )}

        {machineryList.map((m) => (
          <Marker
            key={m.id}
            position={[Number(m.latitude), Number(m.longitude)]}
            eventHandlers={onSelectMachinery ? { click: () => onSelectMachinery(m) } : undefined}
          >
            <Popup>
              <strong>{m.name}</strong><br />
              {m.categoryName} · ₹{m.price}/{m.pricingType}<br />
              {m.villageName}, {m.mandalName}
            </Popup>
          </Marker>
        ))}

        {selectedMachinery && !machineryList.some((x) => x.id === selectedMachinery.id) && (
          <Marker position={[Number(selectedMachinery.latitude), Number(selectedMachinery.longitude)]}>
            <Popup><strong>{selectedMachinery.name}</strong></Popup>
          </Marker>
        )}

        {routePolyline && routePolyline.length >= 2 && (
          <Polyline positions={routePolyline} color="#14532D" weight={4} opacity={0.85} />
        )}
      </MapContainer>
    </div>
  );
}
