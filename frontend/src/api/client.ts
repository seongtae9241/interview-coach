import type { ApiErrorBody } from './types'

/**
 * 모든 API 호출이 지나가는 한 곳.
 *
 * 보안 포인트
 * - 로그인 토큰은 HttpOnly 쿠키라서 자바스크립트가 읽을 수 없다(XSS 로 토큰을 훔쳐갈 수 없음). 브라우저가 알아서 같이 보낸다.
 * - 대신 CSRF 를 막기 위해, 상태를 바꾸는 요청(POST 등)에는 XSRF-TOKEN 쿠키 값을 X-XSRF-TOKEN 헤더로 복사해 보낸다.
 *   다른 사이트는 우리 쿠키를 읽을 수 없으니 이 헤더를 만들 수 없다.
 * - API 키 같은 비밀값은 프론트엔드에 절대 두지 않는다. AI 호출은 전부 백엔드가 한다.
 */

/** 응답이 중간에 끊겼다는 표시 (서버가 아니라 앞단 프록시가 답했거나 연결이 끊김) */
export const UPSTREAM_INTERRUPTED = 'UPSTREAM_INTERRUPTED'

export class ApiError extends Error {
  constructor(public readonly status: number, public readonly code: string, message: string) {
    super(message)
  }
}

function readCookie(cookieName: string): string | null {
  const matched = document.cookie.split('; ').find((cookiePair) => cookiePair.startsWith(`${cookieName}=`))
  return matched ? decodeURIComponent(matched.substring(cookieName.length + 1)) : null
}

/** CSRF 쿠키가 없으면 한 번 받아 온다 */
async function ensureCsrfToken(): Promise<string> {
  let csrfToken = readCookie('XSRF-TOKEN')
  if (!csrfToken) {
    await fetch('/api/auth/csrf', { credentials: 'same-origin' })
    csrfToken = readCookie('XSRF-TOKEN')
  }
  return csrfToken ?? ''
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' }
  if (method !== 'GET') {
    headers['X-XSRF-TOKEN'] = await ensureCsrfToken()
  }
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
  }

  const response = await fetch(path, {
    method,
    headers,
    credentials: 'same-origin',
    body: body === undefined ? undefined : JSON.stringify(body),
  })

  if (response.status === 204) {
    return undefined as T
  }
  const responseText = await response.text()
  let parsedBody: unknown
  try {
    parsedBody = responseText ? JSON.parse(responseText) : undefined
  } catch {
    // 우리 서버는 항상 JSON 으로 답한다. HTML 이 왔다면 앞단 프록시(Render)가 대신 답한 것 (502 등): 서버는 요청을 계속 처리 중일 수 있다
    throw new ApiError(response.status, UPSTREAM_INTERRUPTED, '서버와의 연결이 잠시 끊겼습니다. 잠시 후 다시 시도해 주세요.')
  }
  if (!response.ok) {
    const errorBody = parsedBody as ApiErrorBody | undefined
    throw new ApiError(response.status, errorBody?.code ?? 'UNKNOWN', errorBody?.message ?? '요청을 처리하지 못했습니다.')
  }
  return parsedBody as T
}

export const api = {
  get: <T>(path: string) => request<T>('GET', path),
  post: <T>(path: string, body?: unknown) => request<T>('POST', path, body),
  delete: <T>(path: string, body?: unknown) => request<T>('DELETE', path, body),
}

/** 화면에 보여 줄 에러 문구 */
export function errorMessage(error: unknown): string {
  return error instanceof ApiError ? error.message : '네트워크 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.'
}
