<script setup>
import { computed, onMounted, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import TicketListPanel from '../components/tickets/TicketListPanel.vue';
import TicketDetailPanel from '../components/tickets/TicketDetailPanel.vue';
import { useTicketsStore } from '../stores/tickets';

const route = useRoute();
const router = useRouter();
const store = useTicketsStore();

const showDetail = computed(() => store.selectedId !== null);

onMounted(() => {
    if (route.query.selected) {
        store.selectTicket(Number(route.query.selected));
    }
});

watch(() => route.query.selected, (id) => {
    if (id) {
        store.selectTicket(Number(id));
    }
});

function handleSelect(ticket) {
    router.replace({ query: { selected: ticket.id } });
}

function handleClose() {
    store.clearSelection();
    router.replace({ query: {} });
}
</script>

<template>
    <div class="flex min-h-0 flex-1">
        <!-- Lista de tickets -->
        <div class="w-80 shrink-0">
            <TicketListPanel @select="handleSelect" />
        </div>

        <!-- Detalle del ticket -->
        <div
            v-if="showDetail"
            class="flex-1 border-l border-slate-200 dark:border-slate-800"
        >
            <TicketDetailPanel @close="handleClose" />
        </div>
    </div>
</template>
