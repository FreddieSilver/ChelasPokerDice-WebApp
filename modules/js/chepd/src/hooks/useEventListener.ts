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
  buffer: SSEMessage[];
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
      const msg: SSEMessage = JSON.parse(ev.data);
      const entry = registry.get(lobbyId);
      if (!entry) return;
      entry.buffer.push(msg);
      if (entry.buffer.length > BUFFER_SIZE) entry.buffer.shift();
      entry.handlers.forEach((h) => h(msg));
    } catch (err) {
      console.error("Error parsing SSE message:", err);
    }
  };

  src.onmessage = handle;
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

  useEffect(() => {
    if (!lobbyId) return;

    let entry = registry.get(lobbyId);
    if (!entry) {
      const source = createEventSource(lobbyId);
      entry = { source, handlers: new Set(), buffer: [] };
      registry.set(lobbyId, entry);
    }

    const handler = (m: SSEMessage) => onMessageRef.current(m);
    entry.handlers.add(handler);

    try {
      entry.buffer.forEach((m) => handler(m));
      entry.buffer.length = 0;
    } catch (err) {
      console.error("Error delivering buffered SSE events:", err);
    }

    return () => {
      const cur = registry.get(lobbyId);
      if (!cur) return;
      cur.handlers.delete(handler);
    };
  }, [lobbyId]);
}
