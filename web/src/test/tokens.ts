/** Builds an unsigned JWT with these claims, the way the backend shapes them; the app never checks signatures. */
export function fakeToken(claims: Record<string, unknown>): string {
  const encode = (value: unknown) =>
    btoa(JSON.stringify(value)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '')
  return `${encode({ alg: 'RS256' })}.${encode(claims)}.signature`
}

export function clientToken(email = 'ana@example.com', expiresInSeconds = 3600): string {
  return fakeToken({
    sub: '11111111-1111-1111-1111-111111111111',
    email,
    roles: ['CLIENT'],
    exp: Math.floor(Date.now() / 1000) + expiresInSeconds,
  })
}
