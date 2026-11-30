<?php
// Admin only. GET = list (?q=search). POST {action: create | update | delete, ...}
require __DIR__ . '/helpers.php';
auth(['admin']);
$m = $_SERVER['REQUEST_METHOD'];

if ($m === 'GET') {
    $q = '%' . trim($_GET['q'] ?? '') . '%';
    $list = rows('SELECT s.id, s.full_name, s.class_name, s.parent_id, s.route_id, s.stop_id,
                         p.full_name AS parent_name, p.phone AS parent_phone, r.name AS route_name, st.name AS stop_name
                  FROM students s LEFT JOIN users p ON p.id = s.parent_id LEFT JOIN routes r ON r.id = s.route_id
                  LEFT JOIN stops st ON st.id = s.stop_id WHERE s.full_name LIKE ? ORDER BY s.full_name', [$q]);
    out(['students' => $list, 'total' => (int)val('SELECT COUNT(*) FROM students')]);
}
if ($m === 'POST') {
    $i = input();
    $act = $i['action'] ?? 'create';
    if ($act === 'delete') { q('DELETE FROM students WHERE id = ?', [(int)($i['id'] ?? 0)]); out(['ok' => true]); }

    $v = [need($i, 'full_name', 'Name is required'), trim($i['class_name'] ?? ''), nul($i['parent_id'] ?? null), nul($i['route_id'] ?? null), nul($i['stop_id'] ?? null)];
    if ($act === 'update') {
        q('UPDATE students SET full_name=?, class_name=?, parent_id=?, route_id=?, stop_id=? WHERE id=?', [...$v, (int)($i['id'] ?? 0)]);
        out(['ok' => true]);
    }
    q('INSERT INTO students (full_name, class_name, parent_id, route_id, stop_id) VALUES (?,?,?,?,?)', $v);
    out(['ok' => true, 'id' => (int)db()->lastInsertId()], 201);
}
out(['error' => 'Method not allowed'], 405);
