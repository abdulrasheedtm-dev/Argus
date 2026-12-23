import { useCallback, useEffect, useState } from 'react';
import { ApiError, errMsg } from '../api/client';

interface LoadState<T> { data: T | null; error: string | null; loading: boolean; retry: boolean }

const transient = (e: unknown) => e instanceof ApiError && (e.status === 0 || e.status >= 500);

export function useLoad<T>(loader: () => Promise<T>, deps: unknown[]) {
    const [state, setState] = useState<LoadState<T>>({ data: null, error: null, loading: true, retry: false });
    const [tick, setTick] = useState(0);

    useEffect(() => {
        let alive = true;
        setState((s) => ({ ...s, loading: true }));
        loader()
            .then((data) => alive && setState({ data, error: null, loading: false, retry: false }))
            .catch((e: unknown) => alive && setState((s) => ({ data: s.data, error: errMsg(e), loading: false, retry: transient(e) })));
        return () => {
            alive = false;
        };
    }, [...deps, tick]);

    useEffect(() => {
        if (!state.retry) return;
        const id = setTimeout(() => setTick((t) => t + 1), 5000);
        return () => clearTimeout(id);
    }, [state.retry, tick]);

    const reload = useCallback(() => setTick((t) => t + 1), []);
    return { data: state.data, error: state.error, loading: state.loading, reload };
}