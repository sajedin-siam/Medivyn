const api = process.env.MEDIVYN_API_ORIGIN
const keycloak = process.env.VITE_KEYCLOAK_URL

if (!api || !keycloak) {
  throw new Error('Set MEDIVYN_API_ORIGIN and VITE_KEYCLOAK_URL in the Vercel project.')
}

const apiUrl = new URL(api)
const keycloakUrl = new URL(keycloak)
if (apiUrl.protocol !== 'https:' || apiUrl.href !== `${apiUrl.origin}/`) {
  throw new Error('MEDIVYN_API_ORIGIN must be an HTTPS origin with no path.')
}
if (keycloakUrl.protocol !== 'https:' || keycloakUrl.href !== `${keycloakUrl.origin}/realms/mediconnect`) {
  throw new Error('VITE_KEYCLOAK_URL must be the HTTPS Medivyn realm URL.')
}

export const config = {
  framework: 'vite',
  buildCommand: 'VITE_API_MODE=live npm run build',
  outputDirectory: 'dist',
  headers: [{
    source: '/(.*)',
    headers: [
      { key: 'X-Content-Type-Options', value: 'nosniff' },
      { key: 'Referrer-Policy', value: 'strict-origin-when-cross-origin' },
    ],
  }],
  rewrites: [
    { source: '/api/:path*', destination: `${apiUrl.origin}/api/:path*` },
    { source: '/:path((?!api(?:/|$))[^.]+)', destination: '/app.html' },
  ],
}
