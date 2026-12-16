import {useCallback, useEffect, useState} from 'react';
import {errMsg} from '../api/client';

interface LoadState<T> {
    data: T | null;
    error: string | null;
    loading: boolean
}

export function useLoad<T>(loader: () => Promise<T>, deps: unknown[]) {
    const [state, setState] = useState<LoadState<T>>({data: null, error: null, loading: true});
    const [tick, setTick] = useState(0);

    useEffect(() => {
        let alive = true;
        setState((s) => ({...s, loading: true}));
        loader()
            .then((data) => alive && setState({data, error: null, loading: false}))
            .catch((e: unknown) => alive && setState((s) => ({data: s.data, error: errMsg(e), loading: false})));
        return () => {
            alive = false;
        };
    }, [...deps, tick]);

    const reload = useCallback(() => setTick((t) => t + 1), []);
    return {...state, reload};
}
