<script setup>
import { computed, ref, watch, onMounted } from 'vue';
import Button from 'primevue/button';
import Textarea from 'primevue/textarea';
import Avatar from 'primevue/avatar';
import Select from 'primevue/select';
import Menu from 'primevue/menu';
import ConfirmDialog from 'primevue/confirmdialog';
import { useToast } from 'primevue/usetoast';
import { useTicketsStore } from '../../stores/tickets';
import { useAuthStore } from '../../stores/auth';
import { useCatalogsStore } from '../../stores/catalogs';
import { formatDate } from '../../composables/useDates';
import { statusMeta, priorityMeta, PRIORITY } from '../../lib/labels';
import { useTicketActions } from '../../composables/useTicketActions';
import TicketHistoryPanel from './TicketHistoryPanel.vue';
import CommentList from './CommentList.vue';
import CommentForm from './CommentForm.vue';

const store = useTicketsStore();
const auth = useAuthStore();
const catalogs = useCatalogsStore();
const toast = useToast();

const emit = defineEmits(['close']);

const ticket = computed(() => store.selectedTicket);
const loading = computed(() => store.loading);

const assigning = ref(false);
const requestingChange = ref(false);
const updatingPriority = ref(false);
const selectedAgentId = ref(null);
const selectedTargetAgentId = ref(null);
const selectedPriority = ref(null);
const changeReason = ref('');
const actionsMenu = ref();

const isManager = computed(() => auth.isManager);
const isAssignedAgent = computed(() => ticket.value?.assigned_agent_id === auth.user?.id);
const isCreator = computed(() => ticket.value?.creator_id === auth.user?.id);

const { statusActions, handleStatusChange, handleAction } = useTicketActions(ticket, {
    isManager,
    isAssignedAgent,
    isCreator,
});

const canReassign = computed(() => {
    if (!ticket.value) return false;
    const s = ticket.value.status;
    return isManager.value && s !== 'finished' && s !== 'closed';
});

const canRequestChange = computed(() => {
    if (!ticket.value) return false;
    const s = ticket.value.status;
    return isAssignedAgent.value && s !== 'finished' && s !== 'closed';
});

const canUpdatePriority = computed(() => {
    if (!ticket.value) return false;
    return isManager.value;
});

const priorityOptions = [
    { label: 'Sin asignar', value: null },
    ...Object.entries(PRIORITY).map(([key, meta]) => ({ label: meta.label, value: Number(key) })),
];

const agentOptions = computed(() => {
    return catalogs.agents
        .filter((a) => a.id !== ticket.value?.assigned_agent_id)
        .map((a) => ({ label: a.name, value: a.id }));
});

const menuItems = computed(() => {
    return statusActions.value.map((action) => ({
        label: action.label,
        icon: action.icon,
        command: () => {
            if (action.status) {
                handleStatusChange(action.status);
            } else {
                handleAction(action.action);
            }
        },
    }));
});

function toggleActionsMenu(event) {
    actionsMenu.value.toggle(event);
}

onMounted(() => {
    catalogs.fetchAgents();
});

watch(() => ticket.value?.id, (id) => {
    if (id) {
        store.fetchComments(id);
        store.fetchHistory(id);
        selectedAgentId.value = null;
        selectedTargetAgentId.value = null;
        selectedPriority.value = ticket.value?.priority ?? null;
    }
}, { immediate: true });

async function handleAssign() {
    if (!selectedAgentId.value) return;
    assigning.value = true;
    const result = await store.assign(ticket.value.id, selectedAgentId.value);
    assigning.value = false;
    if (result) {
        selectedAgentId.value = null;
        toast.add({ severity: 'success', summary: 'Agente asignado', life: 2500 });
    } else {
        toast.add({ severity: 'error', summary: 'Error', detail: store.error, life: 3000 });
    }
}

async function handleRequestChange() {
    if (!selectedTargetAgentId.value || !changeReason.value.trim()) return;
    requestingChange.value = true;
    const result = await store.requestAgentChange(ticket.value.id, selectedTargetAgentId.value, changeReason.value.trim());
    requestingChange.value = false;
    if (result) {
        selectedTargetAgentId.value = null;
        changeReason.value = '';
        toast.add({ severity: 'success', summary: 'Solicitud enviada', detail: 'El gerente revisará tu solicitud.', life: 3000 });
    } else {
        toast.add({ severity: 'error', summary: 'Error', detail: store.error, life: 3000 });
    }
}

async function handleUpdatePriority() {
    updatingPriority.value = true;
    const result = await store.updateTicket(ticket.value.id, { priority: selectedPriority.value });
    updatingPriority.value = false;
    if (result) {
        toast.add({ severity: 'success', summary: 'Prioridad actualizada', life: 2500 });
    } else {
        toast.add({ severity: 'error', summary: 'Error', detail: store.error, life: 3000 });
    }
}
</script>

<template>
    <div class="flex h-full flex-col bg-white dark:bg-slate-900">
        <!-- Empty state -->
        <div v-if="!ticket" class="flex flex-1 flex-col items-center justify-center text-center">
            <div class="mb-3 flex h-12 w-12 items-center justify-center rounded-xl bg-slate-100 dark:bg-slate-800">
                <i class="pi pi-inbox text-xl text-slate-400"></i>
            </div>
            <p class="text-base font-medium text-slate-600 dark:text-slate-300">Selecciona un ticket</p>
            <p class="mt-1 text-sm text-slate-400 dark:text-slate-500">Haz clic en un ticket de la lista para ver los detalles</p>
        </div>

        <!-- Loading -->
        <template v-else-if="loading && !ticket">
            <div class="p-4 space-y-4">
                <Skeleton width="12rem" height="1.5rem" />
                <Skeleton height="6rem" border-radius="12px" />
                <Skeleton height="10rem" border-radius="12px" />
            </div>
        </template>

        <!-- Content -->
        <template v-else>
            <!-- Header -->
            <div class="flex items-center gap-2 border-b border-slate-200 p-4 dark:border-slate-800">
                <div class="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-slate-100 text-xs font-bold text-slate-600 dark:bg-slate-800 dark:text-slate-400">
                    #{{ ticket.id }}
                </div>
                <div class="min-w-0 flex-1">
                    <div class="flex items-center gap-2">
                        <span :class="statusMeta(ticket.status).pill" class="text-xs">
                            {{ statusMeta(ticket.status).label }}
                        </span>
                        <span :class="priorityMeta(ticket.priority).pill" class="text-xs">
                            {{ priorityMeta(ticket.priority).label }}
                        </span>
                    </div>
                </div>
                <Button
                    v-if="statusActions.length"
                    label="Acciones"
                    icon="pi pi-angle-down"
                    iconPos="right"
                    severity="secondary"
                    size="small"
                    @click="toggleActionsMenu"
                    aria-haspopup="true"
                    aria-controls="actions-menu"
                />
                <Menu ref="actionsMenu" :model="menuItems" :popup="true" id="actions-menu" />
                <Button icon="pi pi-times" text rounded size="small" @click="emit('close')" />
            </div>

            <!-- Título -->
            <div class="border-b border-slate-200 px-4 py-3 dark:border-slate-800">
                <h2 class="text-lg font-semibold text-slate-800 dark:text-slate-100">{{ ticket.subject }}</h2>
                <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">
                    {{ ticket.department?.name ?? '—' }} · {{ ticket.category?.name ?? '—' }}
                </p>
            </div>

            <!-- Contenido principal: Dos columnas -->
            <div class="flex min-h-0 flex-1 overflow-hidden">
                <!-- Columna izquierda: Contenido del ticket -->
                <div class="flex min-w-0 flex-1 flex-col overflow-y-auto">
                    <!-- Descripción -->
                    <div class="border-b border-slate-200 p-4 dark:border-slate-800">
                        <h3 class="mb-2 text-sm font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400">Descripción</h3>
                        <p class="whitespace-pre-wrap text-base leading-relaxed text-slate-700 dark:text-slate-300">
                            {{ ticket.description }}
                        </p>
                    </div>

                    <!-- Comentarios -->
                    <div class="p-4">
                        <h3 class="mb-3 text-sm font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400">
                            Comentarios ({{ store.comments.length }})
                        </h3>

                        <CommentList :comments="store.comments" />

                        <!-- Formulario nuevo comentario -->
                        <div class="mt-3">
                            <CommentForm :ticket-id="ticket.id" />
                        </div>
                    </div>

                    <!-- Historial -->
                    <div class="border-t border-slate-200 dark:border-slate-800">
                        <TicketHistoryPanel />
                    </div>
                </div>

                <!-- Columna derecha: Metadatos y Prioridad -->
                <div class="w-72 shrink-0 overflow-y-auto border-l border-slate-200 dark:border-slate-800">
                    <div class="p-4">
                        <h3 class="mb-4 text-sm font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400">
                            Metadatos y Prioridad
                        </h3>

                        <!-- Información -->
                        <div class="mb-5">
                            <h4 class="mb-2 text-xs font-semibold uppercase tracking-wider text-slate-400 dark:text-slate-500">Información</h4>
                            <dl class="space-y-2 text-sm">
                                <div class="flex justify-between">
                                    <dt class="text-slate-500 dark:text-slate-400">Creado por</dt>
                                    <dd class="font-medium text-slate-700 dark:text-slate-200">{{ ticket.creator?.name ?? '—' }}</dd>
                                </div>
                                <div class="flex justify-between">
                                    <dt class="text-slate-500 dark:text-slate-400">Asignado a</dt>
                                    <dd class="font-medium text-slate-700 dark:text-slate-200">
                                        {{ ticket.assigned_agent?.name ?? 'Sin asignar' }}
                                    </dd>
                                </div>
                                <div class="flex justify-between">
                                    <dt class="text-slate-500 dark:text-slate-400">Fecha creación</dt>
                                    <dd class="font-medium text-slate-700 dark:text-slate-200">{{ formatDate(ticket.created_at) }}</dd>
                                </div>
                                <div v-if="ticket.finished_at" class="flex justify-between">
                                    <dt class="text-slate-500 dark:text-slate-400">Resolución estimada</dt>
                                    <dd class="font-medium text-slate-700 dark:text-slate-200">{{ formatDate(ticket.finished_at) }}</dd>
                                </div>
                            </dl>
                        </div>

                        <!-- Prioridad (Gerente) -->
                        <div v-if="canUpdatePriority" class="mb-5">
                            <h4 class="mb-2 text-xs font-semibold uppercase tracking-wider text-slate-400 dark:text-slate-500">Prioridad</h4>
                            <div class="flex flex-col gap-2">
                                <Select
                                    v-model="selectedPriority"
                                    :options="priorityOptions"
                                    optionLabel="label"
                                    optionValue="value"
                                    placeholder="Seleccionar prioridad"
                                    class="w-full"
                                    size="small"
                                />
                                <Button
                                    label="Guardar"
                                    icon="pi pi-check"
                                    size="small"
                                    :loading="updatingPriority"
                                    @click="handleUpdatePriority"
                                />
                            </div>
                        </div>

                        <!-- Reasignar agente (Gerente) -->
                        <div v-if="canReassign" class="mb-5">
                            <h4 class="mb-2 text-xs font-semibold uppercase tracking-wider text-slate-400 dark:text-slate-500">Reasignar agente</h4>
                            <div class="flex flex-col gap-2">
                                <Select
                                    v-model="selectedAgentId"
                                    :options="agentOptions"
                                    optionLabel="label"
                                    optionValue="value"
                                    placeholder="Seleccionar agente"
                                    class="w-full"
                                    size="small"
                                />
                                <Button
                                    label="Asignar"
                                    icon="pi pi-check"
                                    size="small"
                                    :loading="assigning"
                                    :disabled="!selectedAgentId"
                                    @click="handleAssign"
                                />
                            </div>
                        </div>

                        <!-- Solicitar cambio de agente (Agente asignado) -->
                        <div v-if="canRequestChange">
                            <h4 class="mb-2 text-xs font-semibold uppercase tracking-wider text-slate-400 dark:text-slate-500">Solicitar cambio de agente</h4>
                            <div class="flex flex-col gap-2">
                                <Select
                                    v-model="selectedTargetAgentId"
                                    :options="agentOptions"
                                    optionLabel="label"
                                    optionValue="value"
                                    placeholder="Seleccionar agente destino"
                                    class="w-full"
                                    size="small"
                                />
                                <Textarea
                                    v-model="changeReason"
                                    rows="2"
                                    placeholder="Motivo del cambio *"
                                    class="w-full"
                                />
                                <div class="flex justify-end">
                                    <Button
                                        label="Solicitar"
                                        icon="pi pi-send"
                                        size="small"
                                        :loading="requestingChange"
                                        :disabled="!selectedTargetAgentId || !changeReason.trim()"
                                        @click="handleRequestChange"
                                    />
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </template>

        <ConfirmDialog />
    </div>
</template>
