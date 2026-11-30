<?php
// Upload what a phone saved while offline. Every item has a uuid, so sending it twice is safe.
require __DIR__ . '/helpers.php';
if ($_SERVER['REQUEST_METHOD'] !== 'POST') out(['error' => 'POST only'], 405);
$u = auth(['driver', 'parent']);
$i = input();
$done = ['trips' => [], 'locations' => [], 'boardings' => [], 'alerts' => [], 'absences' => []];

function tripId(string $uuid): ?int { $v = val('SELECT id FROM trips WHERE client_uuid = ?', [$uuid]); return $v ? (int)$v : null; }

if ($u['role'] === 'driver') {
    $route = val('SELECT id FROM routes WHERE driver_id = ?', [$u['id']]);

    foreach ($i['trips'] ?? [] as $t) {
        $uuid = (string)($t['uuid'] ?? ''); if ($uuid === '' || !$route) continue;
        $end = nul($t['ended_at'] ?? null);
        if (!tripId($uuid)) {
            q('INSERT INTO trips (client_uuid, route_id, driver_id, status, started_at, ended_at) VALUES (?,?,?,?,?,?)',
              [$uuid, $route, $u['id'], $end ? 'completed' : 'active', dt($t['started_at'] ?? null), $end ? dt($end) : null]);
        } elseif ($end) {
            q("UPDATE trips SET status = 'completed', ended_at = ? WHERE client_uuid = ?", [dt($end), $uuid]);
        }
        if (!$end) q("UPDATE trips SET status = 'completed', ended_at = NOW() WHERE driver_id = ? AND status = 'active' AND client_uuid <> ?", [$u['id'], $uuid]);
        $done['trips'][] = $uuid . ($end ? '|end' : '|start');
    }
    foreach ($i['locations'] ?? [] as $l) {
        $tid = tripId((string)($l['trip_uuid'] ?? '')); $lat = (float)($l['lat'] ?? 999); $lng = (float)($l['lng'] ?? 999);
        if ($tid && abs($lat) <= 90 && abs($lng) <= 180)
            q('INSERT IGNORE INTO bus_locations (trip_id, lat, lng, recorded_at) VALUES (?,?,?,?)', [$tid, $lat, $lng, dt($l['recorded_at'] ?? null)]);
        $done['locations'][] = (string)($l['uuid'] ?? '');
    }
    foreach ($i['boardings'] ?? [] as $b) {
        $tid = tripId((string)($b['trip_uuid'] ?? '')); $sid = (int)($b['student_id'] ?? 0);
        $ok = $tid && val('SELECT COUNT(*) FROM students WHERE id = ? AND route_id = ?', [$sid, $route]);
        if ($ok && !empty($b['boarded'])) q('INSERT IGNORE INTO boardings (client_uuid, trip_id, student_id, boarded_at) VALUES (?,?,?,?)', [$b['uuid'] ?? null, $tid, $sid, dt($b['at'] ?? null)]);
        elseif ($ok) q('DELETE FROM boardings WHERE trip_id = ? AND student_id = ?', [$tid, $sid]);
        $done['boardings'][] = (string)($b['uuid'] ?? '');
    }
    foreach ($i['alerts'] ?? [] as $a) {
        $uuid = (string)($a['uuid'] ?? ''); $type = in_array($a['type'] ?? '', ['delay', 'sos', 'info'], true) ? $a['type'] : 'info';
        if ($uuid !== '' && $route && !val('SELECT id FROM alerts WHERE client_uuid = ?', [$uuid]))
            q('INSERT INTO alerts (client_uuid, route_id, trip_id, type, message, status, created_by, created_at) VALUES (?,?,?,?,?,?,?,?)',
              [$uuid, $route, tripId((string)($a['trip_uuid'] ?? '')), $type, substr(trim((string)($a['message'] ?? '')), 0, 250), $type === 'info' ? 'acknowledged' : 'open', $u['id'], dt($a['at'] ?? null)]);
        $done['alerts'][] = $uuid;
    }
} else {
    foreach ($i['absences'] ?? [] as $a) {
        $uuid = (string)($a['uuid'] ?? ''); $sid = (int)($a['student_id'] ?? 0);
        $mine = val('SELECT COUNT(*) FROM students WHERE id = ? AND parent_id = ?', [$sid, $u['id']]);
        $sess = in_array($a['session'] ?? '', ['morning', 'afternoon', 'both'], true) ? $a['session'] : 'both';
        if ($uuid !== '' && $mine && !val('SELECT id FROM absences WHERE client_uuid = ?', [$uuid]))
            q('INSERT INTO absences (client_uuid, student_id, absence_date, session, reason, created_at) VALUES (?,?,?,?,?,?)',
              [$uuid, $sid, preg_match('/^\d{4}-\d{2}-\d{2}$/', (string)($a['date'] ?? '')) ? $a['date'] : date('Y-m-d'), $sess, substr((string)($a['reason'] ?? ''), 0, 250), dt($a['at'] ?? null)]);
        $done['absences'][] = $uuid;
    }
}
out(['ok' => true, 'done' => $done]);
