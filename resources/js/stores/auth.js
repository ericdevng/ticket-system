import { defineStore } from 'pinia'; // importamos los stores de pinia
import api from '../lib/api'; // importamos la instancia de axios para hacer peticiones http

export const useAuthStore = defineStore('auth', {
    state: () => ({ //states por defecto
        user: null,
        token: null,
        loading: false,
        error: null,
        errors: {},
    }),


    /* ?. es un optional chaining o encadenamiento opcional, si un usuario no tiene un rol asignado, evita errores graves o excepciones que hacen que la app se detenga*/
    getters: {
        isAuthenticated: (state) => !!state.token,  //getter especifico con el cambio del state solicitado // la doble negacion se convierte en booleano, solo estamos diciendo si hay o no token
        isManager: (state) => state.user?.role === 'manager', //
        isAgent: (state) => state.user?.role === 'agent',
        isEmployee: (state) => state.user?.role === 'employee',
    },

    actions: {
        async login(email, password) { // promise asincrona para login
            this.loading = true; // pasamos true
            this.error = null; // sin errores
            this.errors = {}; // si hay errores los guardamos aqui como objeto

            try {
                const { data } = await api.post('/auth/login', { email, password }); // aqui se espera la respuesta de la api, si es correcta se guarda en data
                const { user, token } = data.data; // destructuring para obtener user y token de data.data
                this.user = user;
                this.token = token;
                localStorage.setItem('token', token);
                localStorage.setItem('user', JSON.stringify(user));
                return true;
            } catch (err) { //error
                if (err.response?.status === 422) {
                    this.errors = err.response.data.errors ?? {};
                    this.error = err.response.data.message ?? 'Error de validación.';
                } else {
                    this.error = err.response?.data?.message ?? 'Error al conectar con el servidor.'; //no se cae, solo lanza error
                }
                return false;
            } finally {
                this.loading = false;
            }
        },

        async register(payload) { // procesamiento de registro, payload es un objeto con los datos del usuario
            this.loading = true;
            this.error = null;
            this.errors = {};
            try {
                const { data } = await api.post('/auth/register', payload);
                const { user, token } = data.data;
                this.user = user;
                this.token = token;
                localStorage.setItem('token', token);
                localStorage.setItem('user', JSON.stringify(user));
                return true;
            } catch (err) {
                if (err.response?.status === 422) {
                    this.errors = err.response.data.errors ?? {};
                    this.error = err.response.data.message ?? 'Error de validación.';
                } else {
                    this.error = err.response?.data?.message ?? 'Error al conectar con el servidor.';
                }
                return false;
            } finally {
                this.loading = false;
            }
        },

        async logout() { // logout asincrono
            try {
                await api.post('/auth/logout');
            } catch {
                // Ignorar errores de red
            }
            this.user = null;
            this.token = null;
            localStorage.removeItem('token');
            localStorage.removeItem('user');
        },

        async fetchUser() { // funcion para obtener el usuario logueado, si no hay token no hace nada
            if (!this.token) return;
            try {
                const { data } = await api.get('/auth/me');
                this.user = data.data;
                localStorage.setItem('user', JSON.stringify(data.data));
            } catch {
                this.user = null;
                this.token = null;
                localStorage.removeItem('token');
                localStorage.removeItem('user');
            }
        },

        initialize() { // funcion para inicializar el store, se ejecuta al cargar la app
            const token = localStorage.getItem('token');
            const user = localStorage.getItem('user');
            if (token) {
                this.token = token;
                if (user) {
                    this.user = JSON.parse(user);
                }
            }
        },
    },
});
