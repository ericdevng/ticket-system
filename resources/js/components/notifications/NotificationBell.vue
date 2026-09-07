<script setup>
import { ref, computed, onMounted } from 'vue';
import Button from 'primevue/button';
import Popover from 'primevue/popover';
import { useNotificationsStore } from '../../stores/notifications';
import { useAuthStore } from '../../stores/auth';
import NotificationList from './NotificationList.vue';

const store = useNotificationsStore();
const auth = useAuthStore();
const popover = ref();

const hasUnread = computed(() => store.hasUnread);
const unreadCount = computed(() => store.unreadCount);

function toggle(event) {
    popover.value.toggle(event);
}

onMounted(() => {
    if (auth.token) {
        store.fetchUnreadCount();
    }
});
</script>

<template>
    <div class="relative">
        <Button
            icon="pi pi-bell"
            text
            rounded
            size="small"
            :class="{ 'text-primary-500': hasUnread }"
            @click="toggle"
            aria-label="Notificaciones"
        />
        <span
            v-if="hasUnread"
            class="absolute -right-0.5 -top-0.5 flex h-4 w-4 items-center justify-center rounded-full bg-red-500 text-[9px] font-bold text-white"
        >
            {{ unreadCount > 9 ? '9+' : unreadCount }}
        </span>
    </div>

    <Popover ref="popover" class="w-80">
        <NotificationList @close="popover.hide()" />
    </Popover>
</template>
