import { useEffect, useRef } from "react";
import { EventSourcePolyfill } from "event-source-polyfill";
import { getAuthHeaders } from "../api.ts";

const EVENT_TYPES = [
  "PLAYER_JOINED",
  "PLAYER_LEFT",
  "LOBBY_DELETED",
  "MATCH_STARTED",
  "ROUND_STARTED",
  "PLAYER_ROLLED",
  "PLAYER_FINISHED_TURN",
  "ROUND_ENDED",
  "MATCH_ENDED",
];

export interface SSEMessage {
  type: string;
  id: number;
  message: string;
  data: any;
  timestamp: number;
}

type Entry = {
  source: EventSourcePolyfill;
  handlers: Set<(m: SSEMessage) => void>;
  buffer: Set<string>;
};

const registry = new Map<string, Entry>();
const BUFFER_SIZE = 10;

function createEventSource(lobbyId: string) {
  const src = new EventSourcePolyfill(`/api/lobbies/${lobbyId}/events`, {
    headers: { ...getAuthHeaders(), Accept: "text/event-stream" } as Record<string, string>,
    withCredentials: true,
  });

  const handle = (ev: any) => {
    try {
      const raw = ev.data;
      const msg: SSEMessage = JSON.parse(raw);
      const entry = registry.get(lobbyId);
      if (!entry) return;

      if (!entry.buffer.has(raw)) {
        entry.buffer.add(raw);
        if (entry.buffer.size > BUFFER_SIZE) {
          const it = entry.buffer.values().next();
          if (!it.done) entry.buffer.delete(it.value);
        }

        entry.handlers.forEach((h) => h(msg));
      }
    } catch (err) {
      console.error("Error parsing SSE message:", err);
    }
  };

  src.addEventListener('message', handle as any);
  EVENT_TYPES.forEach((t) => src.addEventListener(t, handle as any));
  src.onopen = () => console.debug(`[SSE] open ${lobbyId}`);
  src.onerror = (e: any) => console.debug(`[SSE] error ${lobbyId}:`, e);

  return src;
}

if (globalThis.window !== undefined) {
  window.addEventListener("beforeunload", () => {
    registry.forEach((entry) => {
        entry.source.close();
    });
  });
}

export function useEventListener(lobbyId: string | undefined, onMessage: (m: SSEMessage) => void) {
  const onMessageRef = useRef(onMessage);
  useEffect(() => {
    onMessageRef.current = onMessage;
  }, [onMessage]);

  const stableHandlerRef = useRef<((m: SSEMessage) => void) | null>(null);
  stableHandlerRef.current ??= (m: SSEMessage) => {
    onMessageRef.current(m);
  };

  useEffect(() => {
    if (!lobbyId) return;

    let entry = registry.get(lobbyId);
    if (!entry) {
      const source = createEventSource(lobbyId);
      entry = { source, handlers: new Set(), buffer: new Set() };
      registry.set(lobbyId, entry);
    }

    const handler = stableHandlerRef.current as (m: SSEMessage) => void;
    if (!entry.handlers.has(handler)) {
      entry.handlers.add(handler);
    }

    return () => {
      const cur = registry.get(lobbyId);
      if (!cur) return;
      cur.handlers.delete(handler);
    };
  }, [lobbyId]);
}
