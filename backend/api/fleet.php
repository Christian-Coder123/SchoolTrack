<?php
// Admin: every bus that is on a trip right now, with its last GPS position (for the live map).
require __DIR__ . '/helpers.php';
auth(['admin']);
$list = rows("SELECT t.id AS trip_id, r.id AS route_id, r.name AS route_name, b.plate, d.full_name AS driver_name, " . ROUTE_STATE_SQL . ",
              l.lat, l.lng, l.recorded_at
              FROM trips t JOIN routes r ON r.id = t.route_id
              LEFT JOIN buses b ON b.id = r.bus_id LEFT JOIN users d ON d.id = r.driver_id
              LEFT JOIN bus_locations l ON l.id = (SELECT id FROM bus_locations WHERE trip_id = t.id ORDER BY recorded_at DESC, id DESC LIMIT 1)
              WHERE t.status = 'active'");
foreach ($list as &$x) { $x['status'] = routeStatus($x); $x = nums($x); }
out(['buses' => $list]);
