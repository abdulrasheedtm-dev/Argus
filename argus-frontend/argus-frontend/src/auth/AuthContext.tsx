import {createContext, useCallback, useContext, useMemo, useSyncExternalStore, type ReactNode} from 'react';
import {Auth} from '../api/endpoints';
import type {UserRole} from '../api/types';
import {getSession, setSession, subscribe, userFromSession, type User} from './tokenStore';

interface AuthValue {
    user: User | null;
    login: (email: string, password: string) => Promise<void>;
    logout: () => Promise<void>;
}

const AuthCtx = createContext<AuthValue | null>(null);

export function AuthProvider({children}: { children: ReactNode }) {
    const session = useSyncExternalStore(subscribe, getSession);
    const user = useMemo(() => userFromSession(session), [session]);

    const login = useCallback(async (email: string, password: string) => {
        const res = await Auth.login(email.trim(), password);
        setSession({email: res.email, accessToken: res.accessToken, refreshToken: res.refreshToken});
    }, []);

    const logout = useCallback(async () => {
        const s = getSession();
        setSession(null);
        if (s) {
            try {
                await Auth.logout(s.refreshToken);
            } catch {
                /* already signed out locally */
            }
        }
    }, []);

    const value = useMemo(() => ({user, login, logout}), [user, login, logout]);
    return <AuthCtx.Provider value={value}>{children}</AuthCtx.Provider>;
}

export function useAuth(): AuthValue {
    const v = useContext(AuthCtx);
    if (!v) throw new Error('useAuth must be used inside AuthProvider');
    return v;
}

export const can = {
    workCases: (r: UserRole) => r === 'ANALYST' || r === 'ADMIN',
    triageAlerts: (r: UserRole) => r === 'ANALYST' || r === 'ADMIN',
    manageRules: (r: UserRole) => r === 'RULE_MANAGER' || r === 'ADMIN',
    simulate: (r: UserRole) => r === 'ANALYST' || r === 'ADMIN',
    evaluate: (r: UserRole) => r === 'ANALYST' || r === 'ADMIN',
};
