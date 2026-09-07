<script setup>
import { onMounted, ref } from 'vue';
import DataTable from 'primevue/datatable';
import Column from 'primevue/column';
import Button from 'primevue/button';
import InputText from 'primevue/inputtext';
import Dialog from 'primevue/dialog';
import Skeleton from 'primevue/skeleton'; //animacion de carga
import Message from 'primevue/message';
import { useToast } from 'primevue/usetoast';
import { useDepartmentsStore } from '../stores/departments';
import { useCategoriesStore } from '../stores/categories';


//Stores que se utilizaran 
const deptStore = useDepartmentsStore(); 
const catStore = useCategoriesStore();
const toast = useToast();

// variables reactivas con sus valores iniciales
const activeTab = ref('departments');

const showDialog = ref(false);
const editingId = ref(null);
const editingType = ref(null);
const formName = ref('');
const saving = ref(false);

const currentStore = ref(null);


onMounted(() => { // Se ejecuta al montar el componente, fetchea los departamentos y categorias
    deptStore.fetchAll();
    catStore.fetchAll();
});

function getStore(type) { // funcion para obtener el store correspondiente segun el tipo (departments o categories)
    return type === 'departments' ? deptStore : catStore;
}

// Funciones para abrir el dialogo de crear o editar, cerrar el dialogo, guardar los cambios y confirmar la eliminacion

function openCreate(type) {
    editingType.value = type;
    currentStore.value = getStore(type);
    editingId.value = null;
    formName.value = '';
    currentStore.value.errors = {};
    currentStore.value.error = null;
    showDialog.value = true;
}

function openEdit(type, item) {
    editingType.value = type;
    currentStore.value = getStore(type);
    editingId.value = item.id;
    formName.value = item.name;
    currentStore.value.errors = {};
    currentStore.value.error = null;
    showDialog.value = true;
}

function closeDialog() {
    showDialog.value = false;
    editingId.value = null;
    editingType.value = null;
    formName.value = '';
    if (currentStore.value) {
        currentStore.value.errors = {};
        currentStore.value.error = null;
    }
}

async function save() { // guardar los cambios
    if (!formName.value.trim() || !currentStore.value) return;
    saving.value = true;
    let result;
    if (editingId.value) {
        result = await currentStore.value.update(editingId.value, formName.value.trim());
    } else {
        result = await currentStore.value.create(formName.value.trim());
    }
    saving.value = false;
    if (result) {
        toast.add({
            severity: 'success',
            summary: editingId.value ? 'Actualizado' : 'Creado',
            life: 2500,
        });
        closeDialog();
    }
}

async function confirmDelete(type, item) { // confirmar eliminacion
    const store = getStore(type);
    const label = type === 'departments' ? 'departamento' : 'categoría';
    if (!confirm(`¿Eliminar ${label} "${item.name}"?`)) return;
    const result = await store.remove(item.id);
    if (result) {
        toast.add({ severity: 'success', summary: 'Eliminado', life: 2500 });
    } else {
        toast.add({ severity: 'error', summary: 'Error', detail: store.error, life: 3000 });
    }
}

const dialogTitle = () => {
    const label = editingType.value === 'departments' ? 'departamento' : 'categoría';
    return editingId.value ? `Editar ${label}` : `Nuevo ${label}`;
};
</script>

<template>
    <div class="space-y-4">
        <!-- tabs de opciones -->
        <div class="flex gap-1 rounded-lg bg-slate-100 p-1 dark:bg-slate-800">
            <button
                class="flex-1 rounded-md px-4 py-2 text-sm font-medium transition-colors"
                :class="activeTab === 'departments'
                    ? 'bg-white text-slate-800 shadow-sm dark:bg-slate-700 dark:text-slate-100'
                    : 'text-slate-500 hover:text-slate-700 dark:text-slate-400 dark:hover:text-slate-200'"
                @click="activeTab = 'departments'"
            >
                Departamentos
            </button>
            <button
                class="flex-1 rounded-md px-4 py-2 text-sm font-medium transition-colors"
                :class="activeTab === 'categories'
                    ? 'bg-white text-slate-800 shadow-sm dark:bg-slate-700 dark:text-slate-100'
                    : 'text-slate-500 hover:text-slate-700 dark:text-slate-400 dark:hover:text-slate-200'"
                @click="activeTab = 'categories'"
            >
                Categorías
            </button>
        </div>

        <!-- deptos -->
        <template v-if="activeTab === 'departments'">
            <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                <div>
                    <h2 class="text-lg font-semibold text-slate-800 dark:text-slate-100">Departamentos</h2>
                    <p class="text-sm text-slate-500 dark:text-slate-400">
                        {{ deptStore.items.length }} departamento{{ deptStore.items.length !== 1 ? 's' : '' }}
                    </p>
                </div>
                <Button label="Nuevo departamento" icon="pi pi-plus" @click="openCreate('departments')" />
            </div>

            <div class="rounded-xl border border-slate-200 bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900">
                <div v-if="deptStore.loading" class="space-y-3 p-4"> <!-- Skeleton loading en lo que sale la informacion-->
                    <div v-for="i in 5" :key="i" class="flex items-center gap-4">
                        <Skeleton width="100%" height="1.5rem" class="flex-1" />
                        <Skeleton width="5rem" height="1.5rem" />
                    </div>
                </div>

                <div v-else-if="!deptStore.items.length" class="flex flex-col items-center justify-center py-16 text-center">
                    <div class="mb-4 flex h-16 w-16 items-center justify-center rounded-2xl bg-slate-100 dark:bg-slate-800">
                        <i class="pi pi-building text-2xl text-slate-400"></i>
                    </div>
                    <p class="text-sm font-medium text-slate-600 dark:text-slate-300">No hay departamentos</p>
                    <Button label="Crear departamento" icon="pi pi-plus" class="mt-4" size="small" @click="openCreate('departments')" />
                </div>

                <DataTable v-else :value="deptStore.items" stripedRows responsiveLayout="scroll" dataKey="id">
                    <Column field="id" header="#" class="w-16" />
                    <Column field="name" header="Nombre" />
                    <Column header="Acciones" class="w-32">
                        <template #body="{ data }">
                            <div class="flex gap-1">
                                <Button icon="pi pi-pencil" text rounded size="small" @click="openEdit('departments', data)" />
                                <Button icon="pi pi-trash" text rounded size="small" severity="danger" @click="confirmDelete('departments', data)" />
                            </div>
                        </template>
                    </Column>
                </DataTable>
            </div>
        </template>

        <!-- categorias -->
        <template v-if="activeTab === 'categories'">
            <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                <div>
                    <h2 class="text-lg font-semibold text-slate-800 dark:text-slate-100">Categorías</h2>
                    <p class="text-sm text-slate-500 dark:text-slate-400">
                        {{ catStore.items.length }} categorí{{ catStore.items.length !== 1 ? 'as' : 'a' }}
                    </p>
                </div>
                <Button label="Nueva categoría" icon="pi pi-plus" @click="openCreate('categories')" />
            </div>

            <div class="rounded-xl border border-slate-200 bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900">
                <div v-if="catStore.loading" class="space-y-3 p-4">
                    <div v-for="i in 5" :key="i" class="flex items-center gap-4">
                        <Skeleton width="100%" height="1.5rem" class="flex-1" />
                        <Skeleton width="5rem" height="1.5rem" />
                    </div>
                </div>

                <div v-else-if="!catStore.items.length" class="flex flex-col items-center justify-center py-16 text-center">
                    <div class="mb-4 flex h-16 w-16 items-center justify-center rounded-2xl bg-slate-100 dark:bg-slate-800">
                        <i class="pi pi-tags text-2xl text-slate-400"></i>
                    </div>
                    <p class="text-sm font-medium text-slate-600 dark:text-slate-300">No hay categorías</p>
                    <Button label="Crear categoría" icon="pi pi-plus" class="mt-4" size="small" @click="openCreate('categories')" />
                </div>

                <DataTable v-else :value="catStore.items" stripedRows responsiveLayout="scroll" dataKey="id">
                    <Column field="id" header="#" class="w-16" />
                    <Column field="name" header="Nombre" />
                    <Column header="Acciones" class="w-32">
                        <template #body="{ data }">
                            <div class="flex gap-1">
                                <Button icon="pi pi-pencil" text rounded size="small" @click="openEdit('categories', data)" />
                                <Button icon="pi pi-trash" text rounded size="small" severity="danger" @click="confirmDelete('categories', data)" />
                            </div>
                        </template>
                    </Column>
                </DataTable>
            </div>
        </template>

        <!-- crear o editar -->
        <Dialog
            :visible="showDialog"
            @update:visible="closeDialog"
            modal
            :header="dialogTitle()"
            :style="{ width: '24rem' }"
            :closable="!saving"
        >
            <div class="flex flex-col gap-4">
                <Message v-if="currentStore?.error" severity="error" :closable="false">
                    {{ currentStore.error }}
                </Message>
                <div class="flex flex-col gap-1.5">
                    <label for="item-name" class="text-sm font-medium text-slate-700 dark:text-slate-300">
                        Nombre <span class="text-red-500">*</span>
                    </label>
                    <InputText
                        id="item-name"
                        v-model="formName"
                        placeholder="Nombre"
                        :invalid="!!currentStore?.errors?.name"
                        autofocus
                        @keyup.enter="save"
                    />
                    <small v-if="currentStore?.errors?.name" class="text-red-500">{{ currentStore.errors.name[0] }}</small>
                </div>
            </div>
            <template #footer>
                <div class="flex justify-end gap-2">
                    <Button label="Cancelar" text :disabled="saving" @click="closeDialog" />
                    <Button :label="editingId ? 'Actualizar' : 'Crear'" :loading="saving" @click="save" />
                </div>
            </template>
        </Dialog>
    </div>
</template>
