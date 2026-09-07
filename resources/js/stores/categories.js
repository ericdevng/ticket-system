import { defineStore } from 'pinia';
import api from '../lib/api';

export const useCategoriesStore = defineStore('categories', {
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
                const { data } = await api.get('/categories');
                this.items = data.data;
            } catch (err) {
                this.error = err.response?.data?.message ?? 'Error al cargar categorías.';
            } finally {
                this.loading = false;
            }
        },

        async create(name) {
            this.error = null;
            this.errors = {};
            try {
                const { data } = await api.post('/categories', { name });
                this.items.push(data.data);
                return data.data;
            } catch (err) {
                if (err.response?.status === 422) {
                    this.errors = err.response.data.errors ?? {};
                    this.error = err.response.data.message ?? 'Error de validación.';
                } else {
                    this.error = err.response?.data?.message ?? 'Error al crear categoría.';
                }
                return null;
            }
        },

        async update(id, name) {
            this.error = null;
            this.errors = {};
            try {
                const { data } = await api.put(`/categories/${id}`, { name });
                const idx = this.items.findIndex((c) => c.id === id);
                if (idx !== -1) this.items[idx] = data.data;
                return data.data;
            } catch (err) {
                if (err.response?.status === 422) {
                    this.errors = err.response.data.errors ?? {};
                    this.error = err.response.data.message ?? 'Error de validación.';
                } else {
                    this.error = err.response?.data?.message ?? 'Error al actualizar categoría.';
                }
                return null;
            }
        },

        async remove(id) {
            this.error = null;
            try {
                await api.delete(`/categories/${id}`);
                this.items = this.items.filter((c) => c.id !== id);
                return true;
            } catch (err) {
                this.error = err.response?.data?.message ?? 'Error al eliminar categoría.';
                return false;
            }
        },
    },
});
