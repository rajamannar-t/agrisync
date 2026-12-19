import React from 'react';
import { Link, Outlet } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../context/AuthContext.jsx';
import LanguageSwitcher from '../components/LanguageSwitcher.jsx';

export default function PublicLayout() {
  const { t } = useTranslation();
  const { isAuthenticated, user, logout } = useAuth();
  const dashPath = user?.role === 'ADMIN' ? '/admin' : user?.role === 'OWNER' ? '/owner' : '/farmer';

  return (
    <div className="min-h-screen flex flex-col bg-[#FBFBF7]">
      <header className="bg-white border-b border-[#DCE3DC] sticky top-0 z-30">
        <div className="max-w-7xl mx-auto px-6 h-16 flex items-center justify-between gap-8">
          <Link to="/" className="text-xl font-bold tracking-tight text-[#14532D] whitespace-nowrap shrink-0">
            {t('brand')}
          </Link>

          <nav className="hidden md:flex items-center gap-6 text-sm font-medium text-[#3F4D42]">
            <Link to="/browse" className="hover:text-[#14532D] whitespace-nowrap shrink-0">{t('navBrowse')}</Link>
            <Link to="/how-it-works" className="hover:text-[#14532D] whitespace-nowrap shrink-0">{t('navHowItWorks')}</Link>
            <Link to="/about" className="hover:text-[#14532D] whitespace-nowrap shrink-0">{t('navAbout')}</Link>
            <Link to="/contact" className="hover:text-[#14532D] whitespace-nowrap shrink-0">{t('navContact')}</Link>
          </nav>

          <div className="flex items-center gap-3 shrink-0">
            <LanguageSwitcher />
            {isAuthenticated ? (
              <>
                <Link to={dashPath} className="px-4 py-2 text-sm font-medium text-white bg-[#14532D] rounded-lg hover:bg-[#166534] whitespace-nowrap shrink-0">
                  Dashboard
                </Link>
                <button type="button" onClick={logout} className="text-sm text-[#4B584E] hover:text-[#14532D] whitespace-nowrap shrink-0">
                  {t('navLogout')}
                </button>
              </>
            ) : (
              <Link to="/login" className="px-4 py-2 text-sm font-medium text-white bg-[#14532D] rounded-lg hover:bg-[#166534] whitespace-nowrap shrink-0">
                {t('navLogin')}
              </Link>
            )}
          </div>
        </div>
      </header>

      <main className="flex-1"><Outlet /></main>

      <footer className="bg-white border-t border-[#DCE3DC] py-10 mt-12">
        <div className="max-w-7xl mx-auto px-6 flex flex-col md:flex-row justify-between gap-6 text-sm text-[#4B584E]">
          <div>
            <p className="font-semibold text-[#14532D] mb-1">AgriSync</p>
            <p className="max-w-md">Individual agricultural machinery rental marketplace for small and marginal farmers across Andhra Pradesh.</p>
          </div>
          <div className="flex flex-wrap gap-6 items-start">
            <Link to="/browse" className="hover:text-[#14532D]">Browse Machinery</Link>
            <Link to="/register/farmer" className="hover:text-[#14532D]">Farmer Registration</Link>
            <Link to="/register/owner" className="hover:text-[#14532D]">Owner Registration</Link>
            <Link to="/contact" className="hover:text-[#14532D]">Contact</Link>
          </div>
        </div>
      </footer>
    </div>
  );
}
