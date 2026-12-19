import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext.jsx';
import LocationPicker from '../../components/LocationPicker.jsx';

export default function RegisterPage({ role }) {
  const { register } = useAuth();
  const navigate = useNavigate();
  const isOwner = role === 'OWNER';
  const [form, setForm] = useState({
    fullName: '', email: '', phone: '', password: '',
    businessName: '', landSizeAcres: '2.0', address: '',
    districtId: '', mandalId: '', villageId: '', latitude: null, longitude: null,
  });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      await register({
        fullName: form.fullName,
        email: form.email,
        phone: form.phone,
        password: form.password,
        role,
        businessName: isOwner ? form.businessName : null,
        landSizeAcres: isOwner ? null : Number(form.landSizeAcres || 1),
        address: form.address,
        districtId: form.districtId || null,
        mandalId: form.mandalId || null,
        villageId: form.villageId || null,
        latitude: form.latitude,
        longitude: form.longitude,
      });
      navigate(isOwner ? '/owner' : '/farmer', { replace: true });
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="max-w-2xl mx-auto px-6 py-12">
      <div className="bg-white border border-[#DCE3DC] rounded-xl p-8 space-y-6">
        <div>
          <h1 className="text-2xl font-bold text-[#14532D]">
            {isOwner ? 'Machinery Owner Registration' : 'Farmer Registration'}
          </h1>
          <p className="text-sm text-[#4B584E]">
            {isOwner ? 'List your agricultural machinery for individual farm rentals.' : 'Create your account to search and book nearby machinery.'}
          </p>
        </div>
        {error && <div className="p-3 rounded-lg bg-[#FEF2F2] border border-[#FECACA] text-sm text-[#991B1B]">{error}</div>}
        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <input required placeholder="Full Name" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} className="border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm" />
            <input required type="email" placeholder="Email Address" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} className="border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm" />
            <input required pattern="^[6-9][0-9]{9}$" placeholder="10-digit mobile number" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} className="border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm" />
            <input required minLength={8} type="password" placeholder="Password (min 8 characters)" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} className="border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm" />
          </div>
          {isOwner ? (
            <input placeholder="Business / Fleet Name" value={form.businessName} onChange={(e) => setForm({ ...form, businessName: e.target.value })} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm" />
          ) : (
            <input type="number" step="0.1" min="0.1" placeholder="Land Size (acres)" value={form.landSizeAcres} onChange={(e) => setForm({ ...form, landSizeAcres: e.target.value })} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm" />
          )}
          <LocationPicker value={form} onChange={setForm} />
          <input placeholder="Farm / Yard Address" value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm" />
          <button type="submit" disabled={busy} className="w-full py-3 bg-[#14532D] text-white rounded-lg text-sm font-semibold hover:bg-[#166534] disabled:opacity-60">
            {busy ? 'Creating Account...' : 'Create Account'}
          </button>
        </form>
        <p className="text-xs text-[#4B584E]">Already have an account? <Link to="/login" className="text-[#14532D] font-medium hover:underline">Sign In</Link></p>
      </div>
    </div>
  );
}
