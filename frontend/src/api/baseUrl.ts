const LOOPBACK_HOSTS = new Set(['localhost', '127.0.0.1', '[::1]', '::1']);

export function resolveApiBaseUrl(configured: string | undefined, production: boolean): string {
  const raw = configured?.trim() || (production ? '' : 'http://127.0.0.1:18080/api');
  if (!raw) throw new Error('The production API address is not configured. Set VITE_API_BASE_URL in Vercel.');

  let url: URL;
  try {
    url = new URL(raw);
  } catch {
    throw new Error('The configured API address is invalid.');
  }
  const local = LOOPBACK_HOSTS.has(url.hostname.toLowerCase());
  if (!['http:', 'https:'].includes(url.protocol) || url.username || url.password || url.search || url.hash) {
    throw new Error('The API address must use HTTP or HTTPS without credentials, query parameters, or fragments.');
  }
  if (!local && url.protocol !== 'https:') throw new Error('A remote API must use HTTPS.');
  if (production && !local && url.protocol !== 'https:') throw new Error('Production API traffic must use HTTPS.');
  const segments = url.pathname.split('/').filter(Boolean);
  const apiIndices = segments.flatMap((segment, index) => segment.toLowerCase() === 'api' ? [index] : []);
  if (apiIndices.length > 1) throw new Error('The API address contains duplicate /api path segments.');
  if (apiIndices.length === 0) segments.push('api');
  url.pathname = `/${segments.join('/')}`;
  return url.toString().replace(/\/$/, '');
}

export function isLoopbackApiBaseUrl(baseUrl: string): boolean {
  return LOOPBACK_HOSTS.has(new URL(baseUrl).hostname.toLowerCase());
}
