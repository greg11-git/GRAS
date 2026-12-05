import { createContext, useContext } from 'react';
import type { AppPage, RoomAccess, UserProfile } from '../types';
import { apiRequest } from '../lib/api';

export type Notice = { message: string; kind: 'success' | 'error' | 'info' };
export type AppContextValue = {
  token: string;
  user: UserProfile;
  room: RoomAccess;
  api: typeof apiRequest;
  notify: (message: string, kind?: Notice['kind']) => void;
  navigate: (page: AppPage) => void;
  logout: () => void;
};

export const AppContext = createContext<AppContextValue | null>(null);

export function useApp() {
  const context = useContext(AppContext);
  if (!context) throw new Error('useApp doit être utilisé dans AppContext.');
  return context;
}
