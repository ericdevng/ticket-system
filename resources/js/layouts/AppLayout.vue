<script setup>
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import Button from 'primevue/button';
import Avatar from 'primevue/avatar';
import Menu from 'primevue/menu';
import Skeleton from 'primevue/skeleton';
import { useToast } from 'primevue/usetoast';
import { useDarkMode } from '../composables/useDarkMode';
import { initials } from '../composables/useDates';
import { useAuthStore } from '../stores/auth';
import { useTicketsStore } from '../stores/tickets';
import { useDashboardStore } from '../stores/dashboard';
import { useNotificationsStore } from '../stores/notifications';
import { roleMeta } from '../lib/labels';
import CreateTicketDialog from '../components/tickets/CreateTicketDialog.vue';
import NotificationBell from '../components/notifications/NotificationBell.vue';

const ticketsStore = useTicketsStore();
const notificationsStore = useNotificationsStore();

const route = useRoute();
const router = useRouter();
const { isDark, init, toggle } = useDarkMode();
const auth = useAuthStore();
const dashboard = useDashboardStore();
const toast = useToast();
const userMenu = ref();

onMounted(() => {
    init();
    if (auth.token) {
        notificationsStore.startListening(auth.token);
    }
});

const mobileOpen = ref(false);

const userInitials = computed(() => initials(auth.user?.name));
const userRole = computed(() => roleMeta(auth.user?.role ?? 'employee'));

const menuItems = ref([
    { label: 'Cerrar sesión', icon: 'pi pi-sign-out', command: handleLogout },
]);

const navItems = [
    { key: 'tickets', label: 'Tickets', to: '/tickets', icon: 'pi pi-inbox' },
    { key: 'dashboard', label: 'Dashboard', to: '/dashboard', icon: 'pi pi-chart-bar' },
];

const adminItems = computed(() => {
    if (!auth.isManager) return [];
    return [
        { key: 'users', label: 'Usuarios', icon: 'pi pi-users', to: '/users' },
    ];
});

function toggleMenu(event) {
    userMenu.value.toggle(event);
}

async function handleLogout() {
    notificationsStore.stopListening();
    await auth.logout();
    toast.add({ severity: 'info', summary: 'Sesión cerrada', detail: 'Has cerrado sesión correctamente.', life: 2000 });
    router.push({ name: 'login' });
}

function handleTicketCreated(ticket) {
    ticketsStore.showCreateDialog = false;
    ticketsStore.selectTicket(ticket.id);
    router.push({ name: 'tickets', query: { selected: ticket.id } });
}
</script>

<template>
    <div class="flex h-screen overflow-hidden bg-slate-50 text-slate-700 dark:bg-slate-950 dark:text-slate-200">
        <!-- Overlay: solo movil -->
        <div
            v-if="mobileOpen"
            class="fixed inset-0 z-30 bg-slate-900/50 backdrop-blur-sm lg:hidden"
            @click="mobileOpen = false"
        />

        <!-- Sidebar izquierdo -->
        <aside
            class="fixed inset-y-0 left-0 z-40 flex w-64 flex-col border-r border-slate-200 bg-white transition-all duration-200 lg:static dark:border-slate-800 dark:bg-slate-900"
            :class="[mobileOpen ? 'translate-x-0' : '-translate-x-full', 'lg:translate-x-0']"
        >
            <!-- Marca -->
            <div class="flex h-16 shrink-0 items-center gap-3 border-b border-slate-200 px-4 dark:border-slate-800">
                <div class="min-w-0 leading-tight">
                    <p class="truncate text-base font-semibold text-slate-800 dark:text-slate-100">TicketFlow</p>
                    <p class="truncate text-xs text-slate-400">Soporte interno</p>
                </div>
            </div>

            <!-- Botón Nuevo ticket -->
            <div class="px-3 pt-4 pb-2">
                <Button
                    label="Nuevo ticket"
                    icon="pi pi-plus"
                    class="w-full"
                    @click="ticketsStore.showCreateDialog = true"
                />
            </div>

            <!-- Navegacion -->
            <nav class="flex-1 space-y-1 overflow-y-auto px-3 py-2">
                <RouterLink
                    v-for="item in navItems"
                    :key="item.key"
                    :to="item.to"
                    class="flex items-center gap-3 rounded-lg px-3 py-2 text-base font-medium transition-colors"
                    :class="[
                        route.path === item.to
                            ? 'bg-primary-50 text-primary-700 dark:bg-primary-500/15 dark:text-primary-300'
                            : 'text-slate-500 hover:bg-slate-100 hover:text-slate-800 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-100',
                    ]"
                    @click="mobileOpen = false"
                >
                    <i class="pi text-lg" :class="item.icon"></i>
                    <span class="min-w-0 flex-1 truncate">{{ item.label }}</span>
                </RouterLink>

                <template v-if="auth.isManager">
                    <p class="px-3 pb-1 pt-5 text-xs font-semibold uppercase tracking-wider text-slate-400 dark:text-slate-500">
                        Administración
                    </p>

                    <RouterLink
                        to="/departments"
                        class="flex items-center gap-3 rounded-lg px-3 py-2 text-base font-medium text-slate-500 transition-colors hover:bg-slate-100 hover:text-slate-800 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-100"
                        @click="mobileOpen = false"
                    >
                        <i class="pi pi-building text-lg"></i>
                        <span class="min-w-0 flex-1 truncate">Administrar</span>
                    </RouterLink>

                    <RouterLink
                        v-for="item in adminItems"
                        :key="item.key"
                        :to="item.to"
                        class="flex items-center gap-3 rounded-lg px-3 py-2 text-base font-medium text-slate-500 transition-colors hover:bg-slate-100 hover:text-slate-800 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-100"
                        @click="mobileOpen = false"
                    >
                        <i class="pi text-lg" :class="item.icon"></i>
                        <span class="min-w-0 flex-1 truncate">{{ item.label }}</span>
                        <span
                            v-if="item.soon"
                            class="rounded-full bg-amber-50 px-1.5 py-0.5 text-xs font-semibold text-amber-600 dark:bg-amber-400/10 dark:text-amber-400"
                    >Pronto</span>
                </RouterLink>
                </template>
            </nav>

            <!-- Métricas rápidas -->
            <div class="shrink-0 border-t border-slate-200 px-4 py-3 dark:border-slate-800">
                <template v-if="dashboard.loading">
                    <div class="space-y-2">
                        <Skeleton width="100%" height="1rem" />
                        <Skeleton width="80%" height="0.75rem" />
                    </div>
                </template>
                <template v-else-if="dashboard.kpis">
                    <div class="grid grid-cols-2 gap-2">
                        <div v-for="kpi in dashboard.kpis.slice(0, 4)" :key="kpi.key" class="text-center">
                            <p class="text-xl font-bold text-slate-800 dark:text-slate-100">{{ kpi.value }}</p>
                            <p class="text-xs text-slate-500 dark:text-slate-400">{{ kpi.label }}</p>
                        </div>
                    </div>
                </template>
            </div>

            <!-- Usuario -->
            <div class="shrink-0 border-t border-slate-200 px-4 py-3 dark:border-slate-800">
                <div class="flex items-center gap-2.5">
                    <Avatar :label="userInitials" shape="circle" class="text-sm" />
                    <div class="min-w-0 flex-1">
                        <p class="truncate text-base font-medium text-slate-700 dark:text-slate-200">{{ auth.user?.name ?? 'Sin sesión' }}</p>
                        <p class="truncate text-xs text-slate-400">{{ userRole.label }}</p>
                    </div>
                    <Button
                        icon="pi pi-ellipsis-v"
                        text
                        rounded
                        size="small"
                        aria-label="Menú de usuario"
                        @click="toggleMenu"
                    />
                    <Menu ref="userMenu" :model="menuItems" :popup="true" />
                </div>
            </div>
        </aside>

        <!-- Contenido principal -->
        <div class="flex min-w-0 flex-1 flex-col">
            <!-- Topbar -->
            <header class="flex h-16 shrink-0 items-center gap-2 border-b border-slate-200 bg-white/80 px-4 backdrop-blur dark:border-slate-800 dark:bg-slate-900/80">
                <Button
                    icon="pi pi-bars"
                    text
                    rounded
                    aria-label="Abrir menú"
                    @click="mobileOpen = true"
                    class="lg:hidden"
                />

                <h1 class="min-w-0 flex-1 truncate text-xl font-semibold text-slate-800 dark:text-slate-100">
                    {{ route.meta.title ?? 'Tickets' }}
                </h1>

                <div class="flex items-center gap-1">
                    <NotificationBell />
                    <Button
                        :icon="isDark ? 'pi pi-sun' : 'pi pi-moon'"
                        text
                        rounded
                        :aria-label="isDark ? 'Cambiar a tema claro' : 'Cambiar a tema oscuro'"
                        @click="toggle()"
                    />
                </div>
            </header>

            <!-- Router view -->
            <router-view />
        </div>
    </div>

    <!-- Create Ticket Dialog - siempre disponible -->
    <CreateTicketDialog
        v-model:visible="ticketsStore.showCreateDialog"
        @created="handleTicketCreated"
    />
</template>
