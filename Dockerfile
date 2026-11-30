# syntax=docker/dockerfile:1

# compilacion de assets con vite

FROM node:22-alpine as assets

WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci

COPY vite.config.js ./
COPY resources ./resources
COPY public ./public
RUN npm run build

# php con apache

FROM php:8.2-apache

# librerias y extensiones de php para laravel y postgresql

RUN apt-get update && apt-get install -y --no-install-recommends \
        git unzip \
        libpq-dev \
        libzip-dev \
        libpng-dev libjpeg62-turbo-dev libfreetype6-dev \
        libicu-dev libonig-dev \
    && docker-php-ext-configure gd --with-freetype --with-jpeg \
    && docker-php-ext-install -j"$(nproc)" \
        pdo_pgsql pgsql gd zip intl mbstring bcmath opcache \
    && apt-get purge -y --auto-remove \
    && rm -rf /var/lib/apt/lists/*


# composer

COPY --from=composer:2 /usr/bin/composer /usr/bin/composer

# apache documentroot public y .htaccess de laravel

ENV APACHE_DOCUMENT_ROOT=/var/www/html/public
RUN sed -ri -e 's!/var/www/html!${APACHE_DOCUMENT_ROOT}!g' /etc/apache2/sites-available/*.conf \
    && sed -ri -e 's!/var/www/!${APACHE_DOCUMENT_ROOT}!g' /etc/apache2/apache2.conf /etc/apache2/conf-available/*.conf \
    && sed -ri 's/AllowOverride None/AllowOverride All/' /etc/apache2/apache2.conf \
    && a2enmod rewrite headers

WORKDIR /var/www/html

# codigo de la app menos lo que esta en dockerignore

COPY . .

# dependencias de php para produccion

RUN composer install --no-dev --no-interaction --prefer-dist --optimize-autoloader

# assets compilados con vite
COPY --from=assets /app/public/build ./public/build

# arranque y permisos de escritura para apache

COPY docker/entrypoint.sh /usr/local/bin/entrypoint.sh
RUN chmod +x /usr/local/bin/entrypoint.sh \
    && chown -R www-data:www-data storage bootstrap/cache

EXPOSE 80

ENTRYPOINT ["entrypoint.sh"]
CMD ["apache2-foreground"]