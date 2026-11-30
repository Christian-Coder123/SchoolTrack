<?php
// Admin overview numbers and the "needs attention" list.
require __DIR__ . '/helpers.php';
auth(['admin']);
$total = (int)val('SELECT COUNT(*) FROM buses');
$inService = (int)val("SELECT COUNT(DISTINCT r.bus_id) FROM trips t JOIN routes r ON r.id = t.route_id WHERE t.status = 'active'");
$trips7 = (int)val('SELECT COUNT(*) FROM trips WHERE started_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)');
$late7 = (int)val("SELECT COUNT(DISTINCT t.id) FROM trips t JOIN alerts a ON a.trip_id = t.id AND a.type = 'delay' WHERE t.started_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)");
out([
    'date' => date('Y-m-d'),
    'buses_in_service' => $inService, 'buses_total' => $total, 'at_depot' => max(0, $total - $inService),
    'on_time_pct' => $trips7 ? (int)round(100 * ($trips7 - $late7) / $trips7) : null,
    'students_onboard' => (int)val("SELECT COUNT(*) FROM boardings b JOIN trips t ON t.id = b.trip_id WHERE t.status = 'active'"),
    'students_expected' => (int)val('SELECT COUNT(*) FROM students WHERE route_id IS NOT NULL'),
    'open_alerts' => (int)val("SELECT COUNT(*) FROM alerts WHERE status = 'open' AND type <> 'info'"),
    'needs_attention' => rows("SELECT a.id, a.type, a.message, a.created_at, r.name AS route_name FROM alerts a LEFT JOIN routes r ON r.id = a.route_id
                               WHERE a.status = 'open' AND a.type <> 'info' ORDER BY a.id DESC LIMIT 3"),
]);
