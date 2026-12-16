import { useCallback, useEffect, useRef, useState } from 'react'

/*
 * 브라우저 내장 음성 기능 (Web Speech API)
 * - 음성 인식: 말한 것을 글자로 바꾼다. Chrome 은 Google, Safari 는 Apple 서버에서 처리한다.
 *   이 앱 서버로는 녹음이 가지 않고, 바뀐 글자만 답변으로 전송된다.
 * - 음성 합성: 면접관 질문을 소리로 읽어 준다. 기기 안에서 처리된다.
 * 지원하지 않는 브라우저(예: Firefox)에서는 supported=false 로 버튼을 숨기고 글로 답하면 된다.
 */

/* TypeScript 기본 타입에 webkit 접두사 버전이 없어 필요한 만큼만 정의한다 */
interface RecognitionAlternative { transcript: string }
interface RecognitionResult { isFinal: boolean; 0: RecognitionAlternative }
interface RecognitionEvent { resultIndex: number; results: { length: number; [index: number]: RecognitionResult } }
interface RecognitionErrorEvent { error: string }
interface Recognition {
  lang: string
  continuous: boolean
  interimResults: boolean
  onresult: ((event: RecognitionEvent) => void) | null
  onerror: ((event: RecognitionErrorEvent) => void) | null
  onend: (() => void) | null
  start: () => void
  stop: () => void
  abort: () => void
}
type RecognitionConstructor = new () => Recognition

function recognitionConstructor(): RecognitionConstructor | null {
  const w = window as unknown as { SpeechRecognition?: RecognitionConstructor; webkitSpeechRecognition?: RecognitionConstructor }
  return w.SpeechRecognition ?? w.webkitSpeechRecognition ?? null
}

const ERROR_MESSAGES: Record<string, string> = {
  'not-allowed': '마이크 권한이 꺼져 있어요. 주소창 옆 사이트 설정에서 마이크를 허용한 뒤 다시 눌러 주세요.',
  'service-not-allowed': '이 브라우저에서는 음성 인식을 쓸 수 없어요. Chrome 이나 Safari 를 써 주세요.',
  'audio-capture': '마이크를 찾지 못했어요. 마이크가 연결돼 있는지 확인해 주세요.',
  network: '음성 인식 서버에 연결하지 못했어요. 네트워크를 확인하거나 글로 답해 주세요.',
}

/**
 * 말하는 동안 확정된 문장을 onFinalText 로 넘겨준다.
 * Chrome 은 조용하면 스스로 멈추므로, 사용자가 멈추기 전까지는 다시 켜서 이어 듣는다.
 * elapsedSeconds: 이번 답변에서 마이크를 켜 둔 시간 합계 (실제 면접 답변 길이 감각용)
 */
export function useSpeechRecognition(onFinalText: (text: string) => void) {
  const supported = recognitionConstructor() !== null
  const [listening, setListening] = useState(false)
  const [interim, setInterim] = useState('')
  const [error, setError] = useState('')
  const [elapsedSeconds, setElapsedSeconds] = useState(0)
  const recognitionRef = useRef<Recognition | null>(null)
  const wantListeningRef = useRef(false)
  const discardRef = useRef(false) // 제출할 때는 아직 인식 중이던 문장을 버린다 (다음 답변 칸에 섞이지 않게)
  const startedAtRef = useRef<number | null>(null)
  const accumulatedRef = useRef(0)
  const onFinalRef = useRef(onFinalText)
  onFinalRef.current = onFinalText

  // 듣는 동안 1초마다 시간 갱신
  useEffect(() => {
    if (!listening) return
    const timer = window.setInterval(() => {
      if (startedAtRef.current !== null) {
        setElapsedSeconds(Math.floor(accumulatedRef.current + (Date.now() - startedAtRef.current) / 1000))
      }
    }, 500)
    return () => window.clearInterval(timer)
  }, [listening])

  const pauseClock = () => {
    if (startedAtRef.current !== null) {
      accumulatedRef.current += (Date.now() - startedAtRef.current) / 1000
      startedAtRef.current = null
      setElapsedSeconds(Math.floor(accumulatedRef.current))
    }
  }

  const stop = useCallback(() => {
    wantListeningRef.current = false
    recognitionRef.current?.stop()
    setListening(false)
    setInterim('')
    pauseClock()
  }, [])

  const start = useCallback(() => {
    const Constructor = recognitionConstructor()
    if (!Constructor) return
    try { window.speechSynthesis?.cancel() } catch { /* 무시 */ } // 질문 읽는 소리를 답변으로 받아 적지 않게 먼저 끈다
    setError('')
    discardRef.current = false
    const recognition = new Constructor()
    recognition.lang = 'ko-KR'
    recognition.continuous = true
    recognition.interimResults = true
    recognition.onresult = (event) => {
      let interimText = ''
      for (let index = event.resultIndex; index < event.results.length; index++) {
        const result = event.results[index]
        if (discardRef.current) continue
        if (result.isFinal) {
          const text = result[0].transcript.trim()
          if (text) onFinalRef.current(text)
        } else {
          interimText += result[0].transcript
        }
      }
      setInterim(interimText)
    }
    recognition.onerror = (event) => {
      if (event.error === 'no-speech' || event.error === 'aborted') return // 잠깐 조용했던 것: 다시 듣는다
      wantListeningRef.current = false
      setError(ERROR_MESSAGES[event.error] ?? `음성 인식이 멈췄어요 (${event.error}). 다시 눌러 주세요.`)
    }
    recognition.onend = () => {
      if (wantListeningRef.current) {
        try { recognition.start(); return } catch { /* 이미 시작된 경우 등: 아래에서 멈춤 처리 */ }
      }
      setListening(false)
      setInterim('')
      pauseClock()
    }
    recognitionRef.current = recognition
    wantListeningRef.current = true
    try {
      recognition.start()
      startedAtRef.current = Date.now()
      setListening(true)
    } catch {
      setError('음성 인식을 시작하지 못했어요. 잠시 뒤 다시 눌러 주세요.')
    }
  }, [])

  /** 인식 중이던 내용을 버리고 즉시 끈다 (답변 제출 시) */
  const abort = useCallback(() => {
    discardRef.current = true
    wantListeningRef.current = false
    recognitionRef.current?.abort()
    setListening(false)
    setInterim('')
    pauseClock()
  }, [])

  /** 새 답변을 시작할 때 시간을 0으로 */
  const resetClock = useCallback(() => {
    accumulatedRef.current = 0
    startedAtRef.current = listening ? Date.now() : null
    setElapsedSeconds(0)
  }, [listening])

  // 화면을 떠나면 마이크를 끈다
  useEffect(() => () => {
    wantListeningRef.current = false
    recognitionRef.current?.abort()
  }, [])

  return { supported, listening, interim, error, elapsedSeconds, start, stop, abort, resetClock }
}

/** 면접관 질문 읽어 주기 */
export function useSpeechSynthesis() {
  const supported = typeof window !== 'undefined' && 'speechSynthesis' in window
  const [speaking, setSpeaking] = useState(false)

  const speak = useCallback((text: string) => {
    if (!supported || !text) return
    // 읽어 주기는 부가 기능이라, 브라우저가 거부해도(자동 재생 제한 등) 면접 화면이 멈추면 안 된다
    try {
      const synth = window.speechSynthesis
      synth.cancel()
      const utterance = new SpeechSynthesisUtterance(text)
      utterance.lang = 'ko-KR'
      utterance.rate = 0.95
      const korean = synth.getVoices().find((voice) => voice.lang.startsWith('ko'))
      if (korean) utterance.voice = korean
      utterance.onend = () => setSpeaking(false)
      utterance.onerror = () => setSpeaking(false)
      setSpeaking(true)
      synth.speak(utterance)
    } catch {
      setSpeaking(false)
    }
  }, [supported])

  const cancel = useCallback(() => {
    try { if (supported) window.speechSynthesis.cancel() } catch { /* 무시 */ }
    setSpeaking(false)
  }, [supported])

  useEffect(() => () => { try { if (supported) window.speechSynthesis.cancel() } catch { /* 무시 */ } }, [supported])

  return { supported, speaking, speak, cancel }
}

/** 0:48 형식 */
export function formatSeconds(seconds: number): string {
  return `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}`
}
