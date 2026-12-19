import React, { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext.jsx';

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      const user = await login(email, password);
      const next = location.state?.from || (user.role === 'ADMIN' ? '/admin' : user.role === 'OWNER' ? '/owner' : '/farmer');
      navigate(next, { replace: true });
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="max-w-md mx-auto px-6 py-16">
      <div className="bg-white border border-[#DCE3DC] rounded-xl p-8 space-y-5">
        <div>
          <h1 className="text-2xl font-bold text-[#14532D]">Sign in to AgriSync</h1>
          <p className="text-sm text-[#4B584E]">Access your farmer, owner, or admin workspace.</p>
        </div>
        {error && <div className="p-3 rounded-lg bg-[#FEF2F2] border border-[#FECACA] text-sm text-[#991B1B]">{error}</div>}
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-xs font-medium text-[#3F4D42] mb-1">Email</label>
            <input type="email" required value={email} onChange={(e) => setEmail(e.target.value)} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm" />
          </div>
          <div>
            <label className="block text-xs font-medium text-[#3F4D42] mb-1">Password</label>
            <input type="password" required value={password} onChange={(e) => setPassword(e.target.value)} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2.5 text-sm" />
          </div>
          <button type="submit" disabled={busy} className="w-full py-3 bg-[#14532D] text-white rounded-lg text-sm font-semibold hover:bg-[#166534] disabled:opacity-60">
            {busy ? 'Signing in...' : 'Sign In'}
          </button>
        </form>
        <div className="text-xs text-[#4B584E] flex justify-between pt-2 border-t border-[#EDF1EC]">
          <Link to="/register/farmer" className="text-[#14532D] font-medium hover:underline">Register as Farmer</Link>
          <Link to="/register/owner" className="text-[#14532D] font-medium hover:underline">Register as Owner</Link>
        </div>
      </div>
    </div>
  );
}
