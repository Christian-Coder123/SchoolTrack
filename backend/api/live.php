<?php
// Light request the parent map can repeat every few seconds: ?route_id=1
require __DIR__ . '/routing.php';
$u = auth(['parent', 'driver', 'admin']);
$rid = (int)($_GET['route_id'] ?? 0);
if ($u['role'] === 'parent' && !val('SELECT COUNT(*) FROM students WHERE parent_id = ? AND route_id = ?', [$u['id'], $rid]))
    out(['error' => 'Not your child\'s route'], 403);
$t = row("SELECT id, started_at FROM trips WHERE route_id = ? AND status = 'active' ORDER BY id DESC LIMIT 1", [$rid]);
ensureTripRoutesTable();
$road = $t ? currentTripRoute((int)$t['id']) : null;
out(['active' => (bool)$t, 'trip' => $t,
     'location' => $t ? nums(row('SELECT lat, lng, recorded_at FROM bus_locations WHERE trip_id = ? ORDER BY recorded_at DESC, id DESC LIMIT 1', [$t['id']])) : null,
     'road_route' => $road,
     'boarded' => $t ? (int)val('SELECT COUNT(*) FROM boardings WHERE trip_id = ?', [$t['id']]) : 0]);
