import React, { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { bookingApi, engagementApi } from '../../services/api.js';
import { downloadBookingReceipt } from '../../utils/receipt.js';
import { formatDateTime, formatInr } from '../../utils/format.js';

export default function BookingDetailsPage() {
  const { id } = useParams();
  const [b, setB] = useState(null);
  const [cancelReason, setCancelReason] = useState('');
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const [msg, setMsg] = useState('');
  const [error, setError] = useState('');

  const load = () => bookingApi.byId(id).then(setB).catch((e) => setError(e.message));
  useEffect(() => { load(); }, [id]);

  const cancel = async () => {
    setError('');
    try { await bookingApi.cancel(b.id, cancelReason || 'Schedule changed'); setMsg('Booking cancelled.'); load(); } catch (e) { setError(e.message); }
  };

  const payUpi = async () => {
    setError('');
    try { await bookingApi.simulatePayment({ bookingId: b.id, method: 'SIMULATED_UPI', simulateFailure: false }); setMsg('Simulated UPI payment marked COMPLETED.'); load(); } catch (e) { setError(e.message); }
  };

  const submitReview = async (e) => {
    e.preventDefault();
    setError('');
    try { await engagementApi.createReview({ bookingId: b.id, rating: Number(rating), comment }); setMsg('Review submitted.'); load(); } catch (err) { setError(err.message); }
  };

  if (!b) return <div className="p-6 text-sm text-[#4B584E]">{error || 'Loading booking...'}</div>;

  return (
    <div className="space-y-6 max-w-4xl">
      <div className="flex flex-wrap justify-between items-center gap-3">
        <div>
          <h1 className="text-2xl font-bold text-[#14532D]">{b.referenceNumber}</h1>
          <p className="text-sm text-[#4B584E]">{b.machineryName} · Status: <strong>{b.status}</strong></p>
        </div>
        <button type="button" onClick={() => downloadBookingReceipt(b)} className="px-4 py-2 border border-[#14532D] text-[#14532D] rounded-lg text-sm font-medium">Download Receipt</button>
      </div>

      {msg && <div className="p-3 rounded-lg bg-[#ECFDF5] text-sm text-[#065F46]">{msg}</div>}
      {error && <div className="p-3 rounded-lg bg-[#FEF2F2] text-sm text-[#991B1B]">{error}</div>}

      <div className="bg-white border border-[#DCE3DC] rounded-xl p-6 grid grid-cols-1 md:grid-cols-2 gap-4 text-sm tabular-nums">
        <div><strong>Schedule:</strong> {formatDateTime(b.startTime)} — {formatDateTime(b.endTime)}</div>
        <div><strong>Farm:</strong> {b.farmAddress}</div>
        <div><strong>Base Cost:</strong> {formatInr(b.baseCost)}</div>
        <div><strong>Transport ({b.transportBillingModeSnapshot}):</strong> {formatInr(b.transportCost)} ({b.billableDistanceKm} km)</div>
        <div><strong>Total Confirmed:</strong> <span className="font-bold text-[#14532D]">{formatInr(b.totalCost)}</span></div>
        <div><strong>Payment:</strong> {b.payment?.method} · {b.payment?.status} (Simulated)</div>
      </div>

      {b.paymentMethod === 'SIMULATED_UPI' && b.payment?.status !== 'COMPLETED' && b.status !== 'CANCELLED' && (
        <div className="bg-white border border-[#DCE3DC] rounded-xl p-5 flex items-center justify-between gap-4">
          <div className="text-xs text-[#4B584E]">Simulated UPI payment only — no real banking credentials or charge.</div>
          <button type="button" onClick={payUpi} className="px-4 py-2 bg-[#14532D] text-white rounded-lg text-sm font-medium">Complete Simulated UPI</button>
        </div>
      )}

      {['PENDING', 'CONFIRMED', 'DISPATCHED'].includes(b.status) && (
        <div className="bg-white border border-[#DCE3DC] rounded-xl p-5 flex flex-wrap gap-3 items-center">
          <input value={cancelReason} onChange={(e) => setCancelReason(e.target.value)} placeholder="Cancellation reason" className="flex-1 min-w-[220px] border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
          <button type="button" onClick={cancel} className="px-4 py-2 border border-[#B91C1C] text-[#B91C1C] rounded-lg text-sm font-medium">Cancel Booking</button>
        </div>
      )}

      {b.status === 'COMPLETED' && !b.hasReview && (
        <form onSubmit={submitReview} className="bg-white border border-[#DCE3DC] rounded-xl p-6 space-y-3">
          <h2 className="font-semibold text-base">Rate Completed Rental</h2>
          <select value={rating} onChange={(e) => setRating(e.target.value)} className="border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm">
            {[5, 4, 3, 2, 1].map((n) => <option key={n} value={n}>{n} / 5</option>)}
          </select>
          <textarea rows="3" value={comment} onChange={(e) => setComment(e.target.value)} placeholder="Share your experience..." className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 text-sm" />
          <button type="submit" className="px-5 py-2.5 bg-[#14532D] text-white rounded-lg text-sm font-semibold">Submit Review</button>
        </form>
      )}
    </div>
  );
}
