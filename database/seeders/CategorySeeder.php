<?php

namespace Database\Seeders;

use App\Models\Category;
use Illuminate\Database\Seeder;

class CategorySeeder extends Seeder
{
    /**
     * Seed the application's ticket categories.
     */
    public function run(): void
    {
        $categories = [
            'Hardware',
            'Software',
            'Redes y Conectividad',
            'Cuentas y Accesos',
            'Otro',
        ];

        foreach ($categories as $name) {
            Category::firstOrCreate(['name' => $name]);
        }
    }
}
