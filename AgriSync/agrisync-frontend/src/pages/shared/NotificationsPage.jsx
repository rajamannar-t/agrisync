import React, { useEffect, useState } from 'react';
import { engagementApi } from '../../services/api.js';
import { formatDateTime } from '../../utils/format.js';

export function NotificationsPage() {
  const [data, setData] = useState({ unreadCount: 0, items: [] });
  const load = () => engagementApi.notifications().then(setData).catch(() => {});
  useEffect(() => { load(); }, []);

  return (
    <div className="space-y-4">
      <div className="flex justify-between items-center">
        <h1 className="text-2xl font-bold text-[#14532D]">Notifications ({data.unreadCount} unread)</h1>
        <button type="button" onClick={() => engagementApi.markAllRead().then(load)} className="text-sm text-[#14532D] font-medium hover:underline">Mark all read</button>
      </div>
      <div className="space-y-2">
        {data.items.length === 0 ? <p className="text-sm text-[#4B584E]">No notifications yet.</p> : data.items.map((n) => (
          <div key={n.id} className={`bg-white border rounded-xl p-4 flex justify-between gap-4 ${n.read ? 'border-[#DCE3DC]' : 'border-[#14532D]'}`}>
            <div>
              <div className="font-semibold text-sm">{n.title}</div>
              <p className="text-sm text-[#4B584E]">{n.message}</p>
              <div className="text-xs text-[#6B786E] mt-1">{formatDateTime(n.createdAt)}</div>
            </div>
            {!n.read && <button type="button" onClick={() => engagementApi.markRead(n.id).then(load)} className="text-xs text-[#14532D] font-medium shrink-0">Mark read</button>}
          </div>
        ))}
      </div>
    </div>
  );
}
