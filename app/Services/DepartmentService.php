<?php

declare(strict_types=1);

namespace App\Services;

use App\Models\Department;
use Illuminate\Database\Eloquent\Model;

final class DepartmentService extends CatalogService
{
    protected function modelClass(): string
    {
        return Department::class;
    }

    protected function label(): string
    {
        return 'departamento';
    }

    protected function dependentRelation(Model $model): string
    {
        return 'users';
    }
}
