import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { referenceApi, locationApi } from '../../services/api.js';

export default function HomePage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [categories, setCategories] = useState([]);
  const [districts, setDistricts] = useState([]);
  const [selectedDistrict, setSelectedDistrict] = useState('');
  const [query, setQuery] = useState('');

  useEffect(() => {
    referenceApi.categories().then(setCategories).catch(() => setCategories([]));
    locationApi.districts().then(setDistricts).catch(() => setDistricts([]));
  }, []);

  const handleSearch = (e) => {
    e.preventDefault();
    const params = new URLSearchParams();
    if (selectedDistrict) params.set('districtId', selectedDistrict);
    if (query.trim()) params.set('q', query.trim());
    navigate(`/browse?${params.toString()}`);
  };

  return (
    <div>
      <section className="bg-white border-b border-[#DCE3DC]">
        <div className="max-w-7xl mx-auto px-6 py-16 lg:py-24 grid grid-cols-1 lg:grid-cols-12 gap-12 items-center">
          <div className="lg:col-span-7 space-y-6">
            <h1 className="text-4xl lg:text-5xl font-bold tracking-tight text-[#14532D] leading-tight">
              {t('heroTitle')}
            </h1>
            <p className="text-lg text-[#4B584E] max-w-2xl leading-relaxed">
              {t('heroSubtitle')}
            </p>
            <div className="flex flex-wrap gap-3 pt-2">
              <Link to="/browse" className="px-6 py-3.5 bg-[#14532D] text-white rounded-lg text-sm font-semibold hover:bg-[#166534] whitespace-nowrap">
                {t('findMachinery')}
              </Link>
              <Link to="/register/owner" className="px-6 py-3.5 border border-[#14532D] text-[#14532D] rounded-lg text-sm font-semibold hover:bg-[#EFF5F0] whitespace-nowrap">
                {t('listMachinery')}
              </Link>
            </div>
          </div>

          <div className="lg:col-span-5">
            <form onSubmit={handleSearch} className="bg-[#FBFBF7] border border-[#DCE3DC] rounded-xl p-6 space-y-4">
              <h2 className="text-base font-semibold text-[#1C241E]">{t('searchLocation')}</h2>
              <div>
                <label className="block text-xs font-medium text-[#4B584E] mb-1">District</label>
                <select value={selectedDistrict} onChange={(e) => setSelectedDistrict(e.target.value)} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm bg-white">
                  <option value="">All Andhra Pradesh districts</option>
                  {districts.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium text-[#4B584E] mb-1">Machine or village</label>
                <input
                  type="text"
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  placeholder="e.g. Rotavator, Tenali"
                  className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm bg-white"
                />
              </div>
              <button type="submit" className="w-full py-3 bg-[#14532D] text-white rounded-lg text-sm font-semibold hover:bg-[#166534]">
                Search Available Machinery
              </button>
            </form>
          </div>
        </div>
      </section>

      <section className="max-w-7xl mx-auto px-6 py-16">
        <h2 className="text-2xl font-semibold text-[#1C241E] mb-6">{t('popularCategories')}</h2>
        {categories.length === 0 ? (
          <p className="text-sm text-[#556358]">Connect the Spring Boot backend on port 8080 to load live Andhra Pradesh categories.</p>
        ) : (
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-4">
            {categories.map((cat) => (
              <Link
                key={cat.id}
                to={`/browse?categoryId=${cat.id}`}
                className="bg-white border border-[#DCE3DC] rounded-xl p-5 hover:border-[#14532D] transition-colors"
              >
                <h3 className="font-semibold text-[#14532D] text-sm mb-1">{cat.name}</h3>
                <p className="text-xs text-[#556358] line-clamp-2">{cat.description}</p>
              </Link>
            ))}
          </div>
        )}
      </section>

      <section className="bg-white border-y border-[#DCE3DC]">
        <div className="max-w-7xl mx-auto px-6 py-16">
          <h2 className="text-2xl font-semibold text-[#1C241E] mb-8">{t('navHowItWorks')}</h2>
          <div className="grid grid-cols-1 md:grid-cols-4 gap-6">
            {[
              ['01. Enter Farm Task', 'Choose a farming activity or machine type, your AP location, land size, and schedule.'],
              ['02. Compare True Total', 'See rental cost plus calculated road transport cost side-by-side before requesting.'],
              ['03. Individual Booking', 'Send a booking request directly to the verified owner with slot locking.'],
              ['04. Complete & Review', 'Track dispatch through completion, settle by Cash or simulated UPI, and leave a review.'],
            ].map(([title, body]) => (
              <div key={title} className="space-y-2">
                <h3 className="font-semibold text-[#14532D]">{title}</h3>
                <p className="text-sm text-[#4B584E] leading-relaxed">{body}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="max-w-7xl mx-auto px-6 py-16 grid grid-cols-1 md:grid-cols-2 gap-8">
        <div className="bg-white border border-[#DCE3DC] rounded-xl p-8 space-y-3">
          <h2 className="text-xl font-semibold text-[#14532D]">{t('benefitsFarmers')}</h2>
          <ul className="space-y-2 text-sm text-[#4B584E]">
            <li>Book machinery individually for the exact hours, days, or acres needed.</li>
            <li>Transparent price breakdown showing operator and fuel responsibility upfront.</li>
            <li>Ranked recommendations balancing total cost, distance, ratings, and task fit.</li>
          </ul>
        </div>
        <div className="bg-white border border-[#DCE3DC] rounded-xl p-8 space-y-3">
          <h2 className="text-xl font-semibold text-[#854D0E]">{t('benefitsOwners')}</h2>
          <ul className="space-y-2 text-sm text-[#4B584E]">
            <li>List idle tractors and implements with your own rental and per-km transport rates.</li>
            <li>Control availability slots and maintenance blocks to prevent double bookings.</li>
            <li>Track requests, active rentals, completed earnings, and utilization charts.</li>
          </ul>
        </div>
      </section>
    </div>
  );
}
