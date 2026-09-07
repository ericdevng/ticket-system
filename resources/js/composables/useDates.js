/**
 * Formatea fechas consistentes en toda la app
 * @param {string} dateStr - Fecha ISO
 * @param {object} options - Opciones de formato
 * @returns {string} Fecha formateada
 */
export function formatDate(dateStr, options = {}) {
    if (!dateStr) return '—';
    const d = new Date(dateStr);
    const defaults = {
        day: '2-digit',
        month: options.includeTime ? 'long' : 'short',
        year: 'numeric',
    };
    if (options.includeTime) {
        defaults.hour = '2-digit';
        defaults.minute = '2-digit';
    }
    return d.toLocaleDateString('es-ES', { ...defaults, ...options });
}

export function relativeTime(dateStr) {
    if (!dateStr) return '';
    const now = new Date();
    const past = new Date(dateStr);
    const diff = Math.floor((now - past) / 1000);

    if (diff < 0) return 'ahora mismo';
    if (diff < 20) return 'hace un momento';
    if (diff < 60) return `hace ${diff} segundos`;
    if (diff < 120) return 'hace un minuto';
    if (diff < 3600) return `hace ${Math.floor(diff / 60)} minutos`;
    if (diff < 90000) return `hace ${Math.floor(diff / 3600)} horas`;
    if (diff < 172800) return 'ayer';
    if (diff < 86400 * 30) return `hace ${Math.floor(diff / 86400)} días`;
    if (diff < 86400 * 365) return `hace ${Math.floor(diff / 86400 / 30)} meses`;
    return `hace ${Math.floor(diff / 86400 / 365)} años`;
}

export function initials(name) {
    if (!name) return '??';
    return name
        .split(' ')
        .map((n) => n[0])
        .join('')
        .slice(0, 2)
        .toUpperCase();
}

/**
 * Debounce para inputs de búsqueda
 * Evita tormentas de peticiones al escribir rápido
 */
export function useDebouncedFn(fn, delay = 400) {
    let timeoutId;
    return (...args) => {
        clearTimeout(timeoutId);
        timeoutId = setTimeout(() => fn(...args), delay);
    };
}
