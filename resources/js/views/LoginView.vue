


<script setup>

/*Primero script luego template*/


//importaciones de vue/primevue
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import Button from 'primevue/button';
import InputText from 'primevue/inputtext';
import Password from 'primevue/password';
import { useToast } from 'primevue/usetoast';
import { useDarkMode } from '../composables/useDarkMode'; // composables/reutilizables
import { useAuthStore } from '../stores/auth';

const { isDark, init, toggle } = useDarkMode();
const auth = useAuthStore();
const router = useRouter();
const toast = useToast();

onMounted(init); // Inicializa el modo oscuro al montar el componente

const email = ref('');
const password = ref('');

async function handleLogin() { // funcion asincrona para el login
    const ok = await auth.login(email.value, password.value);

    if (ok) {
        //toast de alerts para mostrar el mensaje de bienvenida y redirigir al dashboard o para negar el acceso
        toast.add({ severity: 'success', summary: 'Bienvenido', detail: auth.user?.name ?? 'Sesión iniciada', life: 3000 });
        router.push({ name: 'dashboard' });
    } else {
        toast.add({ severity: 'error', summary: 'Error', detail: auth.error, life: 4000 }); // 
    }
}
</script>


<template>
    <div class="flex min-h-screen items-center justify-center bg-slate-50 px-4 dark:bg-slate-950">
        <div class="w-full max-w-sm">
            <!-- Header -->
            <div class="mb-8 text-center">
                <h1 class="text-2xl font-semibold text-slate-900 dark:text-slate-100">TicketFlow</h1>
                <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">Inicia sesión para continuar</p>
            </div>

            <!-- Formulario -->
            <form class="space-y-4" @submit.prevent="handleLogin">
                <div class="space-y-1.5">
                    <label for="email" class="text-sm font-medium text-slate-700 dark:text-slate-200">Correo electrónico</label>
                    <InputText
                        id="email"
                        v-model="email"
                        type="email"
                        placeholder="tu@empresa.com"
                        class="w-full"
                        :class="{ 'p-invalid': auth.errors.email }"
                    />
                    <p v-if="auth.errors.email" class="text-xs text-red-500">{{ auth.errors.email[0] }}</p>
                </div>

                <div class="space-y-1.5">
                    <label for="password" class="text-sm font-medium text-slate-700 dark:text-slate-200">Contraseña</label>
                    <Password
                        id="password"
                        v-model="password"
                        :feedback="false"
                        toggleMask
                        placeholder="••••••••"
                        class="w-full"
                        :class="{ 'p-invalid': auth.errors.password }"
                    />
                    <p v-if="auth.errors.password" class="text-xs text-red-500">{{ auth.errors.password[0] }}</p>
                </div>

                <Button
                    type="submit"
                    :label="auth.loading ? 'Entrando...' : 'Entrar'"
                    :icon="auth.loading ? 'pi pi-spin pi-spinner' : 'pi pi-arrow-right'"
                    iconPos="right"
                    class="w-full"
                    :disabled="auth.loading"
                />
            </form>

            <!-- Dark mode toggle -->
            <div class="mt-6 flex justify-center">
                <Button
                    :icon="isDark ? 'pi pi-sun' : 'pi pi-moon'"
                    text
                    rounded
                    size="small"
                    :aria-label="isDark ? 'Tema claro' : 'Tema oscuro'"
                    @click="toggle()"
                />
            </div>
        </div>
    </div>
</template>
