import React, { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { locationApi, machineryApi, referenceApi } from '../../services/api.js';
import MachineryCard from '../../components/MachineryCard.jsx';

export default function BrowseMachineryPage() {
  const [searchParams] = useSearchParams();
  const [items, setItems] = useState([]);
  const [categories, setCategories] = useState([]);
  const [activities, setActivities] = useState([]);
  const [districts, setDistricts] = useState([]);
  const [filters, setFilters] = useState({
    categoryId: searchParams.get('categoryId') || '',
    activityId: searchParams.get('activityId') || '',
    districtId: searchParams.get('districtId') || '',
    q: searchParams.get('q') || '',
    operatorIncluded: '',
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    referenceApi.categories().then(setCategories).catch(() => {});
    referenceApi.activities().then(setActivities).catch(() => {});
    locationApi.districts().then(setDistricts).catch(() => {});
  }, []);

  const load = async (f = filters) => {
    setLoading(true);
    setError('');
    try {
      const params = {};
      if (f.categoryId) params.categoryId = f.categoryId;
      if (f.activityId) params.activityId = f.activityId;
      if (f.districtId) params.districtId = f.districtId;
      if (f.q) params.q = f.q;
      if (f.operatorIncluded !== '') params.operatorIncluded = f.operatorIncluded === 'true';
      setItems(await machineryApi.search(params));
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const submit = (e) => { e.preventDefault(); load(filters); };

  return (
    <div className="max-w-7xl mx-auto px-6 py-10 space-y-6">
      <div>
        <h1 className="text-3xl font-bold text-[#14532D]">Browse Machinery</h1>
        <p className="text-sm text-[#4B584E]">Approved listings across Andhra Pradesh. Open Find Machinery after signing in for personalized distance and cost ranking.</p>
      </div>

      <form onSubmit={submit} className="bg-white border border-[#DCE3DC] rounded-xl p-5 grid grid-cols-1 md:grid-cols-6 gap-3 items-end">
        <select value={filters.activityId} onChange={(e) => setFilters({ ...filters, activityId: e.target.value })} className="border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm">
          <option value="">All activities</option>
          {activities.map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}
        </select>
        <select value={filters.categoryId} onChange={(e) => setFilters({ ...filters, categoryId: e.target.value })} className="border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm">
          <option value="">All categories</option>
          {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
        <select value={filters.districtId} onChange={(e) => setFilters({ ...filters, districtId: e.target.value })} className="border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm">
          <option value="">All districts</option>
          {districts.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
        </select>
        <select value={filters.operatorIncluded} onChange={(e) => setFilters({ ...filters, operatorIncluded: e.target.value })} className="border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm">
          <option value="">Any operator option</option>
          <option value="true">Operator included</option>
          <option value="false">Without operator</option>
        </select>
        <input value={filters.q} onChange={(e) => setFilters({ ...filters, q: e.target.value })} placeholder="Search name/village" className="border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm" />
        <button type="submit" className="py-2.5 px-4 bg-[#14532D] text-white rounded-lg text-sm font-semibold hover:bg-[#166534]">Filter</button>
      </form>

      {error && <div className="p-4 rounded-lg bg-[#FEF2F2] border border-[#FECACA] text-sm text-[#991B1B]">{error}</div>}
      {loading ? (
        <div className="text-sm text-[#4B584E]">Loading machinery...</div>
      ) : items.length === 0 ? (
        <div className="bg-white border border-[#DCE3DC] rounded-xl p-10 text-center text-sm text-[#4B584E]">No machinery matched your filters.</div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {items.map((item) => <MachineryCard key={item.id} item={item} />)}
        </div>
      )}
    </div>
  );
}
