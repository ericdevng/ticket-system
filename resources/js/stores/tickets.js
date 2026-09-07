import { defineStore } from 'pinia';
import api from '../lib/api';

export const useTicketsStore = defineStore('tickets', {
    state: () => ({
        tickets: [],
        meta: null,
        current: null,
        selectedId: null,
        showCreateDialog: false,
        comments: [],
        history: [],
        loading: false,
        error: null,
        errors: {},
        filters: {
            status: null,
            priority: null,
            department_id: null,
            category_id: null,
            search: '',
            page: 1,
            per_page: 15,
        },
    }),

    getters: {
        totalPages: (state) => state.meta?.last_page ?? 1,
        currentPage: (state) => state.meta?.current_page ?? 1,
        total: (state) => state.meta?.total ?? 0,
        selectedTicket: (state) => state.tickets.find((t) => t.id === state.selectedId) ?? null,
    },

    actions: {
        async fetchTickets() {
            this.loading = true;
            this.error = null;
            try {
                const params = {};
                if (this.filters.search) params.search = this.filters.search;
                if (this.filters.status) params.status = this.filters.status;
                if (this.filters.priority) params.priority = this.filters.priority;
                if (this.filters.department_id) params.department_id = this.filters.department_id;
                if (this.filters.category_id) params.category_id = this.filters.category_id;
                params.page = this.filters.page;
                params.per_page = this.filters.per_page;

                const { data } = await api.get('/tickets', { params });
                this.tickets = data.data;
                this.meta = data.meta;
            } catch (err) {
                this.error = err.response?.data?.message ?? 'Error al cargar tickets.';
            } finally {
                this.loading = false;
            }
        },

        async fetchTicket(id) {
            this.loading = true;
            this.error = null;
            try {
                const { data } = await api.get(`/tickets/${id}`);
                this.current = data.data;
            } catch (err) {
                this.error = err.response?.data?.message ?? 'Error al cargar ticket.';
            } finally {
                this.loading = false;
            }
        },

        async createTicket(payload) {
            this.loading = true;
            this.error = null;
            this.errors = {};
            try {
                const { data } = await api.post('/tickets', payload);
                this.tickets.unshift(data.data);
                return data.data;
            } catch (err) {
                if (err.response?.status === 422) {
                    this.errors = err.response.data.errors ?? {};
                    this.error = err.response.data.message ?? 'Error de validación.';
                } else {
                    this.error = err.response?.data?.message ?? 'Error al crear ticket.';
                }
                return null;
            } finally {
                this.loading = false;
            }
        },

        async updateTicket(id, payload) {
            this.error = null;
            try {
                const { data } = await api.put(`/tickets/${id}`, payload);
                const idx = this.tickets.findIndex((t) => t.id === id);
                if (idx !== -1) this.tickets[idx] = data.data;
                if (this.current?.id === id) this.current = data.data;
                return data.data;
            } catch (err) {
                this.error = err.response?.data?.message ?? 'Error al actualizar ticket.';
                return null;
            }
        },

        async changeStatus(id, status) {
            this.error = null;
            try {
                const { data } = await api.post(`/tickets/${id}/status`, { status });
                const idx = this.tickets.findIndex((t) => t.id === id);
                if (idx !== -1) this.tickets[idx] = data.data;
                if (this.current?.id === id) this.current = data.data;
                return data.data;
            } catch (err) {
                this.error = err.response?.data?.message ?? 'Error al cambiar estado.';
                return null;
            }
        },

        async confirmResolved(id) {
            this.error = null;
            try {
                const { data } = await api.post(`/tickets/${id}/confirm`);
                const idx = this.tickets.findIndex((t) => t.id === id);
                if (idx !== -1) this.tickets[idx] = data.data;
                if (this.current?.id === id) {
                    this.current = data.data;
                    this.fetchHistory(id);
                }
                return data.data;
            } catch (err) {
                this.error = err.response?.data?.message ?? 'Error al confirmar.';
                return null;
            }
        },

        async close(id) {
            this.error = null;
            try {
                const { data } = await api.post(`/tickets/${id}/close`);
                const idx = this.tickets.findIndex((t) => t.id === id);
                if (idx !== -1) this.tickets[idx] = data.data;
                if (this.current?.id === id) {
                    this.current = data.data;
                    this.fetchHistory(id);
                }
                return data.data;
            } catch (err) {
                this.error = err.response?.data?.message ?? 'Error al cerrar.';
                return null;
            }
        },

        async reopen(id) {
            this.error = null;
            try {
                const { data } = await api.post(`/tickets/${id}/reopen`);
                const idx = this.tickets.findIndex((t) => t.id === id);
                if (idx !== -1) this.tickets[idx] = data.data;
                if (this.current?.id === id) {
                    this.current = data.data;
                    this.fetchHistory(id);
                }
                return data.data;
            } catch (err) {
                this.error = err.response?.data?.message ?? 'Error al reabrir.';
                return null;
            }
        },

        async assign(id, agentId) {
            this.error = null;
            try {
                const { data } = await api.post(`/tickets/${id}/assign`, { assigned_agent_id: agentId });
                if (this.current?.id === id) this.current = data.data;
                const idx = this.tickets.findIndex((t) => t.id === id);
                if (idx !== -1) this.tickets[idx] = data.data;
                return data.data;
            } catch (err) {
                this.error = err.response?.data?.message ?? 'Error al asignar.';
                return null;
            }
        },

        async requestAgentChange(ticketId, requestedAgentId, reason) {
            this.error = null;
            try {
                const { data } = await api.post(`/tickets/${ticketId}/agent-change-requests`, {
                    requested_agent_id: requestedAgentId,
                    reason,
                });
                return data.data;
            } catch (err) {
                this.error = err.response?.data?.message ?? 'Error al solicitar cambio.';
                return null;
            }
        },

        async fetchComments(ticketId) {
            try {
                const { data } = await api.get(`/tickets/${ticketId}/comments`);
                this.comments = data.data;
            } catch {
                this.comments = [];
            }
        },

        async fetchHistory(ticketId) {
            try {
                const { data } = await api.get(`/tickets/${ticketId}/history`);
                this.history = data.data;
            } catch {
                this.history = [];
            }
        },

        async addComment(ticketId, content) {
            this.errors = {};
            try {
                const { data } = await api.post(`/tickets/${ticketId}/comments`, { content });
                this.comments.unshift(data.data);
                return data.data;
            } catch (err) {
                if (err.response?.status === 422) {
                    this.errors = err.response.data.errors ?? {};
                } else {
                    this.error = err.response?.data?.message ?? 'Error al comentar.';
                }
                return null;
            }
        },

        setFilter(key, value) {
            this.filters[key] = value;
            this.filters.page = 1;
        },

        resetFilters() {
            this.filters = {
                status: null,
                priority: null,
                department_id: null,
                category_id: null,
                search: '',
                page: 1,
                per_page: 15,
            };
        },

        setPage(page) {
            this.filters.page = page;
        },

        selectTicket(id) {
            this.selectedId = id;
        },

        clearSelection() {
            this.selectedId = null;
            this.current = null;
            this.comments = [];
            this.history = [];
        },

        updateTicketFromSSE(ticketData) {
            const idx = this.tickets.findIndex((t) => t.id === ticketData.id);
            if (idx !== -1) {
                this.tickets[idx] = { ...this.tickets[idx], ...ticketData };
            }
            if (this.current?.id === ticketData.id) {
                this.current = { ...this.current, ...ticketData };
                this.fetchHistory(ticketData.id);
                this.fetchComments(ticketData.id);
            }
        },
    },
});