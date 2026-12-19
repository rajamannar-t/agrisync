import React, { createContext, useCallback, useContext, useState } from 'react';
import { authApi, setAuthToken } from '../services/api.js';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [token, setToken] = useState(null);

  const applyAuth = useCallback((authRes) => {
    setAuthToken(authRes.token);
    setToken(authRes.token);
    setUser(authRes.user);
    return authRes.user;
  }, []);

  const login = useCallback(async (email, password) => {
    const res = await authApi.login({ email, password });
    return applyAuth(res);
  }, [applyAuth]);

  const register = useCallback(async (payload) => {
    const res = await authApi.register(payload);
    return applyAuth(res);
  }, [applyAuth]);

  const refreshUser = useCallback(async () => {
    const me = await authApi.me();
    setUser(me);
    return me;
  }, []);

  const logout = useCallback(() => {
    setAuthToken(null);
    setToken(null);
    setUser(null);
  }, []);

  return (
    <AuthContext.Provider value={{ user, token, isAuthenticated: Boolean(user && token), login, register, refreshUser, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
