import axios from 'axios';
import type { ApiErrorResponse } from '../types';

export interface ParsedApiError {
  message: string;
  status?: number;
  validationErrors?: Record<string, string>;
}

export function extractApiError(error: unknown, fallback = 'Something went wrong. Please try again.'): ParsedApiError {
  if (axios.isAxiosError<ApiErrorResponse>(error)) {
    const data = error.response?.data;
    if (data) {
      const firstValidation = data.validationErrors
        ? Object.values(data.validationErrors)[0]
        : undefined;
      return {
        message: firstValidation || data.message || error.message || fallback,
        status: error.response?.status ?? data.status,
        validationErrors: data.validationErrors,
      };
    }
    return {
      message: error.message || fallback,
      status: error.response?.status,
    };
  }
  if (error instanceof Error) {
    return { message: error.message };
  }
  return { message: fallback };
}
