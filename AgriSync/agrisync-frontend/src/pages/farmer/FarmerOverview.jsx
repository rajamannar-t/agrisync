import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip, CartesianGrid } from 'recharts';
import { dashboardApi } from '../../services/api.js';
import { formatDateTime, formatInr } from '../../utils/format.js';

export default function FarmerOverview() {
  const [data, setData] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    dashboardApi.farmer().then(setData).catch((e) => setError(e.message));
  }, []);

  if (error) return <div className="p-4 rounded-lg bg-[#FEF2F2] text-sm text-[#991B1B]">{error}</div>;
  if (!data) return <div className="text-sm text-[#4B584E]">Loading dashboard...</div>;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap justify-between items-center gap-4">
        <h1 className="text-2xl font-bold text-[#14532D]">Farmer Overview</h1>
        <Link to="/farmer/find" className="px-4 py-2.5 bg-[#14532D] text-white rounded-lg text-sm font-semibold hover:bg-[#166534]">Find Machinery</Link>
      </div>

      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 tabular-nums">
        {[
          ['Total Bookings', data.totalBookings],
          ['Active Rentals', data.activeBookings],
          ['Total Spent', formatInr(data.totalSpent)],
          ['Estimated Savings', formatInr(data.estimatedSavings)],
        ].map(([label, val]) => (
          <div key={label} className="bg-white border border-[#DCE3DC] rounded-xl p-5">
            <div className="text-xs text-[#556358]">{label}</div>
            <div className="text-2xl font-bold text-[#14532D] mt-1">{val}</div>
          </div>
        ))}
      </div>

      <div className="bg-white border border-[#DCE3DC] rounded-xl p-6">
        <h2 className="text-base font-semibold mb-4">Monthly Rental Spending</h2>
        {data.spendingByMonth.length === 0 ? (
          <p className="text-sm text-[#556358]">Completed rental spending will appear here.</p>
        ) : (
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data.spendingByMonth}>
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

      <div className="bg-white border border-[#DCE3DC] rounded-xl overflow-x-auto">
        <div className="p-5 border-b border-[#EDF1EC] font-semibold text-base">Recent Bookings</div>
        <table className="w-full text-sm">
          <thead className="bg-[#F5F7F5] text-xs text-[#4B584E]">
            <tr><th className="text-left px-4 py-3">Ref</th><th className="text-left px-4 py-3">Machinery</th><th className="text-left px-4 py-3">Start</th><th className="text-right px-4 py-3">Total</th><th className="text-left px-4 py-3">Status</th></tr>
          </thead>
          <tbody>
            {data.recentBookings.length === 0 ? (
              <tr><td colSpan="5" className="px-4 py-6 text-center text-[#556358]">No bookings yet.</td></tr>
            ) : data.recentBookings.map((b) => (
              <tr key={b.id} className="border-t border-[#EDF1EC] hover:bg-[#FAFBF9]">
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
