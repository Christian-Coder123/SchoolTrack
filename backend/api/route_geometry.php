<?php
// Return the current road path for a route. On an active trip, preserve the latest reroute.
require __DIR__ . '/routing.php';
$u = auth(['parent', 'driver', 'admin']);
$rid = (int)($_GET['route_id'] ?? 0);
$route = row('SELECT id, driver_id FROM routes WHERE id = ?', [$rid]);
if (!$route) out(['error' => 'Route not found'], 404);
if ($u['role'] === 'driver' && (int)$route['driver_id'] !== (int)$u['id']) out(['error' => 'Not your route'], 403);
if ($u['role'] === 'parent' && !val('SELECT COUNT(*) FROM students WHERE parent_id = ? AND route_id = ?', [$u['id'], $rid]))
    out(['error' => 'Not your child\'s route'], 403);

ensureTripRoutesTable();
$trip = row("SELECT id FROM trips WHERE route_id = ? AND status = 'active' ORDER BY id DESC LIMIT 1", [$rid]);
if ($trip) {
    $saved = currentTripRoute((int)$trip['id']);
    if ($saved) out($saved);
}

$stops = rows('SELECT lat, lng FROM stops WHERE route_id = ? ORDER BY seq', [$rid]);
$coordinates = [];
foreach ($stops as $s) {
    $lat = (float)$s['lat']; $lng = (float)$s['lng'];
    if (!is_finite($lat) || !is_finite($lng) || ($lat == 0.0 && $lng == 0.0))
        out(['error' => 'Every assigned stop needs valid map coordinates'], 422);
    $coordinates[] = [$lng, $lat];
}
$road = requestRoadRoute($coordinates);
if ($trip) {
    saveTripRoute((int)$trip['id'], $road);
    $road['updated_at'] = date('Y-m-d H:i:s');
}
out($road);
