<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::table('ticket_history', function (Blueprint $table) {
            $table->text('old_value')->nullable()->change();
            $table->text('new_value')->nullable()->change();
        });
    }

    public function down(): void // regresa
    {
        Schema::table('ticket_history', function (Blueprint $table) {
            $table->string('old_value')->nullable()->change();
            $table->string('new_value')->nullable()->change();
        });
    }
};
