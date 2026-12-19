import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { bookingApi } from '../../services/api.js';
import { formatDateTime, formatInr } from '../../utils/format.js';

export default function MyBookingsPage() {
  const [bookings, setBookings] = useState([]);
  const [error, setError] = useState('');

  useEffect(() => {
    bookingApi.list().then(setBookings).catch((e) => setError(e.message));
  }, []);

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-[#14532D]">My Bookings</h1>
      {error && <div className="p-4 rounded-lg bg-[#FEF2F2] text-sm text-[#991B1B]">{error}</div>}
      <div className="bg-white border border-[#DCE3DC] rounded-xl overflow-x-auto">
        <table className="w-full text-sm">
          <thead className="bg-[#F5F7F5] text-xs text-[#4B584E]">
            <tr><th className="text-left px-4 py-3">Reference</th><th className="text-left px-4 py-3">Machinery</th><th className="text-left px-4 py-3">Schedule</th><th className="text-right px-4 py-3">Total</th><th className="text-left px-4 py-3">Status</th></tr>
          </thead>
          <tbody>
            {bookings.length === 0 ? (
              <tr><td colSpan="5" className="px-4 py-8 text-center text-[#556358]">No bookings yet.</td></tr>
            ) : bookings.map((b) => (
              <tr key={b.id} className="border-t border-[#EDF1EC]">
                <td className="px-4 py-3 font-medium"><Link to={`/farmer/bookings/${b.id}`} className="text-[#14532D] hover:underline">{b.referenceNumber}</Link></td>
                <td className="px-4 py-3">{b.machineryName}</td>
                <td className="px-4 py-3">{formatDateTime(b.startTime)}</td>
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
