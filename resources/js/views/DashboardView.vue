<script setup>
import { onMounted } from 'vue';
import { useRouter } from 'vue-router';
import Card from 'primevue/card';
import Button from 'primevue/button';
import Skeleton from 'primevue/skeleton';
import { useAuthStore } from '../stores/auth';
import { useDashboardStore } from '../stores/dashboard';
import { formatDate, relativeTime } from '../composables/useDates';
import { statusMeta, priorityMeta } from '../lib/labels';

const auth = useAuthStore();
const dashboard = useDashboardStore();
const router = useRouter();

onMounted(() => {
    dashboard.fetchStats();
});
</script>

<template>
    <div class="space-y-6 p-6">
        <!-- saludo -->
        <div class="flex flex-col gap-1">
            <p class="text-sm text-slate-500 dark:text-slate-400">
                {{ new Date().toLocaleDateString('es-ES', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' }) }}
            </p>
            <h2 class="text-2xl font-semibold tracking-tight text-slate-900 dark:text-slate-100">
                Bienvenido, {{ auth.user?.name?.split(' ')[0] ?? 'usuario' }}
            </h2>
            <p class="max-w-2xl text-sm leading-relaxed text-slate-500 dark:text-slate-400">
                Resumen de la actividad de soporte. Aquí tienes los tickets más recientes y las métricas generales.
            </p>
        </div>

        <!-- kpis -->
        <div class="grid grid-cols-2 gap-3 lg:grid-cols-4">
            <template v-if="dashboard.loading">
                <Card v-for="i in 4" :key="i" class="border-0 shadow-sm">
                    <template #content>
                        <Skeleton width="2.5rem" height="2.5rem" class="mb-3" />
                        <Skeleton width="4rem" height="1.75rem" class="mb-1" />
                        <Skeleton width="5rem" height="0.75rem" />
                    </template>
                </Card>
            </template>

            <template v-else>
                <Card
                    v-for="kpi in dashboard.kpis"
                    :key="kpi.key"
                    class="border-0 shadow-sm transition-shadow hover:shadow-md"
                >
                    <template #content>
                        <div class="flex items-start justify-between">
                            <div>
                                <p class="text-2xl font-bold text-slate-800 dark:text-slate-100">
                                    {{ kpi.value }}
                                </p>
                                <p class="mt-0.5 text-sm text-slate-500 dark:text-slate-400">
                                    {{ kpi.label }}
                                </p>
                            </div>
                            <div class="flex h-10 w-10 items-center justify-center rounded-xl" :class="kpi.color">
                                <i :class="kpi.icon" class="text-lg"></i>
                            </div>
                        </div>
                    </template>
                </Card>
            </template>
        </div>

        <!-- Tickets recientes -->
        <Card class="border-0 shadow-sm">
            <template #title>
                <div class="flex items-center justify-between">
                    <div class="flex items-center gap-2 text-base">
                        <i class="pi pi-inbox text-primary-500"></i>
                        <span>Tickets recientes</span>
                    </div>
                    <RouterLink to="/tickets">
                        <Button label="Ver todos" text size="small" />
                    </RouterLink>
                </div>
            </template>
            <template #content>
                <!-- Loading -->
                <div v-if="dashboard.loading" class="space-y-3">
                    <div v-for="i in 3" :key="i" class="flex items-center gap-4 rounded-lg border border-slate-100 p-3 dark:border-slate-800">
                        <Skeleton shape="circle" size="2rem" />
                        <div class="flex-1">
                            <Skeleton width="60%" height="0.875rem" class="mb-1.5" />
                            <Skeleton width="40%" height="0.75rem" />
                        </div>
                        <Skeleton width="4rem" height="1.5rem" />
                    </div>
                </div>

                <!-- Empty state -->
                <div
                    v-else-if="!dashboard.stats?.recent?.length"
                    class="flex flex-col items-center justify-center py-12 text-center"
                >
                    <div class="mb-4 flex h-16 w-16 items-center justify-center rounded-2xl bg-slate-100 dark:bg-slate-800">
                        <i class="pi pi-inbox text-2xl text-slate-400"></i>
                    </div>
                    <p class="text-sm font-medium text-slate-600 dark:text-slate-300">No hay tickets todavía</p>
                    <p class="mt-1 text-xs text-slate-400 dark:text-slate-500">Los tickets que crees o te asignen aparecerán aquí.</p>
                    <Button label="Crear primer ticket" icon="pi pi-plus" class="mt-4" size="small" />
                </div>

                <!-- Lista -->
                <div v-else class="divide-y divide-slate-100 dark:divide-slate-800">
                    <div
                        v-for="ticket in dashboard.stats.recent"
                        :key="ticket.id"
                        class="flex items-center gap-3 py-3 first:pt-0 last:pb-0"
                    >
                        <div
                            class="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg text-xs font-bold"
                            :class="priorityMeta(ticket.priority).pill"
                        >
                            #{{ ticket.id }}
                        </div>

                        <div class="min-w-0 flex-1">
                            <div class="flex items-center gap-2">
                                <p class="truncate text-sm font-medium text-slate-700 dark:text-slate-200">
                                    {{ ticket.subject }}
                                </p>
                                <span :class="statusMeta(ticket.status).pill" class="shrink-0">
                                    {{ statusMeta(ticket.status).label }}
                                </span>
                            </div>
                            <div class="mt-0.5 flex items-center gap-2 text-xs text-slate-400 dark:text-slate-500">
                                <span>{{ ticket.department?.name ?? '—' }}</span>
                                <span>·</span>
                                <span>{{ ticket.creator?.name ?? '—' }}</span>
                                <span>·</span>
                                <span>{{ relativeTime(ticket.created_at) }}</span>
                            </div>
                        </div>
                    </div>
                </div>
            </template>
        </Card>
    </div>
</template>