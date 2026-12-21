import request from '@/utils/request'

function unwrap(promise) {
  return promise.then((response) => response.data)
}

export function fetchAiStatus() {
  return unwrap(request.get('/api/v1/ai/status'))
}

export function chatWithAi(message) {
  return unwrap(request.post('/api/v1/ai/chat', { message }, { timeout: 45000 }))
}

export function recommendWithAi(payload) {
  return unwrap(request.post('/api/v1/ai/recommend', payload, { timeout: 45000 }))
}
