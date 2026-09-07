import { defineStore } from 'pinia';
import api from '../lib/api';

export const useUsersStore = defineStore('users', {
    state: () => ({
        items: [],
        meta: null,
        loading: false,
        error: null,
        errors: {},
        filters: {
            search: '',
            role: null,
            department_id: null,
            page: 1,
            per_page: 15,
        },
    }),

    getters: {
        totalPages: (state) => state.meta?.last_page ?? 1,
        currentPage: (state) => state.meta?.current_page ?? 1,
        total: (state) => state.meta?.total ?? 0,
    },

    actions: {
        async fetchAll() {
            this.loading = true;
            this.error = null;
            try {
                const params = {};
                if (this.filters.search) params.search = this.filters.search;
                if (this.filters.role) params.role = this.filters.role;
                if (this.filters.department_id) params.department_id = this.filters.department_id;
                params.page = this.filters.page;
                params.per_page = this.filters.per_page;

                const { data } = await api.get('/users', { params });
                this.items = data.data;
                this.meta = data.meta;
            } catch (err) {
                this.error = err.response?.data?.message ?? 'Error al cargar usuarios.';
            } finally {
                this.loading = false;
            }
        },

        async create(payload) {
            this.error = null;
            this.errors = {};
            try {
                const { data } = await api.post('/users', payload);
                return data.data;
            } catch (err) {
                if (err.response?.status === 422) {
                    this.errors = err.response.data.errors ?? {};
                    this.error = err.response.data.message ?? 'Error de validación.';
                } else {
                    this.error = err.response?.data?.message ?? 'Error al crear usuario.';
                }
                return null;
            }
        },

        async update(id, payload) {
            this.error = null;
            this.errors = {};
            try {
                const { data } = await api.put(`/users/${id}`, payload);
                const idx = this.items.findIndex((u) => u.id === id);
                if (idx !== -1) this.items[idx] = data.data;
                return data.data;
            } catch (err) {
                if (err.response?.status === 422) {
                    this.errors = err.response.data.errors ?? {};
                    this.error = err.response.data.message ?? 'Error de validación.';
                } else {
                    this.error = err.response?.data?.message ?? 'Error al actualizar usuario.';
                }
                return null;
            }
        },

        async remove(id) {
            this.error = null;
            try {
                await api.delete(`/users/${id}`);
                this.items = this.items.filter((u) => u.id !== id);
                return true;
            } catch (err) {
                this.error = err.response?.data?.message ?? 'Error al eliminar usuario.';
                return false;
            }
        },

        setFilter(key, value) {
            this.filters[key] = value;
            this.filters.page = 1;
        },

        resetFilters() {
            this.filters = {
                search: '',
                role: null,
                department_id: null,
                page: 1,
                per_page: 15,
            };
        },

        setPage(page) {
            this.filters.page = page;
        },
    },
});
