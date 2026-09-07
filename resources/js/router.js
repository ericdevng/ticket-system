import { createRouter, createWebHistory } from 'vue-router';// importamos las propiedades para crear rutas
import { useAuthStore } from './stores/auth'; // importamos auth


// importacion de todas las vistas por dirigir, lazy loading, para que no se carguen todas las vistas al inicio, sino cuando se necesiten
const AppLayout = () => import('./layouts/AppLayout.vue');
const LoginView = () => import('./views/LoginView.vue');
const DashboardView = () => import('./views/DashboardView.vue');
const TicketsView = () => import('./views/TicketsView.vue');
const DepartmentsView = () => import('./views/DepartmentsView.vue');
const UsersView = () => import('./views/UsersView.vue');

const router = createRouter({ // aqui es donde se crea el router
    history: createWebHistory(), //parte de la estructura para hacer urls limpias sin simbolos
    routes: [
        {
            path: '/login',
            name: 'login',
            component: LoginView,
            meta: { title: 'Iniciar sesión', guestOnly: true }, // meta son valores que uno puede definir para guardar valores especificos y utilizarlos
        },
        {   //ruta anidada, para que todas las rutas hijas tengan el mismo layout
            path: '/',
            component: AppLayout,
            meta: { requiresAuth: true },
            children: [
                {
                    path: '',
                    redirect: '/tickets',
                },
                {
                    path: 'tickets',
                    name: 'tickets',
                    component: TicketsView,
                    meta: { title: 'Tickets' },
                },
                {
                    path: 'dashboard',
                    name: 'dashboard',
                    component: DashboardView,
                    meta: { title: 'Dashboard' },
                },
                {
                    path: 'departments',
                    name: 'departments',
                    component: DepartmentsView,
                    meta: { title: 'Gestión', requiresManager: true },
                },
                {
                    path: 'users',
                    name: 'users',
                    component: UsersView,
                    meta: { title: 'Usuarios', requiresManager: true },
                },
            ],
        },
        {
            path: '/:pathMatch(.*)*', // catch-all route para 404 Not Found
            redirect: '/',
        },
    ],
});


//middleware

router.beforeEach(async (to) => { 
    const auth = useAuthStore();

    if (to.meta.requiresAuth && !auth.isAuthenticated) { // 
        return { name: 'login' };
    }

    if (to.meta.guestOnly && auth.isAuthenticated) { //isAuthenticated viene de stores/auth.js, la comparacion es con los getters de pinia
        return { name: 'tickets' };
    }

    if (to.meta.requiresManager && !auth.isManager) { //booleano isManager
        return { name: 'tickets' };
    }
});

export default router; // exportamos el router para que pueda ser usado en app.js
