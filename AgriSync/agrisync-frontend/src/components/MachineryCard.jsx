import React from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { Tractor } from 'lucide-react';
import { buildImageUrl, formatInr, PRICING_UNIT_LABELS } from '../utils/format.js';

export default function MachineryCard({ item, estimatedTotal, distanceKm, badges = [], onBook }) {
  const { t } = useTranslation();
  const img = buildImageUrl(item.imageUrl);
  const dist = distanceKm ?? item.distanceKm;
  const total = estimatedTotal ?? item.estimatedTotalCost;

  return (
    <article className="bg-white border border-[#DCE3DC] rounded-xl overflow-hidden flex flex-col">
      <div className="aspect-[4/3] bg-[#EFF3EE] flex items-center justify-center relative overflow-hidden">
        {img ? (
          <img src={img} alt={item.name} className="w-full h-full object-cover" referrerPolicy="no-referrer" />
        ) : (
          <div className="flex flex-col items-center justify-center text-[#3F6249] gap-2 p-4 text-center">
            <Tractor className="w-10 h-10" />
            <span className="text-xs font-medium">{item.categoryName}</span>
          </div>
        )}
      </div>

      <div className="p-5 flex-1 flex flex-col gap-3">
        <div className="text-xs text-[#556358] flex flex-wrap items-center gap-1.5">
          <span>{item.categoryName}</span>
          <span aria-hidden="true">·</span>
          <span>{item.availabilityStatus}</span>
          {badges.length > 0 && (
            <>
              <span aria-hidden="true">·</span>
              <span className="font-medium text-[#14532D]">{badges[0]}</span>
            </>
          )}
        </div>

        <h3 className="text-base font-semibold text-[#1C241E] leading-snug">{item.name}</h3>

        <p className="text-xs text-[#556358]">
          {item.villageName}, {item.mandalName}, {item.districtName}
          {dist != null ? ` · ${Number(dist).toFixed(1)} km` : ''}
        </p>

        <div className="flex items-baseline justify-between pt-2 border-t border-[#EDF1EC] tabular-nums">
          <div>
            <span className="text-lg font-semibold text-[#14532D]">{formatInr(item.price)}</span>
            <span className="text-xs text-[#556358]"> / {PRICING_UNIT_LABELS[item.pricingType] || item.pricingType}</span>
          </div>
          <div className="text-xs text-[#556358]">
            {item.reviewCount > 0 ? `${item.averageRating}/5 (${item.reviewCount})` : 'Unrated'}
          </div>
        </div>

        {total != null && (
          <div className="text-xs text-[#1C241E] tabular-nums">
            Estimated total: <span className="font-semibold text-[#14532D]">{formatInr(total)}</span>
          </div>
        )}

        <div className="text-xs text-[#556358]">
          {item.operatorIncluded ? t('operatorIncluded') : t('operatorFarmer')} · {item.fuelIncluded ? t('fuelIncluded') : t('fuelFarmer')}
        </div>

        <div className="mt-auto pt-3 flex items-center gap-2">
          <Link
            to={`/machinery/${item.id}`}
            className="flex-1 text-center py-2.5 px-3 border border-[#14532D] text-[#14532D] rounded-lg text-sm font-medium hover:bg-[#EFF5F0] whitespace-nowrap"
          >
            {t('viewDetails')}
          </Link>
          {onBook ? (
            <button
              type="button"
              onClick={() => onBook(item)}
              className="flex-1 py-2.5 px-3 bg-[#14532D] text-white rounded-lg text-sm font-medium hover:bg-[#166534] whitespace-nowrap"
            >
              {t('bookNow')}
            </button>
          ) : (
            <Link
              to={`/farmer/checkout?machineryId=${item.id}`}
              className="flex-1 text-center py-2.5 px-3 bg-[#14532D] text-white rounded-lg text-sm font-medium hover:bg-[#166534] whitespace-nowrap"
            >
              {t('bookNow')}
            </Link>
          )}
        </div>
      </div>
    </article>
  );
}
