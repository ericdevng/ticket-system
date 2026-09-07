import { ref } from 'vue';

const isDark = ref(false);

export function useDarkMode() {
    function init() {
        const saved = localStorage.getItem('theme');
        isDark.value = saved === 'dark' || (!saved && window.matchMedia('(prefers-color-scheme: dark)').matches);
        apply();
    }

    function toggle() {
        isDark.value = !isDark.value;
        localStorage.setItem('theme', isDark.value ? 'dark' : 'light');
        apply();
    }

    function apply() {
        document.documentElement.classList.toggle('app-dark', isDark.value);
    }

    return { isDark, init, toggle };
}