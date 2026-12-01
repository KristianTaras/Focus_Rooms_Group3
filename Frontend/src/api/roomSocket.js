import { Client } from '@stomp/stompjs'

// Adresa WebSocket servera. Ide preko Vite proxyja (/ws → localhost:8080),
// pa radi i lokalno i kad se app pokrene s druge adrese.
function socketUrl() {
  const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws'
  return `${protocol}://${window.location.host}/ws`
}

// Stvara STOMP klijenta za prijavljenog korisnika.
// Backend kod spajanja traži zaglavlje "userId" (StompAuthInterceptor).
export function createRoomClient(userId) {
  return new Client({
    brokerURL: socketUrl(),
    connectHeaders: { userId: String(userId) },
    reconnectDelay: 3000,
  })
}
