
/* Aqui se inicializa la aplicación Vue*/

import './bootstrap';


//Aqui se importan los componentes de PrimeVue
import { createApp } from 'vue';
import { createPinia } from 'pinia';
import PrimeVue from 'primevue/config';
import ToastService from 'primevue/toastservice'; // mensajes de notificacion
import ConfirmationService from 'primevue/confirmationservice'; // configuracion de notificaciones y servicios


// Aqui se importan los componentes de la aplicacion: logica y rutas
import App from './App.vue';
import router from './router';
import { appPreset } from './config/primevue';
import { useAuthStore } from './stores/auth';

const app = createApp(App); // instancia de vue
const pinia = createPinia(); // instancvia del pinia

app.use(pinia); // propia de vue, usamos los componentes
app.use(router);
app.use(PrimeVue, { // propia de primevue es el theme de la app
    ripple: true,
    theme: {
        preset: appPreset,
        options: {
            darkModeSelector: '.app-dark',
            cssLayer: {
                name: 'primevue',
                order: 'theme, base, primevue, utilities',
            },
        },
    },
});
app.use(ToastService); 
app.use(ConfirmationService); 

const auth = useAuthStore(); // la parte de autenticacion de la app, se inicializa para que este disponible en toda la app
auth.initialize(); // auth con token en toda la app

app.mount('#app'); // empieza
