/** Metadatos visuales de estados, prioridades y roles.
 *  Una sola fuente de verdad: todo el sistema usa estos colores/etiquetas,
 *  asi un estado jamas cambia de apariencia segun la pantalla.
 */

const pillBase = 'inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-medium ring-1 ring-inset';

export const STATUS = {
    waiting: {
        label: 'En espera',
        pill: `${pillBase} bg-amber-50 text-amber-700 ring-amber-600/20 dark:bg-amber-400/10 dark:text-amber-300 dark:ring-amber-400/25`,
        dot: 'bg-amber-500',
        hex: '#f59e0b',
    },
    in_progress: {
        label: 'En proceso',
        pill: `${pillBase} bg-sky-50 text-sky-700 ring-sky-600/20 dark:bg-sky-400/10 dark:text-sky-300 dark:ring-sky-400/25`,
        dot: 'bg-sky-500',
        hex: '#0ea5e9',
    },
    finished: {
        label: 'Terminado',
        pill: `${pillBase} bg-emerald-50 text-emerald-700 ring-emerald-600/20 dark:bg-emerald-400/10 dark:text-emerald-300 dark:ring-emerald-400/25`,
        dot: 'bg-emerald-500',
        hex: '#10b981',
    },
    closed: {
        label: 'Cerrado',
        pill: `${pillBase} bg-slate-100 text-slate-600 ring-slate-500/20 dark:bg-slate-400/10 dark:text-slate-300 dark:ring-slate-400/25`,
        dot: 'bg-slate-400',
        hex: '#94a3b8',
    },
};

export const PRIORITY = {
    1: { label: 'Baja', severity: 'low',
        pill: `${pillBase} bg-slate-100 text-slate-600 ring-slate-500/20 dark:bg-slate-400/10 dark:text-slate-300 dark:ring-slate-400/25`,
    },
    2: { label: 'Media', severity: 'medium',
        pill: `${pillBase} bg-sky-50 text-sky-700 ring-sky-600/20 dark:bg-sky-400/10 dark:text-sky-300 dark:ring-sky-400/25`,
    },
    3: { label: 'Alta', severity: 'high',
        pill: `${pillBase} bg-amber-50 text-amber-700 ring-amber-600/20 dark:bg-amber-400/10 dark:text-amber-300 dark:ring-amber-400/25`,
    },
    4: { label: 'Crítica', severity: 'critical',
        pill: `${pillBase} bg-red-50 text-red-700 ring-red-600/20 dark:bg-red-400/10 dark:text-red-300 dark:ring-red-400/25`,
    },
};

export const ROLE = {
    employee: { label: 'Empleado',
        pill: `${pillBase} bg-slate-100 text-slate-600 ring-slate-500/20 dark:bg-slate-400/10 dark:text-slate-300 dark:ring-slate-400/25`,
    },
    agent: { label: 'Agente',
        pill: `${pillBase} bg-sky-50 text-sky-700 ring-sky-600/20 dark:bg-sky-400/10 dark:text-sky-300 dark:ring-sky-400/25`,
    },
    manager: { label: 'Gerente',
        pill: `${pillBase} bg-indigo-50 text-indigo-700 ring-indigo-600/20 dark:bg-indigo-400/10 dark:text-indigo-300 dark:ring-indigo-400/25`,
    },
};

export function statusMeta(key) {
    return STATUS[key] ?? STATUS.waiting;
}

export function priorityMeta(key) {
    return PRIORITY[key] ?? PRIORITY[1];
}

export function roleMeta(key) {
    return ROLE[key] ?? ROLE.employee;
}