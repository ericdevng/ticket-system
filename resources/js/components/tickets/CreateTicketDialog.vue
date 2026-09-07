<script setup>
import { watch, ref } from 'vue';
import Dialog from 'primevue/dialog';
import InputText from 'primevue/inputtext';
import Textarea from 'primevue/textarea';
import Select from 'primevue/select';
import Button from 'primevue/button';
import { useTicketsStore } from '../../stores/tickets';
import { useCatalogsStore } from '../../stores/catalogs';

const props = defineProps({ visible: Boolean });
const emit = defineEmits(['update:visible', 'created']);

const tickets = useTicketsStore();
const catalogs = useCatalogsStore();

const form = ref({
    subject: '',
    description: '',
    department_id: null,
    category_id: null,
});

const loading = ref(false);

watch(() => props.visible, (v) => {
    if (v) {
        reset();
        catalogs.fetchDepartments();
        catalogs.fetchCategories();
    }
});

function reset() {
    form.value.subject = '';
    form.value.description = '';
    form.value.department_id = null;
    form.value.category_id = null;
    tickets.errors = {};
    tickets.error = null;
}

async function submit() {
    loading.value = true;
    const result = await tickets.createTicket(form.value);
    loading.value = false;
    if (result) {
        emit('created', result);
        emit('update:visible', false);
    }
}
</script>

<template>
    <Dialog
        :visible="visible"
        @update:visible="emit('update:visible', $event)"
        modal
        header="Crear ticket"
        :style="{ width: '32rem' }"
        class="ticket-dialog"
        :closable="!loading"
    >
        <form class="flex flex-col gap-4" @submit.prevent="submit">
            <div class="flex flex-col gap-1.5">
                <label for="subject" class="text-base font-medium text-slate-700 dark:text-slate-300">
                    Asunto <span class="text-red-500">*</span>
                </label>
                <InputText id="subject" v-model="form.subject" placeholder="Describe brevemente el problema" :invalid="!!tickets.errors.subject" />
                <small v-if="tickets.errors.subject" class="text-red-500">{{ tickets.errors.subject[0] }}</small>
            </div>

            <div class="flex flex-col gap-1.5">
                <label for="description" class="text-base font-medium text-slate-700 dark:text-slate-300">
                    Descripción <span class="text-red-500">*</span>
                </label>
                <Textarea id="description" v-model="form.description" rows="4" placeholder="Detalla el problema con la mayor información posible" :invalid="!!tickets.errors.description" />
                <small v-if="tickets.errors.description" class="text-red-500">{{ tickets.errors.description[0] }}</small>
            </div>

            <div class="grid grid-cols-2 gap-4">
                <div class="flex flex-col gap-1.5">
                    <label for="department" class="text-base font-medium text-slate-700 dark:text-slate-300">
                        Departamento <span class="text-red-500">*</span>
                    </label>
                    <Select
                        id="department"
                        v-model="form.department_id"
                        :options="catalogs.departments"
                        optionLabel="name"
                        optionValue="id"
                        placeholder="Seleccionar"
                        :invalid="!!tickets.errors.department_id"
                    />
                    <small v-if="tickets.errors.department_id" class="text-red-500">{{ tickets.errors.department_id[0] }}</small>
                </div>

                <div class="flex flex-col gap-1.5">
                    <label for="category" class="text-base font-medium text-slate-700 dark:text-slate-300">
                        Categoría <span class="text-red-500">*</span>
                    </label>
                    <Select
                        id="category"
                        v-model="form.category_id"
                        :options="catalogs.categories"
                        optionLabel="name"
                        optionValue="id"
                        placeholder="Seleccionar"
                        :invalid="!!tickets.errors.category_id"
                    />
                    <small v-if="tickets.errors.category_id" class="text-red-500">{{ tickets.errors.category_id[0] }}</small>
                </div>
            </div>
        </form>

        <template #footer>
            <div class="flex justify-end gap-2">
                <Button label="Cancelar" text :disabled="loading" @click="emit('update:visible', false)" />
                <Button label="Crear ticket" icon="pi pi-check" :loading="loading" @click="submit" />
            </div>
        </template>
    </Dialog>
</template>
