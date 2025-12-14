import { useEffect, useRef } from "react";
import { EventSourcePolyfill } from "event-source-polyfill";
import {getAuthHeaders} from "../api.ts";

const EVENT_TYPES = [
    "PLAYER_JOINED",
    "PLAYER_LEFT",
    "LOBBY_DELETED",
    "MATCH_STARTED",
    "ROUND_STARTED",
    "PLAYER_ROLLED",
    "PLAYER_FINISHED_TURN",
    "ROUND_ENDED",
    "MATCH_ENDED"
];

// SSE Message
export interface SSEMessage {
    type: string
    id: number;
    message: string;
    data: any;
    timestamp: number;
}

export function useEventListener(
    lobbyId: string | undefined,
    onMessage: (message: SSEMessage) => void
) {
    // Keep a ref to the latest onMessage so the EventSource doesn't need to be re-created
    // whenever the handler identity changes (which happens when parent state updates).
    const onMessageRef = useRef(onMessage);
    useEffect(() => {
        onMessageRef.current = onMessage;
    }, [onMessage]);

    useEffect(() => {
        if (!lobbyId) return;

        const eventSource = new EventSourcePolyfill(
            `/api/lobbies/${lobbyId}/events`,
            {
                headers: {
                    ...getAuthHeaders(),
                    "Accept": "text/event-stream"
                } as Record<string, string>,

                withCredentials: true,
            }
        );

        const handleEvent = (event: any) => {
            try {
                const message: SSEMessage = JSON.parse(event.data);
                // Use the latest handler from the ref
                onMessageRef.current(message);
            } catch (error) {
                console.error("Error parsing SSE message:", error);
            }
        };

        eventSource.onmessage = handleEvent;

        EVENT_TYPES.forEach((type) => {
            eventSource.addEventListener(type, handleEvent as any);
        });

        eventSource.onerror = (error) => {
            if ((error as any).status === 401) {
                console.error("SSE Unauthorized. Token might be expired.");
            }
        };

        return () => {
            eventSource.close();
        };
    }, [lobbyId]);
}
