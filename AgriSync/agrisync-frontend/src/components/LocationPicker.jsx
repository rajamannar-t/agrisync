import React from 'react';
import { useApLocations } from '../hooks/useApLocations.js';
import { MapPin } from 'lucide-react';

export default function LocationPicker({ value, onChange, showGeolocation = true }) {
  const { districts, mandals, villages } = useApLocations(value.districtId, value.mandalId);

  const handleDistrict = (e) => {
    const id = e.target.value ? Number(e.target.value) : '';
    const d = districts.find((x) => x.id === id);
    onChange({
      ...value, districtId: id, mandalId: '', villageId: '',
      latitude: d?.latitude ?? value.latitude,
      longitude: d?.longitude ?? value.longitude,
    });
  };

  const handleMandal = (e) => {
    const id = e.target.value ? Number(e.target.value) : '';
    const m = mandals.find((x) => x.id === id);
    onChange({
      ...value, mandalId: id, villageId: '',
      latitude: m?.latitude ?? value.latitude,
      longitude: m?.longitude ?? value.longitude,
    });
  };

  const handleVillage = (e) => {
    const id = e.target.value ? Number(e.target.value) : '';
    const v = villages.find((x) => x.id === id);
    onChange({
      ...value, villageId: id,
      latitude: v?.latitude ?? value.latitude,
      longitude: v?.longitude ?? value.longitude,
    });
  };

  const useGps = () => {
    if (!navigator.geolocation) return;
    navigator.geolocation.getCurrentPosition((pos) => {
      onChange({
        ...value,
        latitude: Number(pos.coords.latitude.toFixed(6)),
        longitude: Number(pos.coords.longitude.toFixed(6)),
      });
    });
  };

  return (
    <div className="space-y-3">
      <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
        <div>
          <label className="block text-xs font-medium text-[#3F4D42] mb-1">District (Andhra Pradesh)</label>
          <select value={value.districtId || ''} onChange={handleDistrict} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm bg-white">
            <option value="">Select district</option>
            {districts.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
          </select>
        </div>
        <div>
          <label className="block text-xs font-medium text-[#3F4D42] mb-1">Mandal</label>
          <select value={value.mandalId || ''} onChange={handleMandal} disabled={!value.districtId} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm bg-white disabled:bg-[#F1F4F1]">
            <option value="">Select mandal</option>
            {mandals.map((m) => <option key={m.id} value={m.id}>{m.name}</option>)}
          </select>
        </div>
        <div>
          <label className="block text-xs font-medium text-[#3F4D42] mb-1">Village</label>
          <select value={value.villageId || ''} onChange={handleVillage} disabled={!value.mandalId} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm bg-white disabled:bg-[#F1F4F1]">
            <option value="">Select village</option>
            {villages.map((v) => <option key={v.id} value={v.id}>{v.name}</option>)}
          </select>
        </div>
      </div>

      {showGeolocation && (
        <div className="flex flex-wrap items-center gap-3 text-xs text-[#4B584E]">
          <button type="button" onClick={useGps} className="inline-flex items-center gap-1.5 px-3 py-2 border border-[#14532D] text-[#14532D] rounded-lg hover:bg-[#EFF5F0] font-medium">
            <MapPin className="w-3.5 h-3.5" /> Use Current Location
          </button>
          <span className="tabular-nums">
            Coordinates: {value.latitude ? Number(value.latitude).toFixed(4) : '—'}, {value.longitude ? Number(value.longitude).toFixed(4) : '—'}
          </span>
        </div>
      )}
    </div>
  );
}
