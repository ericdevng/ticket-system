<script setup>
import { computed, onMounted } from 'vue';
import Button from 'primevue/button';
import Avatar from 'primevue/avatar';
import { useNotificationsStore } from '../../stores/notifications';
import { relativeTime } from '../../composables/useDates';
import { useRouter } from 'vue-router';

const store = useNotificationsStore();
const router = useRouter();

const emit = defineEmits(['close']);

const notifications = computed(() => store.recent);
const hasUnread = computed(() => store.hasUnread);

const typeIcons = {
    ticket_created: 'pi pi-plus-circle',
    ticket_assigned: 'pi pi-user-plus',
    ticket_status_changed: 'pi pi-arrow-right-arrow-left',
    comment_added: 'pi pi-comment',
};

const typeColors = {
    ticket_created: 'text-blue-500',
    ticket_assigned: 'text-purple-500',
    ticket_status_changed: 'text-yellow-500',
    comment_added: 'text-green-500',
};

function handleNotificationClick(notification) {
    if (!notification.read_at) {
        store.markAsRead(notification.id);
    }
    if (notification.data?.ticket_id) {
        router.push({ name: 'tickets', query: { selected: notification.data.ticket_id } });
    }
    emit('close');
}

function handleMarkAllAsRead() {
    store.markAllAsRead();
}

onMounted(() => {
    store.fetchNotifications();
});
</script>

<template>
    <div class="flex flex-col">
        <!-- Header -->
        <div class="flex items-center justify-between border-b border-slate-200 px-4 py-3 dark:border-slate-700">
            <h3 class="text-sm font-semibold text-slate-800 dark:text-slate-100">Notificaciones</h3>
            <Button
                v-if="hasUnread"
                label="Marcar todas"
                text
                size="small"
                @click="handleMarkAllAsRead"
            />
        </div>

        <!-- Lista -->
        <div class="max-h-80 overflow-y-auto">
            <div v-if="store.loading && !notifications.length" class="p-4 text-center text-sm text-slate-400">
                Cargando...
            </div>

            <div v-else-if="!notifications.length" class="p-6 text-center text-sm text-slate-400">
                No hay notificaciones
            </div>

            <div v-else>
                <button
                    v-for="notification in notifications"
                    :key="notification.id"
                    class="flex w-full items-start gap-3 border-b border-slate-100 px-4 py-3 text-left transition-colors hover:bg-slate-50 dark:border-slate-800 dark:hover:bg-slate-800/50"
                    :class="{ 'bg-primary-50/50 dark:bg-primary-500/5': !notification.read_at }"
                    @click="handleNotificationClick(notification)"
                >
                    <div
                        class="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-slate-100 dark:bg-slate-800"
                    >
                        <i
                            class="pi text-sm"
                            :class="[typeIcons[notification.data?.type] || 'pi pi-bell', typeColors[notification.data?.type] || 'text-slate-400']"
                        ></i>
                    </div>
                    <div class="min-w-0 flex-1">
                        <p class="text-sm text-slate-700 dark:text-slate-200">
                            {{ notification.data?.message || notification.data?.subject || 'Notificación' }}
                        </p>
                        <p class="mt-0.5 text-xs text-slate-400 dark:text-slate-500">
                            {{ relativeTime(notification.created_at) }}
                        </p>
                    </div>
                    <div
                        v-if="!notification.read_at"
                        class="mt-2 h-2 w-2 shrink-0 rounded-full bg-primary-500"
                    ></div>
                </button>
            </div>
        </div>
    </div>
</template>
