export const numCfg = (cfg: Record<string, unknown> | undefined, key: string, fallback: number) => {
    const v = cfg?.[key];
    return typeof v === 'number' && Number.isFinite(v) ? v : fallback;
};
