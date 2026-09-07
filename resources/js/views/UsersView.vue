<script setup>
import { onMounted, ref, watch } from 'vue';
import DataTable from 'primevue/datatable';
import Column from 'primevue/column';
import Button from 'primevue/button';
import InputText from 'primevue/inputtext';
import Select from 'primevue/select';
import Dialog from 'primevue/dialog';
import Skeleton from 'primevue/skeleton';
import Message from 'primevue/message';
import IconField from 'primevue/iconfield';
import InputIcon from 'primevue/inputicon';
import { useToast } from 'primevue/usetoast';
import { useUsersStore } from '../stores/users';
import { useCatalogsStore } from '../stores/catalogs';
import { roleMeta, ROLE } from '../lib/labels';

const store = useUsersStore();
const catalogs = useCatalogsStore();
const toast = useToast();

const showDialog = ref(false);
const editingId = ref(null);
const saving = ref(false);

const form = ref({
    name: '',
    email: '',
    password: '',
    role: null,
    department_id: null,
});

const roleOptions = Object.entries(ROLE).map(([key, meta]) => ({ label: meta.label, value: key }));

const statusOptions = [
    { label: 'Todos', value: null },
    ...Object.entries(ROLE).map(([key, meta]) => ({ label: meta.label, value: key })),
];

onMounted(() => {
    store.fetchAll();
    catalogs.fetchDepartments();
});

watch(() => store.filters, () => {
    store.fetchAll();
}, { deep: true });

function onSearch(event) {
    store.setFilter('search', event.target.value);
}

function openCreate() {
    editingId.value = null;
    form.value = { name: '', email: '', password: '', role: null, department_id: null };
    store.errors = {};
    store.error = null;
    showDialog.value = true;
}

function openEdit(user) {
    editingId.value = user.id;
    form.value = {
        name: user.name,
        email: user.email,
        password: '',
        role: user.role,
        department_id: user.department_id,
    };
    store.errors = {};
    store.error = null;
    showDialog.value = true;
}

function closeDialog() {
    showDialog.value = false;
    editingId.value = null;
    form.value = { name: '', email: '', password: '', role: null, department_id: null };
    store.errors = {};
    store.error = null;
}

async function save() {
    saving.value = true;
    let result;
    if (editingId.value) {
        const payload = { ...form.value };
        if (!payload.password) delete payload.password;
        result = await store.update(editingId.value, payload);
    } else {
        result = await store.create(form.value);
    }
    saving.value = false;
    if (result) {
        toast.add({
            severity: 'success',
            summary: editingId.value ? 'Usuario actualizado' : 'Usuario creado',
            life: 2500,
        });
        closeDialog();
        if (!editingId.value) store.fetchAll();
    }
}

async function confirmDelete(user) {
    if (!confirm(`¿Eliminar usuario "${user.name}"?`)) return;
    const result = await store.remove(user.id);
    if (result) {
        toast.add({ severity: 'success', summary: 'Usuario eliminado', life: 2500 });
    } else {
        toast.add({ severity: 'error', summary: 'Error', detail: store.error, life: 3000 });
    }
}


</script>

<template>
    <div class="space-y-4">
        <!-- Header -->
        <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
            <div>
                <h2 class="text-lg font-semibold text-slate-800 dark:text-slate-100">Usuarios</h2>
                <p class="text-sm text-slate-500 dark:text-slate-400">
                    {{ store.total }} usuario{{ store.total !== 1 ? 's' : '' }}
                </p>
            </div>
            <Button label="Nuevo usuario" icon="pi pi-plus" @click="openCreate" />
        </div>

        <!-- Filtros -->
        <div class="flex flex-wrap items-center gap-3">
            <IconField>
                <InputIcon class="pi pi-search" />
                <InputText
                    :model-value="store.filters.search"
                    placeholder="Buscar nombre o email..."
                    class="w-64"
                    @input="onSearch"
                />
            </IconField>

            <Select
                :model-value="store.filters.role"
                :options="statusOptions"
                optionLabel="label"
                optionValue="value"
                placeholder="Rol"
                class="w-40"
                @update:model-value="store.setFilter('role', $event)"
            />

            <Select
                :model-value="store.filters.department_id"
                :options="catalogs.departments"
                optionLabel="name"
                optionValue="id"
                placeholder="Departamento"
                class="w-44"
                @update:model-value="store.setFilter('department_id', $event)"
            />

            <Button
                v-if="store.filters.role || store.filters.department_id || store.filters.search"
                icon="pi pi-filter-slash"
                text
                rounded
                label="Limpiar"
                @click="store.resetFilters()"
            />
        </div>

        <!-- Tabla -->
        <div class="rounded-xl border border-slate-200 bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900">
            <!-- Loading skeleton -->
            <div v-if="store.loading && !store.items.length" class="space-y-3 p-4">
                <div v-for="i in 5" :key="i" class="flex items-center gap-4">
                    <Skeleton width="3rem" height="1.5rem" />
                    <Skeleton width="100%" height="1.5rem" class="flex-1" />
                    <Skeleton width="5rem" height="1.5rem" />
                </div>
            </div>

            <!-- Empty state -->
            <div
                v-else-if="!store.items.length && !store.loading"
                class="flex flex-col items-center justify-center py-16 text-center"
            >
                <div class="mb-4 flex h-16 w-16 items-center justify-center rounded-2xl bg-slate-100 dark:bg-slate-800">
                    <i class="pi pi-users text-2xl text-slate-400"></i>
                </div>
                <p class="text-sm font-medium text-slate-600 dark:text-slate-300">
                    {{ store.filters.search || store.filters.role ? 'No se encontraron usuarios' : 'No hay usuarios' }}
                </p>
                <p class="mt-1 text-xs text-slate-400 dark:text-slate-500">
                    {{ store.filters.search || store.filters.role ? 'Prueba ajustando los filtros' : 'Crea el primer usuario para comenzar' }}
                </p>
                <Button
                    v-if="!store.filters.search && !store.filters.role"
                    label="Crear usuario"
                    icon="pi pi-plus"
                    class="mt-4"
                    size="small"
                    @click="openCreate"
                />
            </div>

            <!-- DataTable -->
            <DataTable
                v-else
                :value="store.items"
                :rows="store.filters.per_page"
                :loading="store.loading"
                stripedRows
                responsiveLayout="scroll"
                dataKey="id"
            >
                <template #empty>
                    <div class="py-8 text-center text-sm text-slate-500">No se encontraron usuarios.</div>
                </template>

                <Column field="id" header="#" class="w-16" />

                <Column field="name" header="Nombre" :sortable="true">
                    <template #body="{ data }">
                        <div>
                            <div class="font-medium text-slate-800 dark:text-slate-200">{{ data.name }}</div>
                            <div class="text-xs text-slate-400 dark:text-slate-500">{{ data.email }}</div>
                        </div>
                    </template>
                </Column>

                <Column field="role" header="Rol" :sortable="true" class="w-32">
                    <template #body="{ data }">
                        <span :class="roleMeta(data.role).pill" class="inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-medium">
                            {{ roleMeta(data.role).label }}
                        </span>
                    </template>
                </Column>

                <Column field="department_id" header="Departamento" class="w-40">
                    <template #body="{ data }">
                        <span class="text-sm text-slate-600 dark:text-slate-400">
                            {{ data.department?.name ?? '—' }}
                        </span>
                    </template>
                </Column>

                <Column header="Acciones" class="w-32">
                    <template #body="{ data }">
                        <div class="flex gap-1">
                            <Button
                                icon="pi pi-pencil"
                                text
                                rounded
                                size="small"
                                aria-label="Editar"
                                @click="openEdit(data)"
                            />
                            <Button
                                icon="pi pi-trash"
                                text
                                rounded
                                size="small"
                                severity="danger"
                                aria-label="Eliminar"
                                @click="confirmDelete(data)"
                            />
                        </div>
                    </template>
                </Column>
            </DataTable>

            <!-- Paginación -->
            <div
                v-if="store.meta && store.meta.total > store.filters.per_page"
                class="flex items-center justify-between border-t border-slate-200 px-4 py-3 dark:border-slate-800"
            >
                <p class="text-xs text-slate-500 dark:text-slate-400">
                    Mostrando {{ (store.currentPage - 1) * store.filters.per_page + 1 }}
                    –{{ Math.min(store.currentPage * store.filters.per_page, store.total) }}
                    de {{ store.total }}
                </p>
                <div class="flex items-center gap-1">
                    <Button
                        icon="pi pi-chevron-left"
                        text
                        rounded
                        size="small"
                        :disabled="store.currentPage <= 1"
                        @click="store.setPage(store.currentPage - 1)"
                    />
                    <template v-for="page in store.totalPages" :key="page">
                        <Button
                            v-if="page === 1 || page === store.totalPages || (page >= store.currentPage - 1 && page <= store.currentPage + 1)"
                            :label="String(page)"
                            :text="page !== store.currentPage"
                            :outlined="page === store.currentPage"
                            rounded
                            size="small"
                            @click="store.setPage(page)"
                        />
                        <span
                            v-else-if="page === store.currentPage - 2 || page === store.currentPage + 2"
                            class="px-1 text-slate-400"
                        >…</span>
                    </template>
                    <Button
                        icon="pi pi-chevron-right"
                        text
                        rounded
                        size="small"
                        :disabled="store.currentPage >= store.totalPages"
                        @click="store.setPage(store.currentPage + 1)"
                    />
                </div>
            </div>
        </div>

        <!-- Dialog crear/editar -->
        <Dialog
            :visible="showDialog"
            @update:visible="closeDialog"
            modal
            :header="editingId ? 'Editar usuario' : 'Nuevo usuario'"
            :style="{ width: '28rem' }"
            :closable="!saving"
        >
            <form class="flex flex-col gap-4" @submit.prevent="save">
                <Message v-if="store.error" severity="error" :closable="false">
                    {{ store.error }}
                </Message>

                <div class="flex flex-col gap-1.5">
                    <label for="user-name" class="text-sm font-medium text-slate-700 dark:text-slate-300">
                        Nombre <span class="text-red-500">*</span>
                    </label>
                    <InputText id="user-name" v-model="form.name" placeholder="Nombre completo" :invalid="!!store.errors.name" />
                    <small v-if="store.errors.name" class="text-red-500">{{ store.errors.name[0] }}</small>
                </div>

                <div class="flex flex-col gap-1.5">
                    <label for="user-email" class="text-sm font-medium text-slate-700 dark:text-slate-300">
                        Email <span class="text-red-500">*</span>
                    </label>
                    <InputText id="user-email" v-model="form.email" type="email" placeholder="correo@ejemplo.com" :invalid="!!store.errors.email" />
                    <small v-if="store.errors.email" class="text-red-500">{{ store.errors.email[0] }}</small>
                </div>

                <div class="flex flex-col gap-1.5">
                    <label for="user-password" class="text-sm font-medium text-slate-700 dark:text-slate-300">
                        {{ editingId ? 'Nueva contraseña (dejar vacío para no cambiar)' : 'Contraseña' }} <span v-if="!editingId" class="text-red-500">*</span>
                    </label>
                    <InputText id="user-password" v-model="form.password" type="password" placeholder="Mínimo 8 caracteres" :invalid="!!store.errors.password" />
                    <small v-if="store.errors.password" class="text-red-500">{{ store.errors.password[0] }}</small>
                </div>

                <div class="grid grid-cols-2 gap-4">
                    <div class="flex flex-col gap-1.5">
                        <label for="user-role" class="text-sm font-medium text-slate-700 dark:text-slate-300">
                            Rol <span class="text-red-500">*</span>
                        </label>
                        <Select
                            id="user-role"
                            v-model="form.role"
                            :options="roleOptions"
                            optionLabel="label"
                            optionValue="value"
                            placeholder="Seleccionar"
                            :invalid="!!store.errors.role"
                        />
                        <small v-if="store.errors.role" class="text-red-500">{{ store.errors.role[0] }}</small>
                    </div>

                    <div class="flex flex-col gap-1.5">
                        <label for="user-dept" class="text-sm font-medium text-slate-700 dark:text-slate-300">
                            Departamento <span class="text-red-500">*</span>
                        </label>
                        <Select
                            id="user-dept"
                            v-model="form.department_id"
                            :options="catalogs.departments"
                            optionLabel="name"
                            optionValue="id"
                            placeholder="Seleccionar"
                            :invalid="!!store.errors.department_id"
                        />
                        <small v-if="store.errors.department_id" class="text-red-500">{{ store.errors.department_id[0] }}</small>
                    </div>
                </div>
            </form>

            <template #footer>
                <div class="flex justify-end gap-2">
                    <Button label="Cancelar" text :disabled="saving" @click="closeDialog" />
                    <Button :label="editingId ? 'Actualizar' : 'Crear'" :loading="saving" @click="save" />
                </div>
            </template>
        </Dialog>
    </div>
</template>
