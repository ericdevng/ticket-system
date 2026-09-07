import { defineStore } from 'pinia';
import api from '../lib/api';
import { connectSSE, disconnectSSE, onSSEEvent } from '../lib/sse';
import { useTicketsStore } from './tickets';

export const useNotificationsStore = defineStore('notifications', {
    state: () => ({
        items: [],
        meta: null,
        unreadCount: 0,
        loading: false,
        connected: false,
    }),

    getters: {
        recent: (state) => state.items.slice(0, 10),
        hasUnread: (state) => state.unreadCount > 0,
    },

    actions: {
        async fetchNotifications(page = 1) {
            this.loading = true;
            try {
                const { data } = await api.get('/notifications', { params: { page, per_page: 15 } });
                this.items = data.data;
                this.meta = data.meta;
            } catch (err) {
                console.error('Error fetching notifications:', err);
            } finally {
                this.loading = false;
            }
        },

        async fetchUnreadCount() {
            try {
                const { data } = await api.get('/notifications/unread-count');
                this.unreadCount = data.data.count;
            } catch (err) {
                console.error('Error fetching unread count:', err);
            }
        },

        async markAsRead(id) {
            try {
                await api.post(`/notifications/${id}/read`);
                const notification = this.items.find((n) => n.id === id);
                if (notification && !notification.read_at) {
                    notification.read_at = new Date().toISOString();
                    this.unreadCount = Math.max(0, this.unreadCount - 1);
                }
            } catch (err) {
                console.error('Error marking notification as read:', err);
            }
        },

        async markAllAsRead() {
            try {
                await api.post('/notifications/read-all');
                this.items.forEach((n) => {
                    if (!n.read_at) n.read_at = new Date().toISOString();
                });
                this.unreadCount = 0;
            } catch (err) {
                console.error('Error marking all as read:', err);
            }
        },

        startListening(token) {
            connectSSE(token);

            onSSEEvent('notification', (notification) => {
                this.items.unshift(notification);
                this.unreadCount++;
                this.fetchUnreadCount();

                const ticketsStore = useTicketsStore();
                if (notification.ticket) {
                    ticketsStore.updateTicketFromSSE(notification.ticket);
                }
            });

            onSSEEvent('connected', () => {
                this.connected = true;
            });

            onSSEEvent('heartbeat', () => {});
        },

        stopListening() {
            disconnectSSE();
            this.connected = false;
        },

        addNotification(notification) {
            this.items.unshift(notification);
            this.unreadCount++;
        },
    },
});
