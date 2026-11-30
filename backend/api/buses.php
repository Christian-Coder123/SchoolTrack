<?php
// Admin only. GET (list, or ?id=) | POST {action: create | update | delete, ...}
require __DIR__ . '/helpers.php';
auth(['admin']);
$m = $_SERVER['REQUEST_METHOD'];

function busRows(string $where, array $a = []): array {
    $list = rows("SELECT b.*, r.id AS route_id, r.name AS route_name, r.school, d.full_name AS driver_name, " . ROUTE_STATE_SQL . ",
                  (SELECT COUNT(*) FROM boardings bo JOIN trips t ON t.id = bo.trip_id WHERE t.route_id = r.id AND t.status = 'active') AS on_board,
                  (SELECT COUNT(*) FROM stops s WHERE s.route_id = r.id) AS stop_count
                  FROM buses b LEFT JOIN routes r ON r.bus_id = b.id LEFT JOIN users d ON d.id = r.driver_id $where ORDER BY b.plate", $a);
    foreach ($list as &$b) {
        $b['status'] = $b['in_bay'] ? 'in_bay' : (!$b['route_id'] ? 'available' : ($b['active_trip'] ? ($b['open_delay'] ? 'delayed' : 'in_service') : ($b['done_today'] ? 'at_school' : 'at_depot')));
    }
    return $list;
}

if ($m === 'GET') {
    if (isset($_GET['id'])) { $b = busRows('WHERE b.id = ?', [(int)$_GET['id']]); out(['bus' => $b[0] ?? null]); }
    $q = '%' . trim($_GET['q'] ?? '') . '%';
    $list = busRows('WHERE b.plate LIKE ? OR r.name LIKE ?', [$q, $q]);
    $in = count(array_filter($list, fn($b) => in_array($b['status'], ['in_service', 'delayed'], true)));
    out(['buses' => $list, 'total' => count($list), 'in_service' => $in, 'at_depot' => count($list) - $in]);
}
if ($m === 'POST') {
    $i = input();
    $act = $i['action'] ?? 'create';
    if ($act === 'delete') { q('DELETE FROM buses WHERE id = ?', [(int)($i['id'] ?? 0)]); out(['ok' => true]); }
    $v = [strtoupper(need($i, 'plate', 'Plate number is required')), trim($i['model'] ?? ''), max(1, (int)($i['capacity'] ?? 24)), empty($i['in_bay']) ? 0 : 1,
          nul($i['inspection_until'] ?? null), nul($i['last_service'] ?? null), nul($i['next_service'] ?? null)];
    try {
        if ($act === 'update') {
            q('UPDATE buses SET plate=?, model=?, capacity=?, in_bay=?, inspection_until=?, last_service=?, next_service=? WHERE id=?', [...$v, (int)($i['id'] ?? 0)]);
            out(['ok' => true]);
        }
        q('INSERT INTO buses (plate, model, capacity, in_bay, inspection_until, last_service, next_service) VALUES (?,?,?,?,?,?,?)', $v);
        out(['ok' => true, 'id' => (int)db()->lastInsertId()], 201);
    } catch (PDOException $e) {
        if ($e->getCode() === '23000') out(['error' => 'That plate number already exists'], 409);
        throw $e;
    }
}
out(['error' => 'Method not allowed'], 405);
