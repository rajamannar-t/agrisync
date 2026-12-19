import React from 'react';
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.jsx';
import LanguageSwitcher from '../components/LanguageSwitcher.jsx';
import { LogOut } from 'lucide-react';

export default function DashboardLayout({ title, navItems }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/');
  };

  return (
    <div className="min-h-screen flex bg-[#FBFBF7]">
      <aside className="hidden lg:flex w-64 shrink-0 flex-col bg-white border-r border-[#DCE3DC]">
        <div className="h-16 px-6 flex items-center border-b border-[#DCE3DC]">
          <Link to="/" className="text-xl font-bold text-[#14532D]">AgriSync</Link>
        </div>
        <div className="px-4 py-3 text-xs text-[#556358] border-b border-[#EDF1EC]">
          <div className="font-semibold text-[#1C241E] truncate">{user?.fullName}</div>
          <div>{title}</div>
        </div>
        <nav className="flex-1 overflow-y-auto p-3 space-y-1">
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.end}
              className={({ isActive }) =>
                `block px-3 py-2.5 rounded-lg text-sm font-medium whitespace-nowrap ${
                  isActive ? 'bg-[#14532D] text-white' : 'text-[#3F4D42] hover:bg-[#EFF5F0]'
                }`
              }
            >
              {item.label}
            </NavLink>
          ))}
        </nav>
        <div className="p-3 border-t border-[#DCE3DC]">
          <button
            type="button"
            onClick={handleLogout}
            className="w-full flex items-center justify-center gap-2 py-2.5 px-3 text-sm text-[#4B584E] hover:bg-[#EFF5F0] rounded-lg"
          >
            <LogOut className="w-4 h-4" /> Sign Out
          </button>
        </div>
      </aside>

      <div className="flex-1 min-w-0 flex flex-col">
        <header className="h-16 bg-white border-b border-[#DCE3DC] px-6 flex items-center justify-between gap-4">
          <div className="text-sm font-semibold text-[#1C241E]">{title}</div>
          <div className="flex items-center gap-3">
            <LanguageSwitcher />
            <button type="button" onClick={handleLogout} className="lg:hidden text-sm text-[#14532D] font-medium">
              Sign Out
            </button>
          </div>
        </header>

        <nav className="lg:hidden flex overflow-x-auto gap-2 px-4 py-2 bg-white border-b border-[#DCE3DC]">
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.end}
              className={({ isActive }) =>
                `px-3 py-1.5 rounded-md text-xs font-medium whitespace-nowrap shrink-0 ${
                  isActive ? 'bg-[#14532D] text-white' : 'bg-[#EFF5F0] text-[#3F4D42]'
                }`
              }
            >
              {item.label}
            </NavLink>
          ))}
        </nav>

        <main className="flex-1 p-6 max-w-6xl w-full mx-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
