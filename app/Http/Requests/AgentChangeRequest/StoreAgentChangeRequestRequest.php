<?php

namespace App\Http\Requests\AgentChangeRequest;

use Illuminate\Foundation\Http\FormRequest;

class StoreAgentChangeRequestRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    /**
     * @return array<string, mixed>
     */
    public function rules(): array
    {
        return [
            'requested_agent_id' => ['required', 'integer', 'exists:users,id'],
            'reason' => ['required', 'string', 'max:1000'],
        ];
    }
}
