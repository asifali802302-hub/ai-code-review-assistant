import React, { createContext, useContext, useEffect, useState } from 'react';
import { authApi } from '../services/api';

const AuthContext = createContext(null);

export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(() => {
    try {
      const saved = localStorage.getItem('cr_user');
      return saved ? JSON.parse(saved) : null;
    } catch {
      return null;
    }
  });
  const [loading, setLoading] = useState(Boolean(localStorage.getItem('cr_token')));

  useEffect(() => {
    const token = localStorage.getItem('cr_token');
    if (!token) {
      setLoading(false);
      return;
    }
    authApi
      .me()
      .then((u) => {
        setUser(u);
        localStorage.setItem('cr_user', JSON.stringify(u));
      })
      .catch(() => {
        localStorage.removeItem('cr_token');
        localStorage.removeItem('cr_user');
        setUser(null);
      })
      .finally(() => setLoading(false));
  }, []);

  const saveSession = (authResponse) => {
    localStorage.setItem('cr_token', authResponse.token);
    localStorage.setItem('cr_user', JSON.stringify(authResponse.user));
    setUser(authResponse.user);
  };

  const login = async (email, password) => {
    const res = await authApi.login({ email, password });
    saveSession(res);
    return res.user;
  };

  const register = async (name, email, password, bio) => {
    const res = await authApi.register({ name, email, password, bio });
    saveSession(res);
    return res.user;
  };

  const updateUser = async (name, bio) => {
    const updated = await authApi.updateProfile({ name, bio });
    localStorage.setItem('cr_user', JSON.stringify(updated));
    setUser(updated);
    return updated;
  };

  const logout = () => {
    localStorage.removeItem('cr_token');
    localStorage.removeItem('cr_user');
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, loading, login, register, updateUser, logout }}>
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => useContext(AuthContext);
