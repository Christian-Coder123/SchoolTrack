<?php
require_once __DIR__ . '/helpers.php';

function ensureTripRoutesTable(): void {
    static $ready = false;
    if ($ready) return;
    q('CREATE TABLE IF NOT EXISTS trip_routes (
        trip_id INT NOT NULL PRIMARY KEY,
        geometry_json MEDIUMTEXT NOT NULL,
        distance_m DOUBLE NOT NULL DEFAULT 0,
        duration_s DOUBLE NOT NULL DEFAULT 0,
        updated_at DATETIME NOT NULL
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4');
    $ready = true;
}

function currentTripRoute(int $tripId): ?array {
    $saved = row('SELECT geometry_json, distance_m, duration_s, updated_at FROM trip_routes WHERE trip_id = ?', [$tripId]);
    if (!$saved) return null;
    $coordinates = json_decode($saved['geometry_json'], true);
    if (!is_array($coordinates) || count($coordinates) < 2) return null;
    return ['coordinates' => $coordinates, 'distance_m' => (float)$saved['distance_m'],
            'duration_s' => (float)$saved['duration_s'], 'updated_at' => $saved['updated_at']];
}

function saveTripRoute(int $tripId, array $route): void {
    q('INSERT INTO trip_routes (trip_id, geometry_json, distance_m, duration_s, updated_at)
       VALUES (?, ?, ?, ?, NOW()) ON DUPLICATE KEY UPDATE geometry_json=VALUES(geometry_json),
       distance_m=VALUES(distance_m), duration_s=VALUES(duration_s), updated_at=NOW()',
       [$tripId, json_encode($route['coordinates']), $route['distance_m'], $route['duration_s']]);
}

/** Calls HeiGIT ORS. Coordinates are [longitude, latitude] pairs. */
function requestRoadRoute(array $coordinates): array {
    if (!ORS_API_KEY) out(['error' => 'Routing is not configured on this local server yet'], 503);
    if (!function_exists('curl_init')) out(['error' => 'PHP cURL is needed for routing on the local server'], 503);
    if (count($coordinates) < 2 || count($coordinates) > 50)
        out(['error' => 'A routed path needs between 2 and 50 waypoints'], 422);

    $ch = curl_init('https://api.heigit.org/openrouteservice/v2/directions/driving-car/geojson');
    curl_setopt_array($ch, [
        CURLOPT_POST => true,
        CURLOPT_POSTFIELDS => json_encode(['coordinates' => $coordinates, 'instructions' => false]),
        CURLOPT_HTTPHEADER => ['Authorization: ' . ORS_API_KEY, 'Content-Type: application/json', 'Accept: application/geo+json'],
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_CONNECTTIMEOUT => 8,
        CURLOPT_TIMEOUT => 20,
    ]);
    $body = curl_exec($ch);
    $status = (int)curl_getinfo($ch, CURLINFO_RESPONSE_CODE);
    $curlError = curl_error($ch);
    curl_close($ch);
    if ($body === false) out(['error' => 'Could not contact the routing service' . ($curlError ? ': ' . $curlError : '')], 502);
    $result = json_decode($body, true);
    if ($status < 200 || $status >= 300 || !isset($result['features'][0]['geometry']['coordinates']))
        out(['error' => $result['error']['message'] ?? ('Routing service returned HTTP ' . $status)], 502);
    $feature = $result['features'][0];
    return ['coordinates' => $feature['geometry']['coordinates'],
            'distance_m' => (float)($feature['properties']['summary']['distance'] ?? 0),
            'duration_s' => (float)($feature['properties']['summary']['duration'] ?? 0)];
}
