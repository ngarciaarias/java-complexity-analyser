// Empty in dev (the Vite proxy handles /api), the Railway URL in production
const API_URL = (import.meta.env.VITE_API_URL ?? "").replace(/\/$/, "");

export const apiUrl = (path: string) => `${API_URL}${path}`;