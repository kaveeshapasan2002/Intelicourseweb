import React, { createContext, useContext, useEffect, useState } from 'react';
import { authApi } from '../api/client';
import type { KnowledgeLevel, UserProfile } from '../types';

interface AuthContextValue {
  user: UserProfile | null;
  loading: boolean;
  login: (email: string, password: string) => Promise<UserProfile>;
  register: (payload: {
    email: string;
    password: string;
    fullName: string;
    degreeProgrammeId?: string;
    knowledgeLevel?: KnowledgeLevel;
  }) => Promise<UserProfile>;
  logout: () => void;
  refreshProfile: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<UserProfile | null>(() => {
    const raw = localStorage.getItem('user_profile');
    return raw ? JSON.parse(raw) : null;
  });
  const [loading, setLoading] = useState<boolean>(true);

  useEffect(() => {
    const token = localStorage.getItem('access_token');
    if (!token) {
      setLoading(false);
      return;
    }
    authApi
      .me()
      .then((profile) => {
        setUser(profile);
        localStorage.setItem('user_profile', JSON.stringify(profile));
      })
      .catch(() => {
        localStorage.removeItem('access_token');
        localStorage.removeItem('user_profile');
        setUser(null);
      })
      .finally(() => setLoading(false));
  }, []);

  const login = async (email: string, password: string) => {
    const res = await authApi.login(email, password);
    localStorage.setItem('access_token', res.accessToken);
    localStorage.setItem('user_profile', JSON.stringify(res.user));
    setUser(res.user);
    return res.user;
  };

  const register = async (payload: {
    email: string;
    password: string;
    fullName: string;
    degreeProgrammeId?: string;
    knowledgeLevel?: KnowledgeLevel;
  }) => {
    const res = await authApi.register(payload);
    localStorage.setItem('access_token', res.accessToken);
    localStorage.setItem('user_profile', JSON.stringify(res.user));
    setUser(res.user);
    return res.user;
  };

  const logout = () => {
    localStorage.removeItem('access_token');
    localStorage.removeItem('user_profile');
    setUser(null);
  };

  const refreshProfile = async () => {
    const profile = await authApi.me();
    setUser(profile);
    localStorage.setItem('user_profile', JSON.stringify(profile));
  };

  return (
    <AuthContext.Provider value={{ user, loading, login, register, logout, refreshProfile }}>
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
};
