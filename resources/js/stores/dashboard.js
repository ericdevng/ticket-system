import { defineStore } from 'pinia';
import api from '../lib/api';

export const useDashboardStore = defineStore('dashboard', {
    state: () => ({
        stats: null,
        loading: false,
        error: null,
    }),

    getters: {
        kpis: (state) => {
            if (!state.stats) return [];
            return [
                { key: 'total', label: 'Total tickets', value: state.stats.total, icon: 'pi pi-ticket', color: 'bg-primary-100 text-primary-700 dark:bg-primary-400/15 dark:text-primary-300' },
                { key: 'waiting', label: 'En espera', value: state.stats.waiting, icon: 'pi pi-clock', color: 'bg-amber-100 text-amber-700 dark:bg-amber-400/15 dark:text-amber-300' },
                { key: 'in_progress', label: 'En proceso', value: state.stats.in_progress, icon: 'pi pi-sync', color: 'bg-sky-100 text-sky-700 dark:bg-sky-400/15 dark:text-sky-300' },
                { key: 'finished', label: 'Terminados', value: state.stats.finished, icon: 'pi pi-check-circle', color: 'bg-emerald-100 text-emerald-700 dark:bg-emerald-400/15 dark:text-emerald-300' },
            ];
        },
    },

    actions: {
        async fetchStats() {
            this.loading = true;
            this.error = null;
            try {
                const { data } = await api.get('/dashboard/stats');
                this.stats = data.data;
            } catch (err) {
                this.error = err.response?.data?.message ?? 'Error al cargar estadísticas.';
            } finally {
                this.loading = false;
            }
        },
    },
});