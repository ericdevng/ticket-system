<?php

declare(strict_types=1);

namespace App\Services;

use App\Exceptions\BusinessRuleException;
use App\Models\User;
use Illuminate\Database\Eloquent\Model;

abstract class CatalogService
{
    abstract protected function modelClass(): string;

    abstract protected function label(): string;

    abstract protected function dependentRelation(Model $model): string;

    public function index()
    {
        return $this->modelClass()::query()->orderBy('name')->get();
    }

    public function store(User $actor, string $name): Model
    {
        $this->assertCanModify($actor);

        return $this->modelClass()::create(['name' => $name]);
    }

    public function show(int $id): Model
    {
        return $this->modelClass()::findOrFail($id);
    }

    public function update(User $actor, Model $model, string $name): Model
    {
        $this->assertCanModify($actor);

        $model->name = $name;
        $model->save();

        return $model;
    }

    public function destroy(User $actor, Model $model): void
    {
        $this->assertCanModify($actor);

        $relation = $this->dependentRelation($model);

        if ($model->{$relation}()->exists()) {
            throw new BusinessRuleException(
                "El {$this->label()} tiene registros asociados y no puede eliminarse.",
                422,
            );
        }

        $model->delete();
    }

    private function assertCanModify(User $actor): void
    {
        if (! $actor->isManager()) {
            throw new BusinessRuleException(
                "Solo el gerente puede gestionar {$this->label()}s.",
                403,
            );
        }
    }
}
