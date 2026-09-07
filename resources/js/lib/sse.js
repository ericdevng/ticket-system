import api from './api';

let eventSource = null;
let reconnectTimeout = null;
let reconnectAttempts = 0;
const MAX_RECONNECT_DELAY = 30000;
const listeners = new Map();

export function connectSSE(token) {
    if (eventSource) {
        disconnectSSE();
    }

    const baseUrl = api.defaults.baseURL?.replace('/api/v1', '') || '';
    const url = `${baseUrl}/api/v1/stream`;

    eventSource = new EventSource(`${url}?token=${token}`);

    eventSource.addEventListener('connected', (e) => {
        reconnectAttempts = 0;
        emit('connected', JSON.parse(e.data));
    });

    eventSource.addEventListener('notification', (e) => {
        emit('notification', JSON.parse(e.data));
    });

    eventSource.addEventListener('ticket_updated', (e) => {
        emit('ticket_updated', JSON.parse(e.data));
    });

    eventSource.addEventListener('comment_added', (e) => {
        emit('comment_added', JSON.parse(e.data));
    });

    eventSource.addEventListener('heartbeat', () => {});

    eventSource.onerror = () => {
        eventSource.close();
        eventSource = null;
        scheduleReconnect(token);
    };
}

export function disconnectSSE() {
    if (eventSource) {
        eventSource.close();
        eventSource = null;
    }
    if (reconnectTimeout) {
        clearTimeout(reconnectTimeout);
        reconnectTimeout = null;
    }
    reconnectAttempts = 0;
}

function scheduleReconnect(token) {
    const delay = Math.min(1000 * Math.pow(2, reconnectAttempts), MAX_RECONNECT_DELAY);
    reconnectAttempts++;

    reconnectTimeout = setTimeout(() => {
        connectSSE(token);
    }, delay);
}

export function onSSEEvent(event, callback) {
    if (!listeners.has(event)) {
        listeners.set(event, new Set());
    }
    listeners.get(event).add(callback);

    return () => {
        listeners.get(event)?.delete(callback);
    };
}

function emit(event, data) {
    listeners.get(event)?.forEach((cb) => cb(data));
}
