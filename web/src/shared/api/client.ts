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
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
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

/**
 * Asks for something the user may not have yet; the backend's "not found" (404) then means "none", not an error.
 * Used for the plan (none until a coach assigns one), the nutrition target and the profile (none until set).
 */
export async function orNone<T>(request: Promise<T>): Promise<T | null> {
  try {
    return await request
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) {
      return null
    }
    throw error
  }
}

/** A file the backend sends to download (e.g. a CSV report), with the name it suggests. */
export interface DownloadedFile {
  blob: Blob
  fileName: string
}

/** Like {@link apiFetch}, for an answer that is a file rather than JSON. */
export async function apiDownload(path: string, token: string | null | undefined): Promise<DownloadedFile> {
  const response = await fetch(path, { headers: token ? { Authorization: `Bearer ${token}` } : {} })
  if (!response.ok) {
    const problem = await readProblem(response)
    throw new ApiError(response.status, problem.detail ?? problem.title ?? `Request failed (${response.status})`,
      problem.code)
  }
  const disposition = response.headers.get('Content-Disposition') ?? ''
  const fileName = /filename="?([^";]+)"?/.exec(disposition)?.[1] ?? 'fitsync-report.csv'
  return { blob: await response.blob(), fileName }
}

/** Hands a downloaded file to the browser, which saves it under its name. */
export function saveFile({ blob, fileName }: DownloadedFile): void {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  link.click()
  URL.revokeObjectURL(url)
}
