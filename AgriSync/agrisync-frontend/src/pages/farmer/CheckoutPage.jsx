import React, { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { bookingApi, machineryApi, optimizationApi } from '../../services/api.js';
import { formatInr, makeIdempotencyKey } from '../../utils/format.js';

export default function CheckoutPage() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const machineryId = params.get('machineryId');
  const [machinery, setMachinery] = useState(null);
  const [estimate, setEstimate] = useState(null);
  const [idemKey] = useState(() => makeIdempotencyKey());
  const [form, setForm] = useState({
    startTime: params.get('startTime') || new Date(Date.now() + 86400000).toISOString().slice(0, 16),
    endTime: params.get('endTime') || new Date(Date.now() + 86400000 + 4 * 3600000).toISOString().slice(0, 16),
    durationHours: params.get('hours') || 4,
    durationDays: params.get('days') || 1,
    landSizeAcres: params.get('acres') || 2,
    farmLatitude: params.get('lat') || 16.3067,
    farmLongitude: params.get('lng') || 80.4365,
    farmAddress: '',
    paymentMethod: 'CASH_ON_SERVICE',
    farmerNotes: '',
  });
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (machineryId) machineryApi.byId(machineryId).then(setMachinery).catch((e) => setError(e.message));
  }, [machineryId]);

  const recalc = async () => {
    if (!machineryId) return;
    setError('');
    try {
      const est = await optimizationApi.estimatePrice({
        machineryId: Number(machineryId),
        farmLatitude: Number(form.farmLatitude),
        farmLongitude: Number(form.farmLongitude),
        durationHours: Number(form.durationHours),
        durationDays: Number(form.durationDays),
        landSizeAcres: Number(form.landSizeAcres),
        additionalCharges: 0,
      });
      setEstimate(est);
    } catch (e) {
      setError(e.message);
    }
  };

  useEffect(() => { if (machineryId) recalc(); }, [machineryId]);

  const submit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    try {
      const booking = await bookingApi.create({
        machineryId: Number(machineryId),
        activityId: params.get('activityId') ? Number(params.get('activityId')) : null,
        startTime: form.startTime.length === 16 ? `${form.startTime}:00` : form.startTime,
        endTime: form.endTime.length === 16 ? `${form.endTime}:00` : form.endTime,
        durationHours: Number(form.durationHours),
        durationDays: Number(form.durationDays),
        landSizeAcres: Number(form.landSizeAcres),
        farmLatitude: Number(form.farmLatitude),
        farmLongitude: Number(form.farmLongitude),
        farmAddress: form.farmAddress,
        paymentMethod: form.paymentMethod,
        farmerNotes: form.farmerNotes,
        idempotencyKey: idemKey,
      }, idemKey);
      navigate(`/farmer/bookings/${booking.id}`, { replace: true });
    } catch (err) {
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  if (!machineryId) return <div className="p-6 text-sm text-[#4B584E]">Select a machinery listing first to proceed to checkout.</div>;

  return (
    <div className="space-y-6 max-w-4xl">
      <h1 className="text-2xl font-bold text-[#14532D]">Review Cost Breakdown & Book</h1>
      {error && <div className="p-4 rounded-lg bg-[#FEF2F2] text-sm text-[#991B1B]">{error}</div>}

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <form onSubmit={submit} className="lg:col-span-7 bg-white border border-[#DCE3DC] rounded-xl p-6 space-y-4">
          <div className="font-semibold text-base">{machinery?.name || 'Loading...'}</div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="block text-xs mb-1">Start</label><input type="datetime-local" required value={form.startTime} onChange={(e) => setForm({ ...form, startTime: e.target.value })} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" /></div>
            <div><label className="block text-xs mb-1">End</label><input type="datetime-local" required value={form.endTime} onChange={(e) => setForm({ ...form, endTime: e.target.value })} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" /></div>
            <div><label className="block text-xs mb-1">Hours</label><input type="number" step="0.5" min="0.5" value={form.durationHours} onChange={(e) => setForm({ ...form, durationHours: e.target.value })} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" /></div>
            <div><label className="block text-xs mb-1">Land Size (acres)</label><input type="number" step="0.1" min="0.1" value={form.landSizeAcres} onChange={(e) => setForm({ ...form, landSizeAcres: e.target.value })} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" /></div>
          </div>
          <button type="button" onClick={recalc} className="text-xs font-medium text-[#14532D] hover:underline">Recalculate cost estimate</button>
          <div>
            <label className="block text-xs mb-1">Farm Address</label>
            <input required value={form.farmAddress} onChange={(e) => setForm({ ...form, farmAddress: e.target.value })} placeholder="Village, landmark, field road" className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
          </div>
          <div>
            <label className="block text-xs mb-1">Payment Method (No real gateway)</label>
            <select value={form.paymentMethod} onChange={(e) => setForm({ ...form, paymentMethod: e.target.value })} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm">
              <option value="CASH_ON_SERVICE">Cash on Service</option>
              <option value="SIMULATED_UPI">Simulated UPI (demo only — no real charge)</option>
            </select>
          </div>
          <textarea rows="2" placeholder="Notes for owner (optional)" value={form.farmerNotes} onChange={(e) => setForm({ ...form, farmerNotes: e.target.value })} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
          <button type="submit" disabled={submitting} className="w-full py-3 bg-[#14532D] text-white rounded-lg text-sm font-semibold hover:bg-[#166534] disabled:opacity-60">
            {submitting ? 'Submitting Individual Request...' : 'Confirm Individual Booking Request'}
          </button>
        </form>

        <div className="lg:col-span-5 bg-white border border-[#DCE3DC] rounded-xl p-6 space-y-3 h-fit text-sm tabular-nums">
          <h2 className="font-semibold text-base text-[#14532D]">Price Breakdown</h2>
          {estimate ? (
            <>
              <div className="flex justify-between"><span>Base ({estimate.billableUnits} {estimate.unitLabel} × {formatInr(estimate.unitPrice)})</span><span>{formatInr(estimate.baseCost)}</span></div>
              <div className="flex justify-between"><span>Transport ({estimate.transportBillingMode}, {estimate.billableDistanceKm} km)</span><span>{formatInr(estimate.transportCost)}</span></div>
              <div className="flex justify-between"><span>Additional charges</span><span>{formatInr(estimate.additionalCharges)}</span></div>
              <div className="flex justify-between pt-3 border-t border-[#EDF1EC] text-base font-bold text-[#14532D]"><span>Total Payable</span><span>{formatInr(estimate.totalCost)}</span></div>
              <div className="pt-2 text-xs text-[#4B584E] space-y-1">
                <p><strong>Operator:</strong> {estimate.operatorArrangement}</p>
                <p><strong>Fuel:</strong> {estimate.fuelArrangement}</p>
                {estimate.distanceIsApproximate && <p className="text-[#854D0E]">{estimate.routeDisclaimer}</p>}
              </div>
            </>
          ) : <p className="text-[#556358]">Calculating...</p>}
        </div>
      </div>
    </div>
  );
}
