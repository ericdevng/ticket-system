<?php

use Illuminate\Support\Facades\Route;

Route::view('/', 'app');
Route::get('/{path}', fn () => view('app'))->where('path', '.*');
