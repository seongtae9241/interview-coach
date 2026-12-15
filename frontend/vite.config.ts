import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// 개발 중에는 /api 요청을 스프링 부트(8080)로 넘긴다.
// 배포 때는 빌드 결과(dist)를 스프링 부트 jar 안에 넣어 "같은 주소"에서 서비스하므로 CORS 설정이 필요 없다.
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: { '/api': 'http://localhost:8080' },
  },
  build: {
    sourcemap: false, // 운영 번들에 원본 소스를 노출하지 않는다
  },
})
