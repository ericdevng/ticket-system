import { defineStore } from 'pinia';
import api from '../lib/api';

export const useDepartmentsStore = defineStore('departments', {
    state: () => ({
        items: [],
        loading: false,
        error: null,
        errors: {},
    }),

    getters: {
        list: (state) => state.items,
    },

    actions: {
        async fetchAll() {
            this.loading = true;
            this.error = null;
            try {
                const { data } = await api.get('/departments');
                this.items = data.data;
            } catch (err) {
                this.error = err.response?.data?.message ?? 'Error al cargar departamentos.';
            } finally {
                this.loading = false;
            }
        },

        async create(name) {
            this.error = null;
            this.errors = {};
            try {
                const { data } = await api.post('/departments', { name });
                this.items.push(data.data);
                return data.data;
            } catch (err) {
                if (err.response?.status === 422) {
                    this.errors = err.response.data.errors ?? {};
                    this.error = err.response.data.message ?? 'Error de validación.';
                } else {
                    this.error = err.response?.data?.message ?? 'Error al crear departamento.';
                }
                return null;
            }
        },

        async update(id, name) {
            this.error = null;
            this.errors = {};
            try {
                const { data } = await api.put(`/departments/${id}`, { name });
                const idx = this.items.findIndex((d) => d.id === id);
                if (idx !== -1) this.items[idx] = data.data;
                return data.data;
            } catch (err) {
                if (err.response?.status === 422) {
                    this.errors = err.response.data.errors ?? {};
                    this.error = err.response.data.message ?? 'Error de validación.';
                } else {
                    this.error = err.response?.data?.message ?? 'Error al actualizar departamento.';
                }
                return null;
            }
        },

        async remove(id) {
            this.error = null;
            try {
                await api.delete(`/departments/${id}`);
                this.items = this.items.filter((d) => d.id !== id);
                return true;
            } catch (err) {
                this.error = err.response?.data?.message ?? 'Error al eliminar departamento.';
                return false;
            }
        },
    },
});
