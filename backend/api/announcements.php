<?php
// Admin only. GET (list) | POST {title, body, audience: parents|drivers|both, route_id?}
require __DIR__ . '/helpers.php';
$me = auth(['admin']);
$m = $_SERVER['REQUEST_METHOD'];

if ($m === 'GET') out(['announcements' => rows('SELECT a.*, r.name AS route_name FROM announcements a LEFT JOIN routes r ON r.id = a.route_id ORDER BY a.id DESC LIMIT 30')]);
if ($m === 'POST') {
    $i = input();
    $aud = in_array($i['audience'] ?? '', ['parents', 'drivers', 'both'], true) ? $i['audience'] : 'both';
    $route = nul($i['route_id'] ?? null);
    $title = need($i, 'title', 'Subject is required'); $body = need($i, 'message', 'Message is required');
    q('INSERT INTO announcements (title, body, audience, route_id, created_by, created_at) VALUES (?,?,?,?,?,NOW())', [$title, $body, $aud, $route, $me['id']]);
    $p = $aud === 'drivers' ? 0 : (int)val('SELECT COUNT(DISTINCT parent_id) FROM students WHERE parent_id IS NOT NULL AND (? IS NULL OR route_id = ?)', [$route, $route]);
    $d = $aud === 'parents' ? 0 : (int)val('SELECT COUNT(*) FROM routes WHERE driver_id IS NOT NULL AND (? IS NULL OR id = ?)', [$route, $route]);
    out(['ok' => true, 'recipients' => $p + $d, 'parents' => $p, 'drivers' => $d], 201);
}
out(['error' => 'Method not allowed'], 405);
