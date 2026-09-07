<script setup>
import { onMounted, watch, ref, computed } from 'vue';
import InputText from 'primevue/inputtext';
import Select from 'primevue/select';
import Button from 'primevue/button';
import Skeleton from 'primevue/skeleton';
import IconField from 'primevue/iconfield';
import InputIcon from 'primevue/inputicon';
import { useTicketsStore } from '../../stores/tickets';
import { useCatalogsStore } from '../../stores/catalogs';
import { formatDate, relativeTime } from '../../composables/useDates';
import { statusMeta, priorityMeta, STATUS, PRIORITY } from '../../lib/labels';

const store = useTicketsStore();
const catalogs = useCatalogsStore();

const emit = defineEmits(['select']);

const statusOptions = [
    { label: 'Todos', value: null },
    ...Object.entries(STATUS).map(([key, meta]) => ({ label: meta.label, value: key })),
];

const priorityOptions = [
    { label: 'Todas', value: null },
    ...Object.entries(PRIORITY).map(([key, meta]) => ({ label: meta.label, value: Number(key) })),
];

onMounted(() => {
    store.fetchTickets();
    catalogs.fetchDepartments();
});

watch(() => store.filters, () => {
    store.fetchTickets();
}, { deep: true });

function onSearch(event) {
    store.setFilter('search', event.target.value);
}

function selectTicket(ticket) {
    store.selectTicket(ticket.id);
    emit('select', ticket);
}

const hasActiveFilters = computed(() => {
    return store.filters.status || store.filters.priority || store.filters.department_id || store.filters.search;
});
</script>

<template>
    <div class="flex h-full flex-col border-r border-slate-200 bg-white dark:border-slate-800 dark:bg-slate-900">
        <!-- Header con filtros -->
        <div class="shrink-0 space-y-3 border-b border-slate-200 p-3 dark:border-slate-800">
            <!-- Búsqueda -->
            <IconField>
                <InputIcon class="pi pi-search" />
                <InputText
                    :model-value="store.filters.search"
                    placeholder="Buscar tickets..."
                    class="w-full"
                    @input="onSearch"
                />
            </IconField>

            <!-- Filtros -->
            <div class="flex flex-wrap gap-2">
                <Select
                    :model-value="store.filters.status"
                    :options="statusOptions"
                    optionLabel="label"
                    optionValue="value"
                    placeholder="Estado"
                    class="w-32"
                    size="small"
                    @update:model-value="store.setFilter('status', $event)"
                />

                <Select
                    :model-value="store.filters.priority"
                    :options="priorityOptions"
                    optionLabel="label"
                    optionValue="value"
                    placeholder="Prioridad"
                    class="w-32"
                    size="small"
                    @update:model-value="store.setFilter('priority', $event)"
                />

                <Button
                    v-if="hasActiveFilters"
                    icon="pi pi-filter-slash"
                    text
                    rounded
                    size="small"
                    label="Limpiar"
                    @click="store.resetFilters()"
                />
            </div>

            <!-- Contador -->
            <p class="text-sm text-slate-500 dark:text-slate-400">
                {{ store.total }} ticket{{ store.total !== 1 ? 's' : '' }}
            </p>
        </div>

        <!-- Lista de tickets -->
        <div class="flex-1 overflow-y-auto">
            <!-- Loading skeleton -->
            <div v-if="store.loading && !store.tickets.length" class="space-y-2 p-3">
                <div v-for="i in 5" :key="i" class="flex items-center gap-3 rounded-lg p-3">
                    <Skeleton width="2rem" height="2rem" />
                    <div class="flex-1">
                        <Skeleton width="80%" height="1rem" class="mb-1" />
                        <Skeleton width="60%" height="0.75rem" />
                    </div>
                </div>
            </div>

            <!-- Empty state -->
            <div
                v-else-if="!store.tickets.length && !store.loading"
                class="flex flex-col items-center justify-center py-12 text-center"
            >
                <div class="mb-3 flex h-12 w-12 items-center justify-center rounded-xl bg-slate-100 dark:bg-slate-800">
                    <i class="pi pi-inbox text-xl text-slate-400"></i>
                </div>
                <p class="text-base font-medium text-slate-600 dark:text-slate-300">
                    {{ hasActiveFilters ? 'No se encontraron tickets' : 'No hay tickets' }}
                </p>
                <p class="mt-1 text-sm text-slate-400 dark:text-slate-500">
                    {{ hasActiveFilters ? 'Prueba ajustando los filtros' : 'Crea tu primer ticket' }}
                </p>
            </div>

            <!-- Tickets -->
            <div v-else class="divide-y divide-slate-100 dark:divide-slate-800">
                <button
                    v-for="ticket in store.tickets"
                    :key="ticket.id"
                    class="flex w-full items-start gap-3 p-3 text-left transition-colors hover:bg-slate-50 dark:hover:bg-slate-800/50"
                    :class="{ 'bg-primary-50 dark:bg-primary-500/10': store.selectedId === ticket.id }"
                    @click="selectTicket(ticket)"
                >
                    <!-- ID -->
                    <div class="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-slate-100 text-xs font-bold text-slate-600 dark:bg-slate-800 dark:text-slate-400">
                        #{{ ticket.id }}
                    </div>

                    <!-- Contenido -->
                    <div class="min-w-0 flex-1">
                        <div class="flex items-center gap-2">
                            <p class="truncate text-base font-medium text-slate-800 dark:text-slate-200">
                                {{ ticket.subject }}
                            </p>
                        </div>
                        <div class="mt-1 flex items-center gap-2">
                            <span :class="statusMeta(ticket.status).pill" class="text-xs">
                                {{ statusMeta(ticket.status).label }}
                            </span>
                            <span :class="priorityMeta(ticket.priority).pill" class="text-xs">
                                {{ priorityMeta(ticket.priority).label }}
                            </span>
                        </div>
                        <div class="mt-1 flex items-center gap-2 text-xs text-slate-400 dark:text-slate-500">
                            <span>{{ ticket.department?.name ?? '—' }}</span>
                            <span>·</span>
                            <span>{{ relativeTime(ticket.created_at) }}</span>
                        </div>
                    </div>
                </button>
            </div>
        </div>

        <!-- Paginación -->
        <div
            v-if="store.meta && store.meta.total > store.filters.per_page"
            class="flex items-center justify-between border-t border-slate-200 px-3 py-2 dark:border-slate-800"
        >
            <p class="text-xs text-slate-500 dark:text-slate-400">
                {{ store.currentPage }}/{{ store.totalPages }}
            </p>
            <div class="flex items-center gap-1">
                <Button
                    icon="pi pi-chevron-left"
                    text
                    rounded
                    size="small"
                    :disabled="store.currentPage <= 1"
                    @click="store.setPage(store.currentPage - 1)"
                />
                <Button
                    icon="pi pi-chevron-right"
                    text
                    rounded
                    size="small"
                    :disabled="store.currentPage >= store.totalPages"
                    @click="store.setPage(store.currentPage + 1)"
                />
            </div>
        </div>
    </div>
</template>
