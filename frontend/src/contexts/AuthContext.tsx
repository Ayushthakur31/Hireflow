import React, { createContext, useCallback, useEffect, useState } from 'react';
import { authApi } from '../services/api/authApi';
import { registerUnauthorizedHandler, tokenStorage } from '../services/api/client';
import type { AuthResponse, Role, UserSummary } from '../types';
import type { LoginFormValues, RegisterFormValues } from '../schemas/authSchemas';

interface AuthContextValue {
  user: UserSummary | null;
  isLoading: boolean;
  isAuthenticated: boolean;
  login: (values: LoginFormValues) => Promise<UserSummary>;
  register: (values: RegisterFormValues) => Promise<UserSummary>;
  logout: () => Promise<void>;
  refreshUser: () => Promise<void>;
  hasRole: (...roles: Role[]) => boolean;
}

export const AuthContext = createContext<AuthContextValue | null>(null);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<UserSummary | null>(() => tokenStorage.getStoredUser());
  const [isLoading, setIsLoading] = useState<boolean>(Boolean(tokenStorage.getAccessToken()));

  const clearSession = useCallback(() => {
    tokenStorage.clear();
    setUser(null);
  }, []);

  useEffect(() => {
    registerUnauthorizedHandler(() => {
      clearSession();
    });
  }, [clearSession]);

  const refreshUser = useCallback(async () => {
    const token = tokenStorage.getAccessToken();
    if (!token) {
      setIsLoading(false);
      return;
    }
    try {
      const current = await authApi.me();
      setUser(current);
      localStorage.setItem('hireflow_user', JSON.stringify(current));
    } catch {
      clearSession();
    } finally {
      setIsLoading(false);
    }
  }, [clearSession]);

  useEffect(() => {
    void refreshUser();
  }, [refreshUser]);

  const applyAuth = (auth: AuthResponse): UserSummary => {
    tokenStorage.setSession(auth);
    setUser(auth.user);
    return auth.user;
  };

  const login = async (values: LoginFormValues): Promise<UserSummary> => {
    const auth = await authApi.login(values);
    return applyAuth(auth);
  };

  const register = async (values: RegisterFormValues): Promise<UserSummary> => {
    const auth = await authApi.register(values);
    return applyAuth(auth);
  };

  const logout = async () => {
    await authApi.logout();
    setUser(null);
  };

  const hasRole = (...roles: Role[]) => Boolean(user && roles.includes(user.role));

  return (
    <AuthContext.Provider
      value={{
        user,
        isLoading,
        isAuthenticated: Boolean(user),
        login,
        register,
        logout,
        refreshUser,
        hasRole,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};
