import React, { useEffect, useState } from 'react';
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip, CartesianGrid } from 'recharts';
import { adminApi, bookingApi, dashboardApi, engagementApi, locationApi, referenceApi } from '../../services/api.js';
import { formatInr } from '../../utils/format.js';

export function AdminOverview() {
  const [data, setData] = useState(null);
  const [err, setErr] = useState('');
  useEffect(() => { dashboardApi.admin().then(setData).catch((e) => setErr(e.message)); }, []);
  if (err) return <div className="p-4 bg-[#FEF2F2] text-sm text-[#991B1B] rounded-lg">{err}</div>;
  if (!data) return <div className="text-sm text-[#4B584E]">Loading analytics...</div>;

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-[#14532D]">Admin Analytics & Overview</h1>
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 tabular-nums">
        {[
          ['Farmers', data.totalFarmers],
          ['Owners', data.totalOwners],
          ['Pending Approvals', data.pendingMachineryApprovals],
          ['Gross Completed Vol.', formatInr(data.totalGrossVolume)],
        ].map(([l, v]) => (
          <div key={l} className="bg-white border border-[#DCE3DC] rounded-xl p-5">
            <div className="text-xs text-[#556358]">{l}</div>
            <div className="text-2xl font-bold text-[#14532D] mt-1">{v}</div>
          </div>
        ))}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="bg-white border border-[#DCE3DC] rounded-xl p-6">
          <h2 className="font-semibold mb-3">Demand by District</h2>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data.demandByDistrict}>
                <CartesianGrid strokeDasharray="3 3" stroke="#E5EAE5" />
                <XAxis dataKey="label" tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} />
                <Tooltip />
                <Bar dataKey="count" fill="#14532D" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
        <div className="bg-white border border-[#DCE3DC] rounded-xl p-6">
          <h2 className="font-semibold mb-3">Demand by Category</h2>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data.demandByCategory}>
                <CartesianGrid strokeDasharray="3 3" stroke="#E5EAE5" />
                <XAxis dataKey="label" tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} />
                <Tooltip />
                <Bar dataKey="count" fill="#854D0E" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>
    </div>
  );
}

export function AdminUsersPage({ roleFilter, title }) {
  const [users, setUsers] = useState([]);
  const load = () => adminApi.users(roleFilter).then(setUsers).catch(() => {});
  useEffect(() => { load(); }, [roleFilter]);

  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-bold text-[#14532D]">{title}</h1>
      <div className="bg-white border border-[#DCE3DC] rounded-xl overflow-x-auto">
        <table className="w-full text-sm">
          <thead className="bg-[#F5F7F5] text-xs text-[#4B584E]">
            <tr><th className="text-left px-4 py-3">Name</th><th className="text-left px-4 py-3">Email</th><th className="text-left px-4 py-3">Phone</th><th className="text-left px-4 py-3">Status</th><th className="px-4 py-3">Action</th></tr>
          </thead>
          <tbody>
            {users.map((u) => (
              <tr key={u.id} className="border-t border-[#EDF1EC]">
                <td className="px-4 py-3 font-medium">{u.fullName}</td>
                <td className="px-4 py-3">{u.email}</td>
                <td className="px-4 py-3 tabular-nums">{u.phone}</td>
                <td className="px-4 py-3">{u.active ? 'Active' : 'Suspended'}{u.ownerProfile ? ` · ${u.ownerProfile.verificationStatus}` : ''}</td>
                <td className="px-4 py-3 text-right space-x-2 whitespace-nowrap">
                  {roleFilter === 'OWNER' && u.ownerProfile?.verificationStatus !== 'VERIFIED' && (
                    <button type="button" onClick={() => adminApi.verifyOwner(u.id, 'VERIFIED', 'Verified by admin').then(load)} className="text-[#14532D] font-medium hover:underline">Verify</button>
                  )}
                  <button type="button" onClick={() => adminApi.setAccountStatus(u.id, !u.active, 'Admin action').then(load)} className="text-[#854D0E] hover:underline">
                    {u.active ? 'Suspend' : 'Activate'}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function AdminMachineryApprovalPage() {
  const [items, setItems] = useState([]);
  const load = () => adminApi.pendingMachinery().then(setItems).catch(() => {});
  useEffect(() => { load(); }, []);

  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-bold text-[#14532D]">Pending Machinery Approvals</h1>
      {items.length === 0 ? <p className="text-sm text-[#4B584E]">No listings awaiting review.</p> : items.map((m) => (
        <div key={m.id} className="bg-white border border-[#DCE3DC] rounded-xl p-5 flex flex-wrap justify-between items-center gap-4 text-sm">
          <div>
            <div className="font-semibold text-[#14532D]">{m.name}</div>
            <div className="text-[#4B584E]">{m.categoryName} · Owner: {m.ownerName} · {formatInr(m.price)}/{m.pricingType}</div>
            <div className="text-xs text-[#6B786E]">{m.villageName}, {m.mandalName}, {m.districtName}</div>
          </div>
          <div className="flex gap-2">
            <button type="button" onClick={() => adminApi.decideMachinery(m.id, 'APPROVED', 'Approved').then(load)} className="px-3 py-1.5 bg-[#14532D] text-white rounded-md text-xs font-medium">Approve</button>
            <button type="button" onClick={() => adminApi.decideMachinery(m.id, 'REJECTED', 'Needs updated details').then(load)} className="px-3 py-1.5 border border-[#991B1B] text-[#991B1B] rounded-md text-xs font-medium">Reject</button>
          </div>
        </div>
      ))}
    </div>
  );
}

export function AdminCategoriesPage() {
  const [categories, setCategories] = useState([]);
  const [form, setForm] = useState({ name: '', slug: '', description: '', defaultHoursPerAcre: 1.2, active: true });
  const load = () => referenceApi.categories().then(setCategories).catch(() => {});
  useEffect(() => { load(); }, []);

  const add = async (e) => {
    e.preventDefault();
    await adminApi.createCategory(form);
    setForm({ name: '', slug: '', description: '', defaultHoursPerAcre: 1.2, active: true });
    load();
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-[#14532D]">Manage Machinery Categories</h1>
      <form onSubmit={add} className="bg-white border border-[#DCE3DC] rounded-xl p-5 grid grid-cols-1 md:grid-cols-4 gap-3">
        <input required placeholder="Category name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value, slug: e.target.value.toLowerCase().replace(/\s+/g, '-') })} className="border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
        <input required placeholder="Slug" value={form.slug} onChange={(e) => setForm({ ...form, slug: e.target.value })} className="border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
        <input required type="number" step="0.1" placeholder="Hrs/acre" value={form.defaultHoursPerAcre} onChange={(e) => setForm({ ...form, defaultHoursPerAcre: Number(e.target.value) })} className="border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
        <button type="submit" className="bg-[#14532D] text-white rounded-lg text-sm font-semibold">Add Category</button>
      </form>
      <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
        {categories.map((c) => (
          <div key={c.id} className="bg-white border border-[#DCE3DC] rounded-xl p-4 text-sm">
            <div className="font-semibold text-[#14532D]">{c.name}</div>
            <div className="text-xs text-[#556358]">{c.description}</div>
          </div>
        ))}
      </div>
    </div>
  );
}

export function AdminLocationsPage() {
  const [districts, setDistricts] = useState([]);
  const [result, setResult] = useState(null);
  const [err, setErr] = useState('');
  useEffect(() => { locationApi.districts().then(setDistricts).catch(() => {}); }, []);

  const upload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setErr('');
    try {
      setResult(await locationApi.importCsv(file));
      setDistricts(await locationApi.districts());
    } catch (e2) { setErr(e2.message); }
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-[#14532D]">Andhra Pradesh Locations & CSV Import</h1>
      <div className="bg-white border border-[#DCE3DC] rounded-xl p-5 space-y-2 text-sm">
        <p>Import official AP location rows with CSV header: <code>district_name,district_code,mandal_name,village_name,pincode,latitude,longitude</code></p>
        <input type="file" accept=".csv,text/csv" onChange={upload} />
        {result && <div className="text-[#14532D] font-medium">Imported: {result.districtsAdded} districts, {result.mandalsAdded} mandals, {result.villagesAdded} villages.</div>}
        {err && <div className="text-[#991B1B]">{err}</div>}
      </div>
      <div className="grid grid-cols-2 md:grid-cols-4 gap-3 text-sm">
        {districts.map((d) => (
          <div key={d.id} className="bg-white border border-[#DCE3DC] rounded-lg px-4 py-3">
            <div className="font-medium text-[#14532D]">{d.name}</div>
            <div className="text-xs text-[#6B786E] tabular-nums">{d.code} · {d.latitude}, {d.longitude}</div>
          </div>
        ))}
      </div>
    </div>
  );
}

export function AdminComplaintsPage() {
  const [items, setItems] = useState([]);
  const load = () => engagementApi.listComplaints().then(setItems).catch(() => {});
  useEffect(() => { load(); }, []);

  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-bold text-[#14532D]">Complaints Queue</h1>
      {items.length === 0 ? <p className="text-sm text-[#4B584E]">No complaints filed.</p> : items.map((c) => (
        <div key={c.id} className="bg-white border border-[#DCE3DC] rounded-xl p-5 text-sm space-y-2">
          <div className="flex justify-between font-semibold"><span>{c.subject}</span><span>{c.status}</span></div>
          <p className="text-[#4B584E]">{c.description}</p>
          {c.status !== 'RESOLVED' && (
            <button type="button" onClick={() => adminApi.resolveComplaint(c.id, 'RESOLVED', 'Resolved by administrator').then(load)} className="px-3 py-1.5 bg-[#14532D] text-white rounded-md text-xs font-medium">Mark Resolved</button>
          )}
        </div>
      ))}
    </div>
  );
}

export function AdminBookingsPage() {
  const [rows, setRows] = useState([]);
  useEffect(() => { bookingApi.list().then(setRows).catch(() => {}); }, []);
  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-bold text-[#14532D]">Monitor All Bookings</h1>
      <div className="bg-white border border-[#DCE3DC] rounded-xl overflow-x-auto">
        <table className="w-full text-sm">
          <thead className="bg-[#F5F7F5] text-xs text-[#4B584E]"><tr><th className="text-left px-4 py-3">Ref</th><th className="text-left px-4 py-3">Farmer</th><th className="text-left px-4 py-3">Machinery</th><th className="text-right px-4 py-3">Total</th><th className="text-left px-4 py-3">Status</th></tr></thead>
          <tbody>
            {rows.map((b) => (
              <tr key={b.id} className="border-t border-[#EDF1EC]">
                <td className="px-4 py-3 font-medium">{b.referenceNumber}</td>
                <td className="px-4 py-3">{b.farmerName}</td>
                <td className="px-4 py-3">{b.machineryName}</td>
                <td className="px-4 py-3 text-right tabular-nums">{formatInr(b.totalCost)}</td>
                <td className="px-4 py-3">{b.status}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
