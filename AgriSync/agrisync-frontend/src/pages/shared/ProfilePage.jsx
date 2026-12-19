import React, { useState } from 'react';
import { useAuth } from '../../context/AuthContext.jsx';
import { authApi } from '../../services/api.js';
import LocationPicker from '../../components/LocationPicker.jsx';

export function ProfilePage() {
  const { user, refreshUser } = useAuth();
  const base = user?.farmerProfile || user?.ownerProfile || {};
  const [form, setForm] = useState({
    fullName: user?.fullName || '',
    phone: user?.phone || '',
    preferredLanguage: user?.preferredLanguage || 'en',
    districtId: base.districtId || '',
    mandalId: base.mandalId || '',
    villageId: base.villageId || '',
    address: base.farmAddress || base.address || '',
    landSizeAcres: user?.farmerProfile?.landSizeAcres || 1,
    businessName: user?.ownerProfile?.businessName || '',
    latitude: base.latitude || '',
    longitude: base.longitude || '',
  });
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  const submit = async (e) => {
    e.preventDefault();
    setMsg(''); setErr('');
    try {
      await authApi.updateProfile({ ...form, districtId: form.districtId || null, mandalId: form.mandalId || null, villageId: form.villageId || null });
      await refreshUser();
      setMsg('Profile updated.');
    } catch (e2) { setErr(e2.message); }
  };

  return (
    <form onSubmit={submit} className="max-w-2xl bg-white border border-[#DCE3DC] rounded-xl p-6 space-y-4">
      <h1 className="text-2xl font-bold text-[#14532D]">Profile & Location</h1>
      {msg && <div className="p-3 rounded-lg bg-[#ECFDF5] text-sm text-[#065F46]">{msg}</div>}
      {err && <div className="p-3 rounded-lg bg-[#FEF2F2] text-sm text-[#991B1B]">{err}</div>}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
        <input required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} placeholder="Full Name" className="border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
        <input value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} placeholder="Phone" className="border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
      </div>
      {user?.role === 'FARMER' && (
        <input type="number" step="0.1" value={form.landSizeAcres} onChange={(e) => setForm({ ...form, landSizeAcres: e.target.value })} placeholder="Land Size (acres)" className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
      )}
      {user?.role === 'OWNER' && (
        <input value={form.businessName} onChange={(e) => setForm({ ...form, businessName: e.target.value })} placeholder="Business Name" className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
      )}
      <LocationPicker value={form} onChange={setForm} />
      <input value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} placeholder="Address" className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
      <button type="submit" className="px-5 py-2.5 bg-[#14532D] text-white rounded-lg text-sm font-semibold">Save Changes</button>
    </form>
  );
}
