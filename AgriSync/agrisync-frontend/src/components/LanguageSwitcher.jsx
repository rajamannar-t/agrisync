import React from 'react';
import { useTranslation } from 'react-i18next';

export default function LanguageSwitcher() {
  const { i18n } = useTranslation();
  const switchTo = (lng) => {
    i18n.changeLanguage(lng);
    try { window.localStorage.setItem('agrisync_lang', lng); } catch { /* ignore */ }
  };
  return (
    <div className="inline-flex items-center border border-[#DCE3DC] rounded-lg p-0.5 bg-white">
      <button
        type="button"
        onClick={() => switchTo('en')}
        className={`px-2.5 py-1 text-xs font-medium rounded-md whitespace-nowrap ${i18n.language === 'en' ? 'bg-[#14532D] text-white' : 'text-[#4B584E] hover:text-[#14532D]'}`}
      >
        EN
      </button>
      <button
        type="button"
        onClick={() => switchTo('te')}
        className={`px-2.5 py-1 text-xs font-medium rounded-md whitespace-nowrap ${i18n.language === 'te' ? 'bg-[#14532D] text-white' : 'text-[#4B584E] hover:text-[#14532D]'}`}
      >
        తెలుగు
      </button>
    </div>
  );
}
