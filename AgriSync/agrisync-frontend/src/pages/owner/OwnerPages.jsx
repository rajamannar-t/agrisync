import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip, CartesianGrid } from 'recharts';
import { bookingApi, dashboardApi, engagementApi, machineryApi, referenceApi } from '../../services/api.js';
import LocationPicker from '../../components/LocationPicker.jsx';
import LeafletRouteMap from '../../components/LeafletRouteMap.jsx';
import { formatDateTime, formatInr } from '../../utils/format.js';

export function OwnerOverview() {
  const [data, setData] = useState(null);
  const [err, setErr] = useState('');
  useEffect(() => { dashboardApi.owner().then(setData).catch((e) => setErr(e.message)); }, []);
  if (err) return <div className="p-4 rounded-lg bg-[#FEF2F2] text-sm text-[#991B1B]">{err}</div>;
  if (!data) return <div className="text-sm text-[#4B584E]">Loading owner dashboard...</div>;

  return (
    <div className="space-y-6">
      <div className="flex justify-between items-center flex-wrap gap-3">
        <h1 className="text-2xl font-bold text-[#14532D]">Owner Overview</h1>
        <Link to="/owner/machinery/new" className="px-4 py-2.5 bg-[#14532D] text-white rounded-lg text-sm font-semibold">Add Machinery</Link>
      </div>
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 tabular-nums">
        {[
          ['Total Listings', data.totalMachinery],
          ['Pending Requests', data.pendingRequests],
          ['Total Earnings', formatInr(data.totalEarnings)],
          ['Utilization', `${data.utilizationPercent}%`],
        ].map(([lbl, val]) => (
          <div key={lbl} className="bg-white border border-[#DCE3DC] rounded-xl p-5">
            <div className="text-xs text-[#556358]">{lbl}</div>
            <div className="text-2xl font-bold text-[#14532D] mt-1">{val}</div>
          </div>
        ))}
      </div>
      <div className="bg-white border border-[#DCE3DC] rounded-xl p-6">
        <h2 className="font-semibold mb-4">Monthly Earnings</h2>
        {data.earningsByMonth.length === 0 ? <p className="text-sm text-[#556358]">Completed rental earnings will appear here.</p> : (
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data.earningsByMonth}>
                <CartesianGrid strokeDasharray="3 3" stroke="#E5EAE5" />
                <XAxis dataKey="label" tick={{ fontSize: 12 }} />
                <YAxis tick={{ fontSize: 12 }} />
                <Tooltip />
                <Bar dataKey="value" fill="#14532D" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        )}
      </div>
    </div>
  );
}

export function OwnerMachineryList() {
  const [items, setItems] = useState([]);
  const [err, setErr] = useState('');
  const load = () => machineryApi.mine().then(setItems).catch((e) => setErr(e.message));
  useEffect(() => { load(); }, []);

  return (
    <div className="space-y-4">
      <div className="flex justify-between items-center">
        <h1 className="text-2xl font-bold text-[#14532D]">My Machinery</h1>
        <Link to="/owner/machinery/new" className="px-4 py-2 bg-[#14532D] text-white rounded-lg text-sm font-semibold">Add Machinery</Link>
      </div>
      {err && <div className="p-3 bg-[#FEF2F2] text-sm text-[#991B1B] rounded-lg">{err}</div>}
      <div className="bg-white border border-[#DCE3DC] rounded-xl overflow-x-auto">
        <table className="w-full text-sm">
          <thead className="bg-[#F5F7F5] text-xs text-[#4B584E]">
            <tr><th className="text-left px-4 py-3">Name</th><th className="text-left px-4 py-3">Category</th><th className="text-right px-4 py-3">Rate</th><th className="text-left px-4 py-3">Approval</th><th className="text-left px-4 py-3">Availability</th><th className="px-4 py-3">Actions</th></tr>
          </thead>
          <tbody>
            {items.map((m) => (
              <tr key={m.id} className="border-t border-[#EDF1EC]">
                <td className="px-4 py-3 font-medium">{m.name}</td>
                <td className="px-4 py-3">{m.categoryName}</td>
                <td className="px-4 py-3 text-right tabular-nums">{formatInr(m.price)} / {m.pricingType}</td>
                <td className="px-4 py-3">{m.approvalStatus}</td>
                <td className="px-4 py-3">{m.active ? m.availabilityStatus : 'DEACTIVATED'}</td>
                <td className="px-4 py-3 text-right space-x-2 whitespace-nowrap">
                  <Link to={`/owner/machinery/${m.id}/edit`} className="text-[#14532D] hover:underline">Edit</Link>
                  {m.active && <button type="button" onClick={() => machineryApi.deactivate(m.id).then(load)} className="text-[#991B1B] hover:underline">Deactivate</button>}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

// Strictly ONLY requested fields — NO horsepower or mechanical specs.
export function MachineryFormPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [categories, setCategories] = useState([]);
  const [form, setForm] = useState({
    name: '', categoryId: '', shortDescription: '', imageUrl: '',
    price: '', pricingType: 'PER_HOUR', transportChargePerKm: '15',
    operatorIncluded: true, fuelIncluded: false,
    districtId: '', mandalId: '', villageId: '', latitude: 16.3067, longitude: 80.4365,
    availabilityStatus: 'AVAILABLE',
  });
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    referenceApi.categories().then(setCategories).catch(() => {});
    if (id) {
      machineryApi.byId(id).then((m) => setForm({
        name: m.name, categoryId: m.categoryId, shortDescription: m.shortDescription, imageUrl: m.imageUrl || '',
        price: m.price, pricingType: m.pricingType, transportChargePerKm: m.transportChargePerKm,
        operatorIncluded: m.operatorIncluded, fuelIncluded: m.fuelIncluded,
        districtId: m.districtId, mandalId: m.mandalId, villageId: m.villageId,
        latitude: Number(m.latitude), longitude: Number(m.longitude), availabilityStatus: m.availabilityStatus,
      })).catch((e) => setError(e.message));
    }
  }, [id]);

  const handleUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const res = await machineryApi.uploadImage(file);
      setForm((prev) => ({ ...prev, imageUrl: res.imageUrl }));
    } catch (err) { setError(err.message); }
  };

  const submit = async (e) => {
    e.preventDefault();
    setSaving(true); setError('');
    try {
      const payload = {
        ...form,
        categoryId: Number(form.categoryId),
        price: Number(form.price),
        transportChargePerKm: Number(form.transportChargePerKm),
        districtId: Number(form.districtId),
        mandalId: Number(form.mandalId),
        villageId: Number(form.villageId),
        latitude: Number(form.latitude),
        longitude: Number(form.longitude),
      };
      if (id) await machineryApi.update(id, payload);
      else await machineryApi.create(payload);
      navigate('/owner/machinery');
    } catch (err) { setError(err.message); } finally { setSaving(false); }
  };

  return (
    <form onSubmit={submit} className="max-w-3xl bg-white border border-[#DCE3DC] rounded-xl p-6 space-y-4">
      <h1 className="text-2xl font-bold text-[#14532D]">{id ? 'Edit Machinery' : 'Add Machinery Listing'}</h1>
      {error && <div className="p-3 bg-[#FEF2F2] text-sm text-[#991B1B] rounded-lg">{error}</div>}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        <input required placeholder="Machinery Name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} className="border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm" />
        <select required value={form.categoryId} onChange={(e) => setForm({ ...form, categoryId: e.target.value })} className="border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm">
          <option value="">Select category</option>
          {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
      </div>
      <textarea required rows="3" placeholder="Short description of the machine and typical use" value={form.shortDescription} onChange={(e) => setForm({ ...form, shortDescription: e.target.value })} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm" />
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <input required type="number" step="0.01" min="1" placeholder="Rental Price (₹)" value={form.price} onChange={(e) => setForm({ ...form, price: e.target.value })} className="border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm" />
        <select value={form.pricingType} onChange={(e) => setForm({ ...form, pricingType: e.target.value })} className="border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm">
          <option value="PER_HOUR">Per Hour</option>
          <option value="PER_DAY">Per Day</option>
          <option value="PER_ACRE">Per Acre</option>
        </select>
        <input required type="number" step="0.01" min="0" placeholder="Transport Charge (₹/km)" value={form.transportChargePerKm} onChange={(e) => setForm({ ...form, transportChargePerKm: e.target.value })} className="border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm" />
      </div>
      <div className="flex flex-wrap gap-6 text-sm">
        <label className="inline-flex items-center gap-2"><input type="checkbox" checked={form.operatorIncluded} onChange={(e) => setForm({ ...form, operatorIncluded: e.target.checked })} /> Operator Included</label>
        <label className="inline-flex items-center gap-2"><input type="checkbox" checked={form.fuelIncluded} onChange={(e) => setForm({ ...form, fuelIncluded: e.target.checked })} /> Fuel Included</label>
        <select value={form.availabilityStatus} onChange={(e) => setForm({ ...form, availabilityStatus: e.target.value })} className="border border-[#CBD5CC] rounded-lg px-3 py-1.5 text-sm">
          <option value="AVAILABLE">Available</option>
          <option value="UNAVAILABLE">Unavailable</option>
          <option value="MAINTENANCE">Maintenance</option>
        </select>
      </div>
      <div>
        <label className="block text-xs font-medium text-[#3F4D42] mb-1">Upload Image (JPG/PNG/WebP, max 5MB)</label>
        <input type="file" accept="image/jpeg,image/png,image/webp" onChange={handleUpload} className="text-sm" />
        {form.imageUrl && <div className="text-xs text-[#14532D] mt-1">Uploaded: {form.imageUrl}</div>}
      </div>
      <LocationPicker value={form} onChange={setForm} />
      <LeafletRouteMap
        farmPosition={[Number(form.latitude || 16.3067), Number(form.longitude || 80.4365)]}
        onPickLocation={(pos) => setForm({ ...form, latitude: pos.lat, longitude: pos.lng })}
        height="260px"
      />
      <button type="submit" disabled={saving} className="px-6 py-3 bg-[#14532D] text-white rounded-lg text-sm font-semibold disabled:opacity-60">
        {saving ? 'Saving...' : 'Submit Listing for Approval'}
      </button>
    </form>
  );
}

export function OwnerBookingsPage({ mode }) {
  const [rows, setRows] = useState([]);
  const [err, setErr] = useState('');
  const load = () => bookingApi.list().then(setRows).catch((e) => setErr(e.message));
  useEffect(() => { load(); }, []);

  const filtered = rows.filter((b) => {
    if (mode === 'requests') return b.status === 'PENDING';
    if (mode === 'active') return ['CONFIRMED', 'DISPATCHED', 'IN_PROGRESS'].includes(b.status);
    return b.status === 'COMPLETED';
  });

  const act = (id, status) => bookingApi.updateStatus(id, { status }).then(load).catch((e) => setErr(e.message));

  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-bold text-[#14532D]">
        {mode === 'requests' ? 'Booking Requests' : mode === 'active' ? 'Active Rentals' : 'Completed Rentals'}
      </h1>
      {err && <div className="p-3 bg-[#FEF2F2] text-sm text-[#991B1B] rounded-lg">{err}</div>}
      <div className="space-y-3">
        {filtered.length === 0 ? <p className="text-sm text-[#556358]">No records in this view.</p> : filtered.map((b) => (
          <div key={b.id} className="bg-white border border-[#DCE3DC] rounded-xl p-5 flex flex-wrap justify-between items-center gap-4 text-sm">
            <div>
              <div className="font-semibold text-[#14532D]">{b.referenceNumber} · {b.machineryName}</div>
              <div className="text-[#4B584E]">Farmer: {b.farmerName} · {formatDateTime(b.startTime)} · {formatInr(b.totalCost)}</div>
              <div className="text-xs text-[#6B786E]">Status: {b.status} · {b.farmAddress}</div>
            </div>
            <div className="flex gap-2">
              {b.status === 'PENDING' && (
                <>
                  <button type="button" onClick={() => act(b.id, 'CONFIRMED')} className="px-3 py-1.5 bg-[#14532D] text-white rounded-md text-xs font-medium">Accept</button>
                  <button type="button" onClick={() => act(b.id, 'REJECTED')} className="px-3 py-1.5 border border-[#991B1B] text-[#991B1B] rounded-md text-xs font-medium">Reject</button>
                </>
              )}
              {b.status === 'CONFIRMED' && <button type="button" onClick={() => act(b.id, 'DISPATCHED')} className="px-3 py-1.5 bg-[#14532D] text-white rounded-md text-xs font-medium">Mark Dispatched</button>}
              {b.status === 'DISPATCHED' && <button type="button" onClick={() => act(b.id, 'IN_PROGRESS')} className="px-3 py-1.5 bg-[#14532D] text-white rounded-md text-xs font-medium">Start Rental</button>}
              {b.status === 'IN_PROGRESS' && <button type="button" onClick={() => act(b.id, 'COMPLETED')} className="px-3 py-1.5 bg-[#14532D] text-white rounded-md text-xs font-medium">Complete Rental</button>}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}

export function OwnerAvailabilityPage() {
  const [machines, setMachines] = useState([]);
  const [selectedId, setSelectedId] = useState('');
  const [slots, setSlots] = useState([]);
  const [form, setForm] = useState({ startTime: '', endTime: '', slotType: 'MAINTENANCE', reason: '' });
  const [msg, setMsg] = useState('');

  useEffect(() => {
    machineryApi.mine().then((list) => { setMachines(list); if (list[0]) setSelectedId(String(list[0].id)); }).catch(() => {});
  }, []);
  useEffect(() => {
    if (selectedId) machineryApi.availability(selectedId).then(setSlots).catch(() => {});
  }, [selectedId]);

  const add = async (e) => {
    e.preventDefault();
    await machineryApi.addBlock(selectedId, {
      ...form,
      startTime: `${form.startTime}:00`,
      endTime: `${form.endTime}:00`,
    });
    setMsg('Blocked window saved.');
    setSlots(await machineryApi.availability(selectedId));
  };

  return (
    <div className="space-y-5 max-w-3xl">
      <h1 className="text-2xl font-bold text-[#14532D]">Availability Calendar & Maintenance Blocks</h1>
      <select value={selectedId} onChange={(e) => setSelectedId(e.target.value)} className="border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm bg-white">
        {machines.map((m) => <option key={m.id} value={m.id}>{m.name}</option>)}
      </select>
      {msg && <div className="p-3 bg-[#ECFDF5] text-sm text-[#065F46] rounded-lg">{msg}</div>}
      <form onSubmit={add} className="bg-white border border-[#DCE3DC] rounded-xl p-5 grid grid-cols-1 md:grid-cols-2 gap-3">
        <input type="datetime-local" required value={form.startTime} onChange={(e) => setForm({ ...form, startTime: e.target.value })} className="border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
        <input type="datetime-local" required value={form.endTime} onChange={(e) => setForm({ ...form, endTime: e.target.value })} className="border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
        <select value={form.slotType} onChange={(e) => setForm({ ...form, slotType: e.target.value })} className="border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm">
          <option value="MAINTENANCE">Maintenance</option>
          <option value="UNAVAILABLE">Unavailable</option>
        </select>
        <input placeholder="Reason" value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} className="border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
        <button type="submit" className="md:col-span-2 py-2.5 bg-[#14532D] text-white rounded-lg text-sm font-semibold">Block Selected Slot</button>
      </form>
      <div className="space-y-2">
        {slots.map((s) => (
          <div key={s.id} className="bg-white border border-[#DCE3DC] rounded-lg px-4 py-3 text-sm flex justify-between">
            <span>{formatDateTime(s.startTime)} — {formatDateTime(s.endTime)} ({s.reason || '—'})</span>
            <span className="font-medium text-[#854D0E]">{s.slotType}</span>
          </div>
        ))}
      </div>
    </div>
  );
}

export function OwnerReviewsPage() {
  const [reviews, setReviews] = useState([]);
  useEffect(() => { engagementApi.ownerReviews().then(setReviews).catch(() => {}); }, []);
  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-bold text-[#14532D]">Customer Reviews</h1>
      {reviews.length === 0 ? <p className="text-sm text-[#4B584E]">No reviews yet.</p> : reviews.map((r) => (
        <div key={r.id} className="bg-white border border-[#DCE3DC] rounded-xl p-5 text-sm">
          <div className="flex justify-between font-semibold"><span>{r.machineryName} — {r.farmerName}</span><span>{r.rating}/5</span></div>
          {r.comment && <p className="text-[#4B584E] mt-1">{r.comment}</p>}
        </div>
      ))}
    </div>
  );
}
