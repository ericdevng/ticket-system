<script setup>
import { computed } from 'vue';
import Timeline from 'primevue/timeline';
import Avatar from 'primevue/avatar';
import { useTicketsStore } from '../../stores/tickets';
import { relativeTime, initials } from '../../composables/useDates';
import { statusMeta, priorityMeta } from '../../lib/labels';

const store = useTicketsStore();

const history = computed(() => store.history);

const actionLabels = {
    created: { label: 'Ticket creado', icon: 'pi pi-plus-circle', color: 'text-blue-500' },
    assigned: { label: 'Agente asignado', icon: 'pi pi-user-plus', color: 'text-purple-500' },
    unassigned: { label: 'Agente desasignado', icon: 'pi pi-user-minus', color: 'text-orange-500' },
    accepted: { label: 'Ticket aceptado', icon: 'pi pi-check-circle', color: 'text-cyan-500' },
    status_changed: { label: 'Estado cambiado', icon: 'pi pi-arrow-right-arrow-left', color: 'text-yellow-500' },
    confirmed_resolved: { label: 'Resolución confirmada', icon: 'pi pi-verified', color: 'text-green-500' },
    closed: { label: 'Ticket cerrado', icon: 'pi pi-lock', color: 'text-red-500' },
    reopened: { label: 'Ticket reabierto', icon: 'pi pi-refresh', color: 'text-indigo-500' },
    field_changed: { label: 'Campo modificado', icon: 'pi pi-pencil', color: 'text-slate-500' },
    agent_change_requested: { label: 'Cambio de agente solicitado', icon: 'pi pi-send', color: 'text-pink-500' },
    agent_change_approved: { label: 'Cambio de agente aprobado', icon: 'pi pi-check', color: 'text-green-500' },
    agent_change_rejected: { label: 'Cambio de agente rechazado', icon: 'pi pi-times', color: 'text-red-500' },
};

function getActionInfo(action) {
    if (action.startsWith('field_changed:')) {
        const field = action.split(':')[1];
        const fieldLabels = {
            priority: 'prioridad',
            subject: 'asunto',
            description: 'descripción',
            category_id: 'categoría',
            department_id: 'departamento',
        };
        return { label: `${fieldLabels[field] || field} modificado`, icon: 'pi pi-pencil', color: 'text-slate-500' };
    }
    return actionLabels[action] || { label: action, icon: 'pi pi-info-circle', color: 'text-slate-400' };
}

function formatValue(value, action) {
    if (value === null || value === undefined) return '—';
    if (action === 'field_changed:priority') {
        return priorityMeta(value).label;
    }
    if (action === 'status_changed' || action === 'reopened' || action === 'closed') {
        return statusMeta(value).label;
    }
    return value;
}
</script>

<template>
    <div class="p-4">
        <h3 class="mb-4 text-sm font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400">
            Historial de cambios
        </h3>

        <div v-if="!history.length" class="py-6 text-center text-sm text-slate-400 dark:text-slate-500">
            No hay registros de cambios.
        </div>

        <div v-else class="relative space-y-4">
            <div
                v-for="entry in history"
                :key="entry.id"
                class="flex gap-3"
            >
                <!-- Icono -->
                <div class="flex flex-col items-center">
                    <div
                        class="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-slate-100 dark:bg-slate-800"
                    >
                        <i class="pi text-xs" :class="[getActionInfo(entry.action).icon, getActionInfo(entry.action).color]"></i>
                    </div>
                    <div class="mt-1 h-full w-px bg-slate-200 dark:bg-slate-700"></div>
                </div>

                <!-- Contenido -->
                <div class="min-w-0 flex-1 pb-4">
                    <div class="flex items-center gap-2">
                        <Avatar
                            :label="initials(entry.user?.name)"
                            shape="circle"
                            class="text-xs"
                            size="small"
                        />
                        <span class="text-sm font-medium text-slate-700 dark:text-slate-200">
                            {{ entry.user?.name ?? 'Sistema' }}
                        </span>
                    </div>
                    <p class="mt-1 text-sm text-slate-600 dark:text-slate-300">
                        {{ getActionInfo(entry.action).label }}
                    </p>
                    <div v-if="entry.old_value || entry.new_value" class="mt-1 flex items-center gap-1 text-xs">
                        <span v-if="entry.old_value" class="text-slate-400 line-through dark:text-slate-500">
                            {{ formatValue(entry.old_value, entry.action) }}
                        </span>
                        <span v-if="entry.old_value && entry.new_value" class="text-slate-400 dark:text-slate-500">→</span>
                        <span v-if="entry.new_value" class="font-medium text-slate-600 dark:text-slate-300">
                            {{ formatValue(entry.new_value, entry.action) }}
                        </span>
                    </div>
                    <p class="mt-1 text-xs text-slate-400 dark:text-slate-500">
                        {{ relativeTime(entry.created_at) }}
                    </p>
                </div>
            </div>
        </div>
    </div>
</template>
