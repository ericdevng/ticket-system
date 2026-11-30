#!/bin/sh
set -e

# El volumen de storage puede montarse con permisos de root
chown -R www-data:www-data storage bootstrap/cache 2>/dev/null || true

# Enlace simbólico public/storage -> storage/app/public
php artisan storage:link --force >/dev/null 2>&1 || true

# Optimizaciones solo en producción
if [ "$APP_ENV" = "production" ]; then
    php artisan config:cache
    php artisan route:cache
    php artisan view:cache
fi

exec "$@"