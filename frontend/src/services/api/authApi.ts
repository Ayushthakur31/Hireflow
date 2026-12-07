import { apiClient, tokenStorage } from './client';
import type { ApiResponse, AuthResponse, UserSummary } from '../../types';
import type { LoginFormValues, RegisterFormValues } from '../../schemas/authSchemas';

export const authApi = {
  async login(payload: LoginFormValues): Promise<AuthResponse> {
    const res = await apiClient.post<ApiResponse<AuthResponse>>('/auth/login', payload);
    return res.data.data;
  },

  async register(payload: RegisterFormValues): Promise<AuthResponse> {
    const res = await apiClient.post<ApiResponse<AuthResponse>>('/auth/register', payload);
    return res.data.data;
  },

  async me(): Promise<UserSummary> {
    const res = await apiClient.get<ApiResponse<UserSummary>>('/auth/me');
    return res.data.data;
  },

  async logout(): Promise<void> {
    const refreshToken = tokenStorage.getRefreshToken();
    try {
      await apiClient.post('/auth/logout', refreshToken ? { refreshToken } : undefined);
    } finally {
      tokenStorage.clear();
    }
  },
};
