import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { optimizationApi, referenceApi } from '../../services/api.js';
import { useAuth } from '../../context/AuthContext.jsx';
import LocationPicker from '../../components/LocationPicker.jsx';
import LeafletRouteMap from '../../components/LeafletRouteMap.jsx';
import MachineryCard from '../../components/MachineryCard.jsx';
import { formatInr } from '../../utils/format.js';

export default function FindMachineryPage({ initialTab = 'recommendations' }) {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [activities, setActivities] = useState([]);
  const [categories, setCategories] = useState([]);
  const [tab, setTab] = useState(initialTab);
  const [location, setLocation] = useState({
    districtId: user?.farmerProfile?.districtId || '',
    mandalId: user?.farmerProfile?.mandalId || '',
    villageId: user?.farmerProfile?.villageId || '',
    latitude: user?.farmerProfile?.latitude || 16.3067,
    longitude: user?.farmerProfile?.longitude || 80.4365,
  });
  const [form, setForm] = useState({
    activityId: '', categoryId: '', landSizeAcres: user?.farmerProfile?.landSizeAcres || 2,
    startTime: new Date(Date.now() + 86400000).toISOString().slice(0, 16),
    endTime: new Date(Date.now() + 86400000 + 4 * 3600000).toISOString().slice(0, 16),
    durationHours: 4, durationDays: 1, radiusKm: 25, maxBudget: '', operatorRequired: false,
  });
  const [result, setResult] = useState(null);
  const [selected, setSelected] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    referenceApi.activities().then(setActivities).catch(() => {});
    referenceApi.categories().then(setCategories).catch(() => {});
  }, []);

  const search = async (e) => {
    e?.preventDefault();
    setError('');
    setLoading(true);
    try {
      const payload = {
        categoryId: form.categoryId ? Number(form.categoryId) : null,
        activityId: form.activityId ? Number(form.activityId) : null,
        farmLatitude: Number(location.latitude),
        farmLongitude: Number(location.longitude),
        startTime: form.startTime.length === 16 ? `${form.startTime}:00` : form.startTime,
        endTime: form.endTime.length === 16 ? `${form.endTime}:00` : form.endTime,
        landSizeAcres: Number(form.landSizeAcres),
        durationHours: Number(form.durationHours),
        durationDays: Number(form.durationDays),
        radiusKm: Number(form.radiusKm),
        maxBudget: form.maxBudget ? Number(form.maxBudget) : null,
        operatorRequired: form.operatorRequired || null,
      };
      const res = await optimizationApi.recommend(payload);
      setResult(res);
      setSelected(res.bestOverall || res.results[0] || null);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const goBook = (item) => {
    const qs = new URLSearchParams({
      machineryId: item.id,
      lat: location.latitude,
      lng: location.longitude,
      startTime: form.startTime,
      endTime: form.endTime,
      hours: form.durationHours,
      days: form.durationDays,
      acres: form.landSizeAcres,
      activityId: form.activityId || '',
    });
    navigate(`/farmer/checkout?${qs.toString()}`);
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-[#14532D]">Find & Compare Machinery</h1>

      <form onSubmit={search} className="bg-white border border-[#DCE3DC] rounded-xl p-6 space-y-4">
        <LocationPicker value={location} onChange={setLocation} />
        <div className="grid grid-cols-1 md:grid-cols-4 gap-3">
          <div>
            <label className="block text-xs font-medium text-[#3F4D42] mb-1">Farming Activity</label>
            <select value={form.activityId} onChange={(e) => setForm({ ...form, activityId: e.target.value })} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm">
              <option value="">Any activity</option>
              {activities.map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}
            </select>
          </div>
          <div>
            <label className="block text-xs font-medium text-[#3F4D42] mb-1">Category (optional)</label>
            <select value={form.categoryId} onChange={(e) => setForm({ ...form, categoryId: e.target.value })} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm">
              <option value="">Any category</option>
              {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
          </div>
          <div>
            <label className="block text-xs font-medium text-[#3F4D42] mb-1">Radius</label>
            <select value={form.radiusKm} onChange={(e) => setForm({ ...form, radiusKm: Number(e.target.value) })} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm">
              {[5, 10, 25, 50, 100].map((r) => <option key={r} value={r}>{r} km</option>)}
            </select>
          </div>
          <div>
            <label className="block text-xs font-medium text-[#3F4D42] mb-1">Max Budget (₹)</label>
            <input type="number" min="0" value={form.maxBudget} onChange={(e) => setForm({ ...form, maxBudget: e.target.value })} placeholder="Optional" className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
          </div>
          <div>
            <label className="block text-xs font-medium text-[#3F4D42] mb-1">Start Date & Time</label>
            <input type="datetime-local" required value={form.startTime} onChange={(e) => setForm({ ...form, startTime: e.target.value })} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
          </div>
          <div>
            <label className="block text-xs font-medium text-[#3F4D42] mb-1">End Date & Time</label>
            <input type="datetime-local" required value={form.endTime} onChange={(e) => setForm({ ...form, endTime: e.target.value })} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
          </div>
          <div>
            <label className="block text-xs font-medium text-[#3F4D42] mb-1">Land Size (acres)</label>
            <input type="number" step="0.1" min="0.1" value={form.landSizeAcres} onChange={(e) => setForm({ ...form, landSizeAcres: e.target.value })} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
          </div>
          <div>
            <label className="block text-xs font-medium text-[#3F4D42] mb-1">Duration (hours)</label>
            <input type="number" step="0.5" min="0.5" value={form.durationHours} onChange={(e) => setForm({ ...form, durationHours: e.target.value })} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
          </div>
        </div>
        <div className="flex flex-wrap items-center justify-between gap-4">
          <label className="inline-flex items-center gap-2 text-sm text-[#3F4D42]">
            <input type="checkbox" checked={form.operatorRequired} onChange={(e) => setForm({ ...form, operatorRequired: e.target.checked })} />
            Require operator included
          </label>
          <button type="submit" disabled={loading} className="px-6 py-2.5 bg-[#14532D] text-white rounded-lg text-sm font-semibold hover:bg-[#166534] disabled:opacity-60">
            {loading ? 'Ranking Nearby Options...' : 'Get Recommendations'}
          </button>
        </div>
      </form>

      {error && <div className="p-4 rounded-lg bg-[#FEF2F2] text-sm text-[#991B1B]">{error}</div>}

      {result && (
        <div className="space-y-6">
          <div className="flex items-center justify-between flex-wrap gap-3">
            <div className="inline-flex bg-[#EEF2EE] p-1 rounded-lg">
              {[['recommendations', 'Recommendations'], ['comparison', 'Comparison Table'], ['map', 'Map & Route']].map(([k, lbl]) => (
                <button key={k} type="button" onClick={() => setTab(k)} className={`px-3 py-1.5 rounded-md text-xs font-medium ${tab === k ? 'bg-white text-[#14532D] shadow-sm' : 'text-[#4B584E]'}`}>
                  {lbl}
                </button>
              ))}
            </div>
            <div className="text-xs text-[#556358]">
              Evaluated {result.totalCandidatesEvaluated} · Excluded {result.excludedByAvailability} unavailable · {result.excludedByBudgetOrOperator} budget/operator
            </div>
          </div>

          {result.results.length === 0 ? (
            <div className="bg-white border border-[#DCE3DC] rounded-xl p-10 text-center text-sm text-[#4B584E]">
              No available machinery found within {form.radiusKm} km. Try expanding your radius or adjusting dates/budget.
            </div>
          ) : tab === 'recommendations' ? (
            <>
              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
                {[
                  ['Best Overall', result.bestOverall],
                  ['Most Affordable', result.mostAffordable],
                  ['Nearest Available', result.nearestAvailable],
                  ['Highest Rated', result.highestRated],
                ].map(([title, rec]) => rec && (
                  <div key={title} className="bg-white border border-[#DCE3DC] rounded-xl p-4 space-y-1.5">
                    <div className="text-xs font-semibold text-[#14532D]">{title}</div>
                    <div className="font-semibold text-sm">{rec.machinery.name}</div>
                    <div className="text-lg font-bold text-[#14532D] tabular-nums">{formatInr(rec.costBreakdown.totalCost)}</div>
                    <p className="text-xs text-[#556358] leading-relaxed">{rec.explanation}</p>
                  </div>
                ))}
              </div>
              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
                {result.results.map((r) => (
                  <MachineryCard
                    key={r.machinery.id}
                    item={r.machinery}
                    estimatedTotal={r.costBreakdown.totalCost}
                    distanceKm={r.costBreakdown.roadDistanceKm}
                    badges={r.badges}
                    onBook={() => goBook(r.machinery)}
                  />
                ))}
              </div>
            </>
          ) : tab === 'comparison' ? (
            <div className="bg-white border border-[#DCE3DC] rounded-xl overflow-x-auto">
              <table className="w-full text-sm tabular-nums">
                <thead className="bg-[#F5F7F5] text-xs text-[#4B584E]">
                  <tr>
                    <th className="text-left px-4 py-3">Machinery</th>
                    <th className="text-right px-4 py-3">Base</th>
                    <th className="text-right px-4 py-3">Transport</th>
                    <th className="text-right px-4 py-3">Total Cost</th>
                    <th className="text-right px-4 py-3">Distance</th>
                    <th className="text-right px-4 py-3">Score</th>
                    <th className="text-left px-4 py-3">Includes</th>
                    <th className="px-4 py-3"></th>
                  </tr>
                </thead>
                <tbody>
                  {result.results.map((r) => (
                    <tr key={r.machinery.id} className="border-t border-[#EDF1EC]">
                      <td className="px-4 py-3 font-medium">{r.machinery.name}<div className="text-xs text-[#556358]">{r.machinery.villageName}</div></td>
                      <td className="px-4 py-3 text-right">{formatInr(r.costBreakdown.baseCost)}</td>
                      <td className="px-4 py-3 text-right">{formatInr(r.costBreakdown.transportCost)}</td>
                      <td className="px-4 py-3 text-right font-semibold text-[#14532D]">{formatInr(r.costBreakdown.totalCost)}</td>
                      <td className="px-4 py-3 text-right">{r.costBreakdown.roadDistanceKm} km{r.costBreakdown.distanceIsApproximate ? '*' : ''}</td>
                      <td className="px-4 py-3 text-right">{r.totalScore.toFixed(3)}</td>
                      <td className="px-4 py-3 text-xs">{r.machinery.operatorIncluded ? 'Op' : 'No Op'} · {r.machinery.fuelIncluded ? 'Fuel' : 'No Fuel'}</td>
                      <td className="px-4 py-3"><button type="button" onClick={() => goBook(r.machinery)} className="px-3 py-1.5 bg-[#14532D] text-white rounded-md text-xs font-medium">Book</button></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : (
            <div className="space-y-4">
              <LeafletRouteMap
                farmPosition={[Number(location.latitude), Number(location.longitude)]}
                machineryList={result.results.map((r) => r.machinery)}
                selectedMachinery={selected?.machinery}
                routePolyline={selected?.route?.polylineCoordinates || []}
                onSelectMachinery={(m) => setSelected(result.results.find((r) => r.machinery.id === m.id))}
                onPickLocation={(pos) => setLocation({ ...location, latitude: pos.lat, longitude: pos.lng })}
                height="460px"
              />
              {selected && (
                <div className="bg-white border border-[#DCE3DC] rounded-xl p-5 flex flex-wrap items-center justify-between gap-4">
                  <div className="space-y-1 text-sm">
                    <div className="font-semibold text-[#14532D]">{selected.machinery.name}</div>
                    <div className="text-[#4B584E] tabular-nums">
                      {selected.costBreakdown.roadDistanceKm} km ({selected.costBreakdown.distanceIsApproximate ? 'straight-line approx.' : selected.costBreakdown.routingProvider}) · Est. transit {selected.costBreakdown.routeDurationMinutes} min · Transport {formatInr(selected.costBreakdown.transportCost)} · Total {formatInr(selected.costBreakdown.totalCost)}
                    </div>
                    {selected.route?.disclaimer && <div className="text-xs text-[#854D0E]">{selected.route.disclaimer}</div>}
                  </div>
                  <button type="button" onClick={() => goBook(selected.machinery)} className="px-5 py-2.5 bg-[#14532D] text-white rounded-lg text-sm font-semibold">Book Selected</button>
                </div>
              )}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
