/**
 * The one place that talks HTTP to the backend. Every call is JSON, carries the access token when there is one,
 * and turns an error answer (Problem Details, RFC 9457) into an {@link ApiError} with the backend's stable `code`.
 */

/** An error answer from the backend; `code` is the stable code, e.g. `identity.credentials.invalid`. */
export class ApiError extends Error {
  readonly status: number
  readonly code: string | undefined

  constructor(status: number, message: string, code?: string) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
  }
}

export interface ApiOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  body?: unknown
  token?: string | null
}

interface ProblemDetails {
  title?: string
  detail?: string
  code?: string
}

export async function apiFetch<T>(path: string, options: ApiOptions = {}): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' }
  if (options.body !== undefined) {
    headers['Content-Type'] = 'application/json'
  }
  if (options.token) {
    headers.Authorization = `Bearer ${options.token}`
  }
  const response = await fetch(path, {
    method: options.method ?? 'GET',
    headers,
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
  })
  if (!response.ok) {
    const problem = await readProblem(response)
    throw new ApiError(response.status, problem.detail ?? problem.title ?? `Request failed (${response.status})`,
      problem.code)
  }
  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}

/** The error body, or nothing when the answer has no JSON body (e.g. a 403 from the security filter). */
async function readProblem(response: Response): Promise<ProblemDetails> {
  try {
    return (await response.json()) as ProblemDetails
  } catch {
    return {}
  }
}
