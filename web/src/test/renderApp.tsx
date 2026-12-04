import { render } from '@testing-library/react'
import { createMemoryRouter, RouterProvider } from 'react-router'
import { routes } from '../app/App'
import { Providers } from '../app/Providers'
import { fakeBackend, type Handler } from './fakeBackend'
import { clientToken } from './tokens'

/** Opens the app at `path` with the pretend backend; signed in with `token` (a client), or signed out with `null`. */
export function renderApp(path: string, handlers: Record<string, Handler>, token: string | null = clientToken()) {
  if (token) {
    localStorage.setItem('fitsync.accessToken', token)
  }
  const requests = fakeBackend(handlers)
  const router = createMemoryRouter(routes, { initialEntries: [path] })
  render(
    <Providers>
      <RouterProvider router={router} />
    </Providers>,
  )
  return { requests, router }
}
