export class JudgeWebSocket {
  private ws: WebSocket | null = null;
  private url: string = '';
  private token: string = '';
  private reconnectTimer: number | null = null;
  private reconnectAttempts: number = 0;
  private maxReconnectAttempts: number = 5;
  private onMessageCallback: ((data: any) => void) | null = null;
  private onReconnectFailedCallback: ((reason: string) => void) | null = null;
  private heartbeatTimer: number | null = null;
  private shouldReconnect: boolean = true;

  connect(url: string): void {
    this.url = url;
    this.shouldReconnect = true;
    this.doConnect();
  }

  setToken(token: string): void {
    this.token = token;
  }

  private doConnect(): void {
    if (this.ws && (this.ws.readyState === WebSocket.OPEN || this.ws.readyState === WebSocket.CONNECTING)) {
      return;
    }

    this.ws = new WebSocket(this.url);

    this.ws.onopen = () => {
      this.reconnectAttempts = 0;
      // Send auth message as first message after handshake (ISSUE-001 fix)
      if (this.token) {
        this.send({ type: 'auth', token: this.token });
      }
      this.startHeartbeat();
    };

    this.ws.onmessage = (event: MessageEvent) => {
      try {
        const data = JSON.parse(event.data);
        if (this.onMessageCallback) {
          this.onMessageCallback(data);
        }
      } catch {
        if (this.onMessageCallback) {
          this.onMessageCallback(event.data);
        }
      }
    };

    this.ws.onclose = (event: CloseEvent) => {
      this.stopHeartbeat();
      // ISSUE-005: Distinguish error types — don't reconnect for auth failures
      // 1008 = Policy Violation, 4000+ = custom application auth failure codes
      if (event.code === 1008 || event.code >= 4000) {
        this.shouldReconnect = false;
        if (this.onReconnectFailedCallback) {
          this.onReconnectFailedCallback('auth_failed');
        }
        return;
      }
      this.tryReconnect();
    };

    this.ws.onerror = () => {
      this.stopHeartbeat();
      // ISSUE-005: Don't reconnect here — onclose will fire next
      // and will check CloseEvent.code to decide whether to reconnect
    };
  }

  onMessage(callback: (data: any) => void): void {
    this.onMessageCallback = callback;
  }

  onReconnectFailed(callback: (reason: string) => void): void {
    this.onReconnectFailedCallback = callback;
  }

  send(data: any): void {
    if (this.ws && this.ws.readyState === WebSocket.OPEN) {
      const payload = typeof data === 'string' ? data : JSON.stringify(data);
      this.ws.send(payload);
    }
  }

  disconnect(): void {
    this.shouldReconnect = false;
    this.stopHeartbeat();
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer);
      this.reconnectTimer = null;
    }
    if (this.ws) {
      this.ws.onclose = null;
      this.ws.onerror = null;
      this.ws.onmessage = null;
      this.ws.close();
      this.ws = null;
    }
  }

  private tryReconnect(): void {
    if (!this.shouldReconnect) return;
    if (this.reconnectAttempts >= this.maxReconnectAttempts) {
      // ISSUE-005: Notify caller when max retries reached
      if (this.onReconnectFailedCallback) {
        this.onReconnectFailedCallback('max_retries');
      }
      return;
    }
    this.reconnectAttempts++;
    const delay = Math.min(1000 * Math.pow(2, this.reconnectAttempts), 10000);
    this.reconnectTimer = window.setTimeout(() => {
      this.doConnect();
    }, delay);
  }

  private startHeartbeat(): void {
    this.stopHeartbeat();
    this.heartbeatTimer = window.setInterval(() => {
      this.send('PING');
    }, 15000);
  }

  private stopHeartbeat(): void {
    if (this.heartbeatTimer) {
      clearInterval(this.heartbeatTimer);
      this.heartbeatTimer = null;
    }
  }

  getReadyState(): number {
    return this.ws ? this.ws.readyState : WebSocket.CLOSED;
  }
}

export function createJudgeWebSocket(): JudgeWebSocket {
  return new JudgeWebSocket();
}
