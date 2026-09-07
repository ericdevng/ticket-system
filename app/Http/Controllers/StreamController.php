<?php

namespace App\Http\Controllers;

use Illuminate\Http\Request;
use Illuminate\Support\Facades\Redis;
use Symfony\Component\HttpFoundation\StreamedResponse;

class StreamController extends Controller
{
    public function __invoke(Request $request): StreamedResponse { // evento de notificaciones en tiempo real SSE
        $user = $request->user(); // Obtener el usuario autenticado
        $channel = "user.{$user->id}"; // Definir el canal de Redis para el usuario

        $response = new StreamedResponse(function () use ($channel, $user) { // callback para manejar la conexión SSE usando el canal declarado de redis y el usuario autenticado
            $redis = Redis::connection()->client(); // Obtener la conexión de Redis
            $pubsub = $redis->pubSub(); // Crear un objeto PubSub para suscribirse a los mensajes del canal

            $pubsub->subscribe($channel); // le decimos que se suscriba al canal de Redis para recibir mensajes en tiempo real

            echo "event: connected\ndata: " . json_encode(['user_id' => $user->id]) . "\n\n"; // Enviar un evento de conexión al cliente con el id del usuario
            ob_flush(); // parte de la función para enviar los datos al cliente sin esperar a que se complete la respuesta
            flush(); 

            $lastHeartbeat = time(); // inicializa el tiempo de actualizacion para enviar el evento cada 30s y que las notificaciones se actualicen

            while (true) { // mientras la conexión esté abierta, se ejecuta el bucle para escuchar los mensajes del canal de Redis y enviar eventos SSE al cliente
                if (connection_aborted()) {
                    $pubsub->unsubscribe($channel);
                    break;
                } // si se cae la conexión, se desuscribe del canal y se rompe el bucle

                $message = $pubsub->readMessage(0); // leer un mensaje del canal de Redis sin bloquear la ejecución del bucle

                if ($message && $message->kind === 'message') { // si hay un mensaje y es del tipo 'message', se procesa el mensaje y se envía al cliente como un evento SSE
                    $payload = json_decode($message->payload, true);

                    echo "event: {$payload['event']}\n";
                    echo "data: " . json_encode($payload['data']) . "\n\n";
                    ob_flush();
                    flush();

                    $lastHeartbeat = time();
                }

                if (time() - $lastHeartbeat >= 30) { // si han pasado 30 segundos desde el último evento, se envía un evento de latido al cliente para mantener la conexión abierta
                    echo "event: heartbeat\ndata: " . json_encode(['time' => time()]) . "\n\n";
                    ob_flush();
                    flush();
                    $lastHeartbeat = time();
                }

                usleep(100000); // dormir 100ms para evitar un bucle infinito que consuma demasiados recursos
            }
        });

        $response->headers->set('Content-Type', 'text/event-stream'); // establecer el tipo de contenido como SSE
        $response->headers->set('Cache-Control', 'no-cache'); // deshabilitar la caché para que el cliente reciba los eventos en tiempo real
        $response->headers->set('Connection', 'keep-alive'); // mantener la conexión abierta para recibir eventos en tiempo real
        $response->headers->set('X-Accel-Buffering', 'no'); // deshabilitar el almacenamiento en búfer de Nginx para que los eventos se envíen al cliente inmediatamente

        return $response; // devolver sse listo
    }
}
