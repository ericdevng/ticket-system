<script setup>
import { onMounted, computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import Button from 'primevue/button';
import Skeleton from 'primevue/skeleton';
import ConfirmDialog from 'primevue/confirmdialog';
import { useToast } from 'primevue/usetoast';
import { useTicketsStore } from '../stores/tickets';
import { useAuthStore } from '../stores/auth';
import { formatDate } from '../composables/useDates';
import { statusMeta, priorityMeta } from '../lib/labels';
import { useTicketActions } from '../composables/useTicketActions';
import CommentList from '../components/tickets/CommentList.vue';
import CommentForm from '../components/tickets/CommentForm.vue';

const route = useRoute();
const router = useRouter();
const store = useTicketsStore();
const auth = useAuthStore();
const toast = useToast();

const ticket = computed(() => store.current);
const loading = computed(() => store.loading);

const isManager = computed(() => auth.isManager);
const isAssignedAgent = computed(() => ticket.value?.assigned_agent_id === auth.user?.id);
const isCreator = computed(() => ticket.value?.creator_id === auth.user?.id);

const { statusActions, handleStatusChange, handleAction } = useTicketActions(ticket, {
    isManager,
    isAssignedAgent,
    isCreator,
});

onMounted(() => {
    store.fetchTicket(route.params.id);
    store.fetchComments(route.params.id);
});
</script>

<template>
    <div class="space-y-4">
        <!-- atras -->
        <Button icon="pi pi-arrow-left" text rounded label="Volver" @click="router.push({ name: 'tickets' })" class="mb-2" />

        <!-- cargando -->
        <template v-if="loading && !ticket">
            <div class="space-y-4">
                <Skeleton width="12rem" height="1.5rem" />
                <div class="grid gap-4 lg:grid-cols-3">
                    <div class="lg:col-span-2 space-y-4">
                        <Skeleton height="8rem" border-radius="12px" />
                        <Skeleton height="12rem" border-radius="12px" />
                    </div>
                    <Skeleton height="20rem" border-radius="12px" />
                </div>
            </div>
        </template>

        <!-- contenido -->
        <template v-else-if="ticket">
            <!-- header -->
            <div class="flex flex-wrap items-start gap-3">
                <span class="text-sm font-medium text-slate-400 dark:text-slate-500">#{{ ticket.id }}</span>
                <span :class="statusMeta(ticket.status).pill">
                    {{ statusMeta(ticket.status).label }}
                </span>
                <span :class="priorityMeta(ticket.priority).pill">
                    {{ priorityMeta(ticket.priority).label }}
                </span>
            </div>

            <h2 class="text-xl font-semibold text-slate-800 dark:text-slate-100">{{ ticket.subject }}</h2>

            <div class="grid gap-4 lg:grid-cols-3">
                <div class="space-y-4 lg:col-span-2">
                    <!-- descripcion -->
                    <div class="rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-slate-900">
                        <h3 class="mb-3 text-sm font-semibold text-slate-500 dark:text-slate-400">Descripción</h3>
                        <p class="whitespace-pre-wrap text-sm leading-relaxed text-slate-700 dark:text-slate-300">
                            {{ ticket.description }}
                        </p>
                    </div>

                    <!-- Comentarios -->
                    <div class="rounded-xl border border-slate-200 bg-white p-5 dark:border-slate-800 dark:bg-slate-900">
                        <h3 class="mb-4 text-sm font-semibold text-slate-500 dark:text-slate-400">
                            Comentarios ({{ store.comments.length }})
                        </h3>

                        <CommentList :comments="store.comments" />

                        <!-- Formulario nuevo comentario -->
                        <div class="mt-4 border-t border-slate-100 pt-4 dark:border-slate-800">
                            <CommentForm :ticket-id="ticket.id" />
                        </div>
                    </div>
                </div>

                <!-- Sidebar -->
                <div class="space-y-4">
                    <!-- Acciones de estado -->
                    <div
                        v-if="statusActions.length"
                        class="rounded-xl border border-slate-200 bg-white p-4 dark:border-slate-800 dark:bg-slate-900"
                    >
                        <h3 class="mb-3 text-sm font-semibold text-slate-500 dark:text-slate-400">Acciones</h3>
                        <div class="flex flex-col gap-2">
                            <Button
                                v-for="action in statusActions"
                                :key="action.label"
                                :label="action.label"
                                :icon="action.icon"
                                :severity="action.severity"
                                size="small"
                                @click="action.status ? handleStatusChange(action.status) : handleAction(action.action)"
                            />
                        </div>
                    </div>

                    <!-- Metadata -->
                    <div class="rounded-xl border border-slate-200 bg-white p-4 dark:border-slate-800 dark:bg-slate-900">
                        <h3 class="mb-3 text-sm font-semibold text-slate-500 dark:text-slate-400">Información</h3>
                        <dl class="space-y-3 text-sm">
                            <div>
                                <dt class="text-slate-400 dark:text-slate-500">Creado por</dt>
                                <dd class="font-medium text-slate-700 dark:text-slate-200">{{ ticket.creator?.name ?? '—' }}</dd>
                            </div>
                            <div>
                                <dt class="text-slate-400 dark:text-slate-500">Departamento</dt>
                                <dd class="font-medium text-slate-700 dark:text-slate-200">{{ ticket.department?.name ?? '—' }}</dd>
                            </div>
                            <div>
                                <dt class="text-slate-400 dark:text-slate-500">Categoría</dt>
                                <dd class="font-medium text-slate-700 dark:text-slate-200">{{ ticket.category?.name ?? '—' }}</dd>
                            </div>
                            <div>
                                <dt class="text-slate-400 dark:text-slate-500">Asignado a</dt>
                                <dd class="font-medium text-slate-700 dark:text-slate-200">
                                    {{ ticket.assigned_agent?.name ?? 'Sin asignar' }}
                                </dd>
                            </div>
                            <div>
                                <dt class="text-slate-400 dark:text-slate-500">Fecha de creación</dt>
                                <dd class="font-medium text-slate-700 dark:text-slate-200">{{ formatDate(ticket.created_at) }}</dd>
                            </div>
                            <div v-if="ticket.finished_at">
                                <dt class="text-slate-400 dark:text-slate-500">Fecha de resolución</dt>
                                <dd class="font-medium text-slate-700 dark:text-slate-200">{{ formatDate(ticket.finished_at) }}</dd>
                            </div>
                            <div v-if="ticket.confirmed_at">
                                <dt class="text-slate-400 dark:text-slate-500">Confirmado el</dt>
                                <dd class="font-medium text-slate-700 dark:text-slate-200">{{ formatDate(ticket.confirmed_at) }}</dd>
                            </div>
                            <div v-if="ticket.closed_at">
                                <dt class="text-slate-400 dark:text-slate-500">Cerrado el</dt>
                                <dd class="font-medium text-slate-700 dark:text-slate-200">{{ formatDate(ticket.closed_at) }}</dd>
                            </div>
                        </dl>
                    </div>
                </div>
            </div>
        </template>

        <!-- Error -->
        <div v-else class="py-16 text-center">
            <i class="pi pi-exclamation-triangle mb-3 text-3xl text-amber-400"></i>
            <p class="text-sm text-slate-600 dark:text-slate-300">{{ store.error ?? 'Ticket no encontrado.' }}</p>
            <Button label="Volver a tickets" icon="pi pi-arrow-left" class="mt-4" size="small" @click="router.push({ name: 'tickets' })" />
        </div>

        <ConfirmDialog />
    </div>
</template>
