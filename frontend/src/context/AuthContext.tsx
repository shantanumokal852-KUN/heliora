import React, { createContext, useContext, useState, useEffect, type ReactNode } from 'react';
import axiosClient from '../api/axiosClient';

export interface User {
  token: string;
  userId: string;
  email: string;
  role: string;
  organizationName: string;
}

export interface AuthState {
  token: string | null;
  userId: string | null;
  email: string | null;
  role: string | null;
  organizationName: string | null;
  isAuthenticated: boolean;
}

export interface LoginCredentials {
  email: string;
  password: string;
}

export interface RegisterData {
  email: string;
  password: string;
  organizationName: string;
  role?: string;
  firstName?: string;
  lastName?: string;
}

interface AuthContextType extends AuthState {
  login: (credentials: LoginCredentials) => Promise<void>;
  register: (data: RegisterData) => Promise<void>;
  logout: () => void;
  loading: boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const AuthProvider: React.FC<{ children: ReactNode }> = ({ children }) => {
  const [authState, setAuthState] = useState<AuthState>({
    token: null,
    userId: null,
    email: null,
    role: null,
    organizationName: null,
    isAuthenticated: false,
  });
  const [loading, setLoading] = useState<boolean>(true);

  useEffect(() => {
    const token = localStorage.getItem('heliora_token');
    const storedUser = localStorage.getItem('heliora_user');

    if (token && storedUser) {
      try {
        const user = JSON.parse(storedUser);
        setAuthState({
          token,
          userId: user.userId,
          email: user.email,
          role: user.role,
          organizationName: user.organizationName,
          isAuthenticated: true,
        });
      } catch (err) {
        localStorage.removeItem('heliora_token');
        localStorage.removeItem('heliora_user');
      }
    }
    setLoading(false);
  }, []);

  const saveAuthData = (data: User) => {
    localStorage.setItem('heliora_token', data.token);
    localStorage.setItem(
      'heliora_user',
      JSON.stringify({
        userId: data.userId,
        email: data.email,
        role: data.role,
        organizationName: data.organizationName,
      })
    );
    setAuthState({
      token: data.token,
      userId: data.userId,
      email: data.email,
      role: data.role,
      organizationName: data.organizationName,
      isAuthenticated: true,
    });
  };

  const login = async (credentials: LoginCredentials): Promise<void> => {
    const response = await axiosClient.post<User>('/auth/login', credentials);
    saveAuthData(response.data);
  };

  const register = async (data: RegisterData): Promise<void> => {
    const payload = {
      ...data,
      role: data.role || 'ADMIN',
    };
    const response = await axiosClient.post<User>('/auth/register', payload);
    saveAuthData(response.data);
  };

  const logout = () => {
    localStorage.removeItem('heliora_token');
    localStorage.removeItem('heliora_user');
    setAuthState({
      token: null,
      userId: null,
      email: null,
      role: null,
      organizationName: null,
      isAuthenticated: false,
    });
  };

  return (
    <AuthContext.Provider
      value={{
        ...authState,
        login,
        register,
        logout,
        loading,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = (): AuthContextType => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};
