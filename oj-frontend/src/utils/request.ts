import axios from 'axios';
import type { AxiosInstance, AxiosRequestConfig, AxiosResponse } from 'axios';

interface R<T = any> {
  code: number;
  message: string;
  data: T;
  timestamp: number;
}

const instance: AxiosInstance = axios.create({
  baseURL: '/api',
  timeout: 30000,
});

// Store the pinia reference after it's created in main.ts
let piniaRef: any = null;
let routerRef: any = null;

export function setPinia(pinia: any) {
  piniaRef = pinia;
}

export function setRouter(router: any) {
  routerRef = router;
}

// Request interceptor: attach JWT token from localStorage directly
instance.interceptors.request.use(
  (config) => {
    // Read token from localStorage to avoid Pinia-outside-setup issue
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);

// Response interceptor: unwrap R.data, handle 401
instance.interceptors.response.use(
  (response: AxiosResponse<R>) => {
    const data = response.data;
    if (data.code === 401) {
      localStorage.removeItem('token');
      if (routerRef) {
        routerRef.push('/login');
      }
      return Promise.reject(new Error(data.message || 'Unauthorized'));
    }
    if (data.code !== 200) {
      return Promise.reject(new Error(data.message || 'Request failed'));
    }
    // Return the unwrapped data directly
    return data.data as any;
  },
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token');
      if (routerRef) {
        routerRef.push('/login');
      }
    }
    return Promise.reject(error);
  }
);

export function get<T = any>(url: string, config?: AxiosRequestConfig): Promise<T> {
  return instance.get<any, T>(url, config);
}

export function post<T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T> {
  return instance.post<any, T>(url, data, config);
}

export function put<T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T> {
  return instance.put<any, T>(url, data, config);
}

export function del<T = any>(url: string, config?: AxiosRequestConfig): Promise<T> {
  return instance.delete<any, T>(url, config);
}

export default instance;
