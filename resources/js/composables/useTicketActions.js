import { computed } from 'vue';
import { useConfirm } from 'primevue/useconfirm';
import { useToast } from 'primevue/usetoast';
import { useTicketsStore } from '../stores/tickets';
import { statusMeta } from '../lib/labels';

export function useTicketActions(ticketRef, { isManager, isAssignedAgent, isCreator }) {
    const store = useTicketsStore();
    const confirm = useConfirm();
    const toast = useToast();

    const statusActions = computed(() => {
        if (!ticketRef.value) return [];
        const s = ticketRef.value.status;
        const actions = [];

        if (s === 'waiting' && (isManager.value || isAssignedAgent.value)) {
            actions.push({ label: 'Aceptar', icon: 'pi pi-check', status: 'in_progress', severity: 'info' });
        }
        if (s === 'in_progress' && (isManager.value || isAssignedAgent.value)) {
            actions.push({ label: 'Marcar terminado', icon: 'pi pi-check-circle', status: 'finished', severity: 'success' });
        }
        if (s === 'finished' && isCreator.value) {
            actions.push({ label: 'Confirmar resolución', icon: 'pi pi-verified', action: 'confirm', severity: 'success' });
        }
        if (s === 'finished' && isManager.value) {
            actions.push({ label: 'Reabrir', icon: 'pi pi-refresh', action: 'reopen', severity: 'warn' });
        }
        if (s === 'closed' && isManager.value) {
            actions.push({ label: 'Reabrir', icon: 'pi pi-refresh', action: 'reopen', severity: 'warn' });
        }
        return actions;
    });

    async function handleStatusChange(status) {
        const result = await store.changeStatus(ticketRef.value.id, status);
        if (result) {
            toast.add({ severity: 'success', summary: 'Estado actualizado', detail: `El ticket ahora está "${statusMeta(status).label}".`, life: 2500 });
        } else {
            toast.add({ severity: 'error', summary: 'Error', detail: store.error, life: 3000 });
        }
    }

    function handleAction(action) {
        if (action === 'confirm') {
            confirm.require({
                message: '¿Confirmas que la resolución del ticket es correcta?',
                header: 'Confirmar resolución',
                icon: 'pi pi-verified',
                acceptLabel: 'Sí, confirmar',
                rejectLabel: 'Cancelar',
                acceptClass: 'p-button-success',
                async accept() {
                    const result = await store.confirmResolved(ticketRef.value.id);
                    if (result) {
                        toast.add({ severity: 'success', summary: 'Resolución confirmada', life: 2500 });
                    } else {
                        toast.add({ severity: 'error', summary: 'Error', detail: store.error, life: 3000 });
                    }
                },
            });
        } else if (action === 'reopen') {
            confirm.require({
                message: '¿Deseas reabrir este ticket? Volverá a estar "En proceso".',
                header: 'Reabrir ticket',
                icon: 'pi pi-refresh',
                acceptLabel: 'Sí, reabrir',
                rejectLabel: 'Cancelar',
                acceptClass: 'p-button-warn',
                async accept() {
                    const result = await store.reopen(ticketRef.value.id);
                    if (result) {
                        toast.add({ severity: 'success', summary: 'Ticket reabierto', life: 2500 });
                    } else {
                        toast.add({ severity: 'error', summary: 'Error', detail: store.error, life: 3000 });
                    }
                },
            });
        }
    }

    return {
        statusActions,
        handleStatusChange,
        handleAction,
    };
}
