import React from 'react';

export function AboutPage() {
  return (
    <div className="max-w-4xl mx-auto px-6 py-14 space-y-6">
      <h1 className="text-3xl font-bold text-[#14532D]">About AgriSync</h1>
      <p className="text-[#4B584E] leading-relaxed">
        AgriSync connects small and marginal farmers across Andhra Pradesh directly with nearby agricultural machinery owners for individual rentals.
        By replacing guesswork with calculated road distance, transparent BigDecimal cost breakdowns, and deterministic multi-factor ranking,
        farmers know the true total cost before confirming a booking.
      </p>
      <p className="text-[#4B584E] leading-relaxed">
        Only approved, active, and conflict-free machinery listings are shown in search results. Payments are limited strictly to Cash on Service and clearly labeled Simulated UPI for safe evaluation.
      </p>
    </div>
  );
}

export function HowItWorksPage() {
  return (
    <div className="max-w-4xl mx-auto px-6 py-14 space-y-6">
      <h1 className="text-3xl font-bold text-[#14532D]">How AgriSync Works</h1>
      <ol className="space-y-4 text-sm text-[#4B584E] list-decimal list-inside">
        <li>Select a farming activity (such as ploughing, transplanting, or harvesting) or a machinery category.</li>
        <li>Pick your Andhra Pradesh district, mandal, and village — or drop a pin / use GPS — and choose a 5–100 km radius.</li>
        <li>AgriSync filters out unavailable slots, calculates road distance via OSRM/OpenRouteService, computes total cost (base + transport), and ranks options using 0.45 Cost + 0.25 Distance + 0.15 Rating + 0.15 Suitability.</li>
        <li>Submit an individual booking request. Concurrency locking prevents overlapping double bookings.</li>
        <li>The owner accepts, dispatches, starts, and completes the rental; the farmer may then submit one verified review.</li>
      </ol>
    </div>
  );
}

export function ContactPage() {
  return (
    <div className="max-w-3xl mx-auto px-6 py-14 space-y-4">
      <h1 className="text-3xl font-bold text-[#14532D]">Contact Support</h1>
      <p className="text-sm text-[#4B584E]">
        For listing disputes, scheduling problems, or account assistance, sign in and file a complaint directly from your booking details page so administrators can track and resolve it in the audit queue.
      </p>
      <div className="bg-white border border-[#DCE3DC] rounded-xl p-6 text-sm text-[#1C241E] space-y-1">
        <p><strong>Region:</strong> Andhra Pradesh, India</p>
        <p><strong>Support Channel:</strong> In-app Complaints & Notifications</p>
      </div>
    </div>
  );
}
