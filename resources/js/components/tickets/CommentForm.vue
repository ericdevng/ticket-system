<script setup>
import { ref } from 'vue';
import Textarea from 'primevue/textarea';
import Button from 'primevue/button';
import { useToast } from 'primevue/usetoast';
import { useTicketsStore } from '../../stores/tickets';

const props = defineProps({
    ticketId: {
        type: Number,
        required: true,
    },
});

const emit = defineEmits(['commented']);

const store = useTicketsStore();
const toast = useToast();

const commentText = ref('');
const submitting = ref(false);

async function submitComment() {
    if (!commentText.value.trim()) return;
    submitting.value = true;
    const result = await store.addComment(props.ticketId, commentText.value.trim());
    submitting.value = false;
    if (result) {
        commentText.value = '';
        toast.add({ severity: 'success', summary: 'Comentario enviado', life: 2000 });
        emit('commented');
    }
}
</script>

<template>
    <div>
        <Textarea
            v-model="commentText"
            rows="2"
            placeholder="Escribe un comentario..."
            class="w-full"
        />
        <div class="mt-2 flex justify-end">
            <Button
                label="Enviar"
                icon="pi pi-send"
                size="small"
                :loading="submitting"
                :disabled="!commentText.trim()"
                @click="submitComment"
            />
        </div>
    </div>
</template>
