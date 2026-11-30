<?php
// Admin only. GET (?status=open|all) | GET ?id= (detail) | POST {action: acknowledge, id}
require __DIR__ . '/helpers.php';
$me = auth(['admin']);
$m = $_SERVER['REQUEST_METHOD'];
$base = "SELECT a.id, a.type, a.message, a.status, a.created_at, r.id AS route_id, r.name AS route_name, u.full_name AS reported_by, b.plate
         FROM alerts a LEFT JOIN routes r ON r.id = a.route_id LEFT JOIN users u ON u.id = a.created_by LEFT JOIN buses b ON b.id = r.bus_id";

if ($m === 'GET') {
    if (isset($_GET['id'])) {
        $a = row("$base WHERE a.id = ?", [(int)$_GET['id']]);
        if ($a) {
            $a['parents_notified'] = (int)val('SELECT COUNT(DISTINCT parent_id) FROM students WHERE route_id = ? AND parent_id IS NOT NULL', [$a['route_id']]);
            $a['also'] = rows("$base WHERE a.status = 'open' AND a.id <> ? ORDER BY a.id DESC LIMIT 3", [$a['id']]);
        }
        out(['alert' => $a]);
    }
    $where = ($_GET['status'] ?? 'open') === 'all' ? "a.type <> 'info'" : "a.status = 'open' AND a.type <> 'info'";
    out(['alerts' => rows("$base WHERE $where ORDER BY a.id DESC LIMIT 50")]);
}
if ($m === 'POST') {
    $i = input();
    if (($i['action'] ?? '') === 'acknowledge') {
        q("UPDATE alerts SET status = 'acknowledged', acknowledged_by = ? WHERE id = ?", [$me['id'], (int)($i['id'] ?? 0)]);
        out(['ok' => true]);
    }
    out(['error' => 'Unknown action'], 422);
}
out(['error' => 'Method not allowed'], 405);
