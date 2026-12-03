import { describe, expect, it } from 'vitest'
import { clientToken, fakeToken } from '../../test/tokens'
import { clearSession, loadSession, saveSession, sessionFromToken } from './session'

const NOW = Date.UTC(2026, 11, 7, 9, 0, 0)
const IN_AN_HOUR = NOW / 1000 + 3600

describe('sessionFromToken', () => {
  it('reads the user, the role and the expiry from the token', () => {
    const token = fakeToken({ sub: 'u1', email: 'maria@example.com', roles: ['COACH'], exp: IN_AN_HOUR })

    expect(sessionFromToken(token, NOW)).toEqual({
      token,
      userId: 'u1',
      email: 'maria@example.com',
      role: 'COACH',
      expiresAt: IN_AN_HOUR * 1000,
    })
  })

  it('reads non-ASCII text, such as an accented email', () => {
    const token = fakeToken({ sub: 'u1', email: 'x@example.com', roles: ['CLIENT'], exp: IN_AN_HOUR })
    const accented = token.replace(token.split('.')[1], btoa(String.fromCharCode(
      ...new TextEncoder().encode(JSON.stringify({ sub: 'u1', email: 'ană@example.com', roles: ['CLIENT'],
        exp: IN_AN_HOUR }))),
    ).replace(/=+$/, ''))

    expect(sessionFromToken(accented, NOW)?.email).toBe('ană@example.com')
  })

  it('refuses an expired token', () => {
    expect(sessionFromToken(fakeToken({ sub: 'u1', email: 'a@b.c', roles: ['CLIENT'], exp: NOW / 1000 }), NOW))
      .toBeNull()
  })

  it.each([
    ['no payload', 'abc'],
    ['a payload that is not base64 JSON', 'a.%%%.c'],
    ['a payload that is not an object', `a.${btoa('42')}.c`],
    ['no role it knows', fakeToken({ sub: 'u1', email: 'a@b.c', roles: ['GUEST'], exp: IN_AN_HOUR })],
    ['roles that are not a list', fakeToken({ sub: 'u1', email: 'a@b.c', roles: 'CLIENT', exp: IN_AN_HOUR })],
    ['no email', fakeToken({ sub: 'u1', roles: ['CLIENT'], exp: IN_AN_HOUR })],
    ['no subject', fakeToken({ email: 'a@b.c', roles: ['CLIENT'], exp: IN_AN_HOUR })],
    ['no expiry', fakeToken({ sub: 'u1', email: 'a@b.c', roles: ['CLIENT'] })],
  ])('refuses a token with %s', (_, token) => {
    expect(sessionFromToken(token, NOW)).toBeNull()
  })
})

describe('the stored session', () => {
  it('is kept between visits and forgotten on sign out', () => {
    const session = sessionFromToken(clientToken())!

    saveSession(session)
    expect(loadSession()).toEqual(session)

    clearSession()
    expect(loadSession()).toBeNull()
  })

  it('is dropped once its token has expired', () => {
    localStorage.setItem('fitsync.accessToken', clientToken('ana@example.com', 60))

    expect(loadSession(localStorage, Date.now() + 61_000)).toBeNull()
    expect(localStorage.getItem('fitsync.accessToken')).toBeNull()
  })
})
