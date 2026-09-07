<script setup>
import Avatar from 'primevue/avatar';
import { initials, relativeTime } from '../../composables/useDates';

const { comments } = defineProps({
    comments: {
        type: Array,
        required: true,
    },
});
</script>

<template>
    <div v-if="comments.length" class="space-y-3">
        <div
            v-for="comment in comments"
            :key="comment.id"
            class="flex gap-2"
        >
            <Avatar
                :label="initials(comment.user?.name)"
                shape="circle"
                class="mt-0.5 shrink-0 text-xs"
                size="small"
            />
            <div class="min-w-0 flex-1">
                <div class="flex items-center gap-2">
                    <span class="text-sm font-medium text-slate-700 dark:text-slate-200">
                        {{ comment.user?.name ?? 'Usuario' }}
                    </span>
                    <span class="text-xs text-slate-400 dark:text-slate-500">
                        {{ relativeTime(comment.created_at) }}
                    </span>
                </div>
                <p class="mt-0.5 whitespace-pre-wrap text-sm text-slate-600 dark:text-slate-300">
                    {{ comment.content }}
                </p>
            </div>
        </div>
    </div>

    <div v-else class="py-4 text-center text-sm text-slate-400 dark:text-slate-500">
        No hay comentarios aún.
    </div>
</template>
