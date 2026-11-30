<?php
// Everything a Parent or Driver phone needs to work offline. The app saves this JSON locally.
require __DIR__ . '/helpers.php';
$u = auth(['parent', 'driver']);

function routeBundle(int $rid): ?array {
    $r = row('SELECT r.id, r.name, r.school, r.departure, b.plate, b.model, b.capacity,
                     d.full_name AS driver_name, d.phone AS driver_phone
              FROM routes r LEFT JOIN buses b ON b.id = r.bus_id LEFT JOIN users d ON d.id = r.driver_id WHERE r.id = ?', [$rid]);
    if (!$r) return null;
    $r['stops'] = numsAll(rows('SELECT id, name, seq, scheduled_time, lat, lng FROM stops WHERE route_id = ? ORDER BY seq', [$rid]));
    $t = row("SELECT id, started_at FROM trips WHERE route_id = ? AND status = 'active' ORDER BY id DESC LIMIT 1", [$rid]);
    $r['trip'] = $t;
    $r['last_location'] = $t ? nums(row('SELECT lat, lng, recorded_at FROM bus_locations WHERE trip_id = ? ORDER BY recorded_at DESC, id DESC LIMIT 1', [$t['id']])) : null;
    return $r;
}

$snap = ['server_time' => date('Y-m-d H:i:s'), 'user' => $u];

if ($u['role'] === 'parent') {
    $kids = rows('SELECT s.id, s.full_name, s.class_name, s.route_id, s.stop_id, st.name AS stop_name, st.scheduled_time
                  FROM students s LEFT JOIN stops st ON st.id = s.stop_id WHERE s.parent_id = ?', [$u['id']]);
    $rids = array_values(array_unique(array_filter(array_column($kids, 'route_id'))));
    $snap['children'] = $kids;
    $snap['routes'] = array_values(array_filter(array_map('routeBundle', $rids)));
    $snap['absences'] = rows('SELECT a.id, a.student_id, a.absence_date, a.session, a.reason FROM absences a
                              JOIN students s ON s.id = a.student_id WHERE s.parent_id = ? ORDER BY a.absence_date DESC LIMIT 20', [$u['id']]);

    $ups = [];
    if ($rids) {
        $in = implode(',', array_fill(0, count($rids), '?'));
        foreach (rows("SELECT t.started_at AS at, r.name FROM trips t JOIN routes r ON r.id = t.route_id
                       WHERE t.route_id IN ($in) AND t.started_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)", $rids) as $x)
            $ups[] = ['kind' => 'trip', 'title' => 'Trip started', 'sub' => $x['name'], 'at' => $x['at']];
        foreach (rows("SELECT type, message AS title, created_at AS at FROM alerts
                       WHERE route_id IN ($in) AND type = 'delay' AND created_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)", $rids) as $x)
            $ups[] = ['kind' => 'alert', 'title' => $x['title'], 'sub' => 'Route delay', 'at' => $x['at']];
        foreach (rows("SELECT title, body, created_at AS at FROM announcements
                       WHERE audience IN ('parents','both') AND (route_id IS NULL OR route_id IN ($in))
                       AND created_at >= DATE_SUB(NOW(), INTERVAL 14 DAY)", $rids) as $x)
            $ups[] = ['kind' => 'alert', 'title' => $x['title'], 'sub' => $x['body'], 'at' => $x['at']];
    }
    foreach (rows("SELECT s.full_name, b.boarded_at AS at FROM boardings b JOIN students s ON s.id = b.student_id
                   WHERE s.parent_id = ? AND b.boarded_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)", [$u['id']]) as $x)
        $ups[] = ['kind' => 'trip', 'title' => $x['full_name'] . ' boarded the bus', 'sub' => substr($x['at'], 11, 5), 'at' => $x['at']];
    usort($ups, fn($a, $b) => strcmp($b['at'], $a['at']));
    $snap['updates'] = array_slice($ups, 0, 40);
    out($snap);
}

// Driver
$rt = row('SELECT id FROM routes WHERE driver_id = ?', [$u['id']]);
$snap['route'] = $rt ? routeBundle((int)$rt['id']) : null;
$snap['students'] = $rt ? rows('SELECT s.id, s.full_name, s.class_name, s.stop_id, st.name AS stop_name, st.seq
                                FROM students s LEFT JOIN stops st ON st.id = s.stop_id WHERE s.route_id = ? ORDER BY st.seq, s.full_name', [$rt['id']]) : [];
$trip = $snap['route']['trip'] ?? null;
$snap['boarded_ids'] = $trip ? array_map('intval', array_column(rows('SELECT student_id FROM boardings WHERE trip_id = ?', [$trip['id']]), 'student_id')) : [];
$snap['alerts'] = rows("SELECT id, type, message, status, created_at FROM alerts WHERE created_by = ? ORDER BY id DESC LIMIT 20", [$u['id']]);
$snap['announcements'] = rows("SELECT title, body, created_at FROM announcements WHERE audience IN ('drivers','both')
                               AND (route_id IS NULL OR route_id = ?) ORDER BY id DESC LIMIT 10", [$rt['id'] ?? 0]);
out($snap);
