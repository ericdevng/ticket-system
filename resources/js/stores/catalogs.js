import { defineStore } from 'pinia';
import api from '../lib/api';

export const useCatalogsStore = defineStore('catalogs', {
    state: () => ({
        departments: [],
        categories: [],
        agents: [],
        loading: false,
    }),

    actions: {
        async fetchDepartments() {
            if (this.departments.length) return;
            this.loading = true;
            try {
                const { data } = await api.get('/departments/list');
                this.departments = data.data;
            } catch {
                this.departments = [];
            } finally {
                this.loading = false;
            }
        },

        async fetchCategories() {
            if (this.categories.length) return;
            this.loading = true;
            try {
                const { data } = await api.get('/categories');
                this.categories = data.data;
            } catch {
                this.categories = [];
            } finally {
                this.loading = false;
            }
        },

        async fetchAgents() {
            if (this.agents.length) return;
            this.loading = true;
            try {
                const { data } = await api.get('/agents');
                this.agents = data.data;
            } catch {
                this.agents = [];
            } finally {
                this.loading = false;
            }
        },
    },
});