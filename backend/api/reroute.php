<?php
// Driver-triggered by automatic off-route detection; recompute through remaining stops in order.
require __DIR__ . '/routing.php';
if ($_SERVER['REQUEST_METHOD'] !== 'POST') out(['error' => 'POST only'], 405);
$u = auth(['driver']);
$i = input();
$route = row('SELECT id FROM routes WHERE driver_id = ?', [$u['id']]);
if (!$route) out(['error' => 'No route assigned to this driver'], 404);
$trip = row("SELECT id FROM trips WHERE route_id = ? AND driver_id = ? AND status = 'active' ORDER BY id DESC LIMIT 1", [$route['id'], $u['id']]);
if (!$trip) out(['error' => 'There is no active trip to reroute'], 409);
ensureTripRoutesTable();

$lat = filter_var($i['lat'] ?? null, FILTER_VALIDATE_FLOAT);
$lng = filter_var($i['lng'] ?? null, FILTER_VALIDATE_FLOAT);
$nextSeq = filter_var($i['next_seq'] ?? null, FILTER_VALIDATE_INT);
if ($lat === false || $lng === false || abs($lat) > 90 || abs($lng) > 180 || ($lat == 0.0 && $lng == 0.0) || $nextSeq === false || $nextSeq < 1)
    out(['error' => 'Valid bus coordinates and next stop are required'], 422);

$saved = currentTripRoute((int)$trip['id']);
if ($saved && strtotime($saved['updated_at']) > time() - 60) {
    $saved['cooldown'] = true;
    out($saved);
}
$stops = rows('SELECT lat, lng FROM stops WHERE route_id = ? AND seq >= ? ORDER BY seq', [$route['id'], $nextSeq]);
$coordinates = [[$lng, $lat]];
foreach ($stops as $s) {
    $stopLat = (float)$s['lat']; $stopLng = (float)$s['lng'];
    if (!is_finite($stopLat) || !is_finite($stopLng) || ($stopLat == 0.0 && $stopLng == 0.0))
        out(['error' => 'A remaining stop has invalid map coordinates'], 422);
    $coordinates[] = [$stopLng, $stopLat];
}
if (count($coordinates) < 2) out(['error' => 'There are no remaining stops to route to'], 422);

$road = requestRoadRoute($coordinates);
saveTripRoute((int)$trip['id'], $road);
$road['updated_at'] = date('Y-m-d H:i:s');
$road['cooldown'] = false;
out($road);
