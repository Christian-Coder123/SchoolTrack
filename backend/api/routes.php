<?php
// Admin only. GET (list) | GET ?id= (with stops) | GET ?lookups=1 (drivers, buses, parents, stops for forms)
// POST {action: create | update | delete, name, school, departure, bus_id, driver_id, stops:[{id?, name, scheduled_time, lat, lng}]}
require __DIR__ . '/helpers.php';
auth(['admin']);
$m = $_SERVER['REQUEST_METHOD'];

if ($m === 'GET') {
    if (isset($_GET['lookups'])) {
        out(['drivers' => rows("SELECT u.id, u.full_name, (SELECT COUNT(*) FROM routes r WHERE r.driver_id = u.id) = 0 AS available FROM users u WHERE u.role = 'driver' AND u.active = 1 ORDER BY u.full_name"),
             'buses' => rows('SELECT b.id, b.plate, b.capacity, (SELECT COUNT(*) FROM routes r WHERE r.bus_id = b.id) = 0 AS available FROM buses b ORDER BY b.plate'),
             'parents' => rows("SELECT id, full_name, phone FROM users WHERE role = 'parent' AND active = 1 ORDER BY full_name"),
             'routes' => rows('SELECT id, name FROM routes ORDER BY name'),
             'stops' => rows('SELECT id, route_id, name, seq FROM stops ORDER BY route_id, seq')]);
    }
    if (isset($_GET['id'])) {
        $r = row('SELECT r.*, b.plate, d.full_name AS driver_name FROM routes r LEFT JOIN buses b ON b.id = r.bus_id LEFT JOIN users d ON d.id = r.driver_id WHERE r.id = ?', [(int)$_GET['id']]);
        if ($r) $r['stops'] = numsAll(rows('SELECT id, name, seq, scheduled_time, lat, lng FROM stops WHERE route_id = ? ORDER BY seq', [$r['id']]));
        out(['route' => $r]);
    }
    $list = rows('SELECT r.id, r.name, r.school, r.departure, b.plate, d.full_name AS driver_name, ' . ROUTE_STATE_SQL . ',
                  (SELECT COUNT(*) FROM stops s WHERE s.route_id = r.id) AS stop_count,
                  (SELECT COUNT(*) FROM students s WHERE s.route_id = r.id) AS student_count
                  FROM routes r LEFT JOIN buses b ON b.id = r.bus_id LEFT JOIN users d ON d.id = r.driver_id ORDER BY r.name');
    foreach ($list as &$r) $r['status'] = routeStatus($r);
    out(['routes' => $list, 'buses_in_service' => (int)val("SELECT COUNT(DISTINCT r.bus_id) FROM trips t JOIN routes r ON r.id = t.route_id WHERE t.status = 'active'"),
         'buses_total' => (int)val('SELECT COUNT(*) FROM buses')]);
}
if ($m === 'POST') {
    $i = input();
    $act = $i['action'] ?? 'create';
    if ($act === 'delete') { q('DELETE FROM routes WHERE id = ?', [(int)($i['id'] ?? 0)]); out(['ok' => true]); }

    $v = [need($i, 'name', 'Route name is required'), trim($i['school'] ?? ''), nul($i['departure'] ?? null), nul($i['bus_id'] ?? null), nul($i['driver_id'] ?? null)];
    $stops = is_array($i['stops'] ?? null) ? $i['stops'] : [];
    if (!$stops) out(['error' => 'Add at least one stop'], 422);

    // Do not allow one driver or bus on two routes
    $self = $act === 'update' ? (int)($i['id'] ?? 0) : 0;
    if ($v[4] && val('SELECT COUNT(*) FROM routes WHERE driver_id = ? AND id <> ?', [$v[4], $self])) out(['error' => 'That driver already has a route'], 409);
    if ($v[3] && val('SELECT COUNT(*) FROM routes WHERE bus_id = ? AND id <> ?', [$v[3], $self])) out(['error' => 'That bus is already assigned'], 409);

    db()->beginTransaction();
    if ($act === 'update') {
        q('UPDATE routes SET name=?, school=?, departure=?, bus_id=?, driver_id=? WHERE id=?', [...$v, $self]);
        $rid = $self;
    } else {
        q('INSERT INTO routes (name, school, departure, bus_id, driver_id) VALUES (?,?,?,?,?)', $v);
        $rid = (int)db()->lastInsertId();
    }
    $keep = [];
    foreach (array_values($stops) as $n => $s) {
        $name = trim($s['name'] ?? ''); if ($name === '') continue;
        $sid = (int)($s['id'] ?? 0);
        if ($sid && val('SELECT COUNT(*) FROM stops WHERE id = ? AND route_id = ?', [$sid, $rid])) {
            q('UPDATE stops SET name=?, seq=?, scheduled_time=?, lat=?, lng=? WHERE id=?', [$name, $n + 1, nul($s['scheduled_time'] ?? null), (float)($s['lat'] ?? 0), (float)($s['lng'] ?? 0), $sid]);
        } else {
            q('INSERT INTO stops (route_id, name, seq, scheduled_time, lat, lng) VALUES (?,?,?,?,?,?)', [$rid, $name, $n + 1, nul($s['scheduled_time'] ?? null), (float)($s['lat'] ?? 0), (float)($s['lng'] ?? 0)]);
            $sid = (int)db()->lastInsertId();
        }
        $keep[] = $sid;
    }
    if ($keep) q('DELETE FROM stops WHERE route_id = ? AND id NOT IN (' . implode(',', $keep) . ')', [$rid]);
    db()->commit();
    out(['ok' => true, 'id' => $rid], $act === 'update' ? 200 : 201);
}
out(['error' => 'Method not allowed'], 405);
