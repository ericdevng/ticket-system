<?php

declare(strict_types=1);

namespace App\Services;

use App\Models\Category;
use Illuminate\Database\Eloquent\Model;

final class CategoryService extends CatalogService
{
    protected function modelClass(): string
    {
        return Category::class;
    }

    protected function label(): string
    {
        return 'categoría';
    }

    protected function dependentRelation(Model $model): string
    {
        return 'tickets';
    }
}
