import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { machineryApi } from '../../services/api.js';
import LeafletRouteMap from '../../components/LeafletRouteMap.jsx';
import { buildImageUrl, formatDateTime, formatInr, PRICING_UNIT_LABELS } from '../../utils/format.js';

export default function MachineryDetailsPage() {
  const { id } = useParams();
  const [item, setItem] = useState(null);
  const [slots, setSlots] = useState([]);
  const [reviews, setReviews] = useState([]);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([machineryApi.byId(id), machineryApi.availability(id), machineryApi.reviews(id)])
      .then(([m, s, r]) => { setItem(m); setSlots(s); setReviews(r); })
      .catch((e) => setError(e.message));
  }, [id]);

  if (error) return <div className="max-w-4xl mx-auto p-6 text-sm text-[#991B1B]">{error}</div>;
  if (!item) return <div className="max-w-4xl mx-auto p-6 text-sm text-[#4B584E]">Loading details...</div>;

  const img = buildImageUrl(item.imageUrl);

  return (
    <div className="max-w-6xl mx-auto px-6 py-10 space-y-8">
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-8 items-start">
        <div className="bg-white border border-[#DCE3DC] rounded-xl overflow-hidden aspect-[4/3] flex items-center justify-center">
          {img ? <img src={img} alt={item.name} className="w-full h-full object-cover" referrerPolicy="no-referrer" /> : <span className="text-sm text-[#4B584E]">{item.categoryName}</span>}
        </div>
        <div className="space-y-4">
          <div className="text-xs text-[#556358]">{item.categoryName} · {item.availabilityStatus} · Owner verification: {item.ownerVerificationStatus}</div>
          <h1 className="text-3xl font-bold text-[#14532D]">{item.name}</h1>
          <p className="text-sm text-[#4B584E] leading-relaxed">{item.shortDescription}</p>
          <div className="bg-white border border-[#DCE3DC] rounded-xl p-5 space-y-2 text-sm tabular-nums">
            <div className="flex justify-between"><span>Base rate</span><span className="font-semibold text-[#14532D]">{formatInr(item.price)} / {PRICING_UNIT_LABELS[item.pricingType]}</span></div>
            <div className="flex justify-between"><span>Transport charge</span><span>{formatInr(item.transportChargePerKm)} / km</span></div>
            <div className="flex justify-between"><span>Operator</span><span>{item.operatorIncluded ? 'Included by owner' : 'Arranged by farmer'}</span></div>
            <div className="flex justify-between"><span>Fuel</span><span>{item.fuelIncluded ? 'Included by owner' : 'Arranged by farmer'}</span></div>
            <div className="flex justify-between"><span>Location</span><span>{item.villageName}, {item.mandalName}, {item.districtName}</span></div>
            <div className="flex justify-between"><span>Rating</span><span>{item.reviewCount > 0 ? `${item.averageRating}/5 (${item.reviewCount} reviews)` : 'Not rated yet'}</span></div>
          </div>
          <Link to={`/farmer/checkout?machineryId=${item.id}`} className="inline-flex justify-center w-full py-3 bg-[#14532D] text-white rounded-lg text-sm font-semibold hover:bg-[#166534]">
            Check Availability & Book Now
          </Link>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-8">
        <div>
          <h2 className="text-lg font-semibold mb-3">Location</h2>
          <LeafletRouteMap farmPosition={[Number(item.latitude), Number(item.longitude)]} machineryList={[item]} height="320px" />
        </div>
        <div className="space-y-4">
          <h2 className="text-lg font-semibold">Unavailable / Booked Slots</h2>
          {slots.length === 0 ? (
            <p className="text-sm text-[#4B584E]">No upcoming booked or maintenance blocks.</p>
          ) : (
            <div className="space-y-2">
              {slots.map((s) => (
                <div key={s.id} className="bg-white border border-[#DCE3DC] rounded-lg px-4 py-3 text-sm flex justify-between">
                  <span>{formatDateTime(s.startTime)} — {formatDateTime(s.endTime)}</span>
                  <span className="font-medium text-[#854D0E]">{s.slotType}</span>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      <div className="space-y-3">
        <h2 className="text-lg font-semibold">Farmer Reviews</h2>
        {reviews.length === 0 ? (
          <p className="text-sm text-[#4B584E]">No reviews yet.</p>
        ) : (
          <div className="space-y-3">
            {reviews.map((r) => (
              <div key={r.id} className="bg-white border border-[#DCE3DC] rounded-xl p-4 text-sm">
                <div className="flex justify-between font-medium"><span>{r.farmerName}</span><span>{r.rating}/5</span></div>
                {r.comment && <p className="text-[#4B584E] mt-1">{r.comment}</p>}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
