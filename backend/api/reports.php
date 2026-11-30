<?php
// Admin only. GET ?from=2026-10-19&to=2026-10-23&route_id=&format=csv
require __DIR__ . '/helpers.php';
auth(['admin']);
$ok = fn($d) => preg_match('/^\d{4}-\d{2}-\d{2}$/', (string)$d);
$to = $ok($_GET['to'] ?? '') ? $_GET['to'] : date('Y-m-d');
$from = $ok($_GET['from'] ?? '') ? $_GET['from'] : date('Y-m-d', strtotime("$to -6 days"));
$rid = (int)($_GET['route_id'] ?? 0);
$rf = $rid ? ' AND t.route_id = ' . $rid : '';

$trips = rows("SELECT t.id, DATE(t.started_at) AS day, t.started_at, r.name AS route_name,
               (SELECT COUNT(*) FROM alerts a WHERE a.trip_id = t.id AND a.type = 'delay') AS late
               FROM trips t JOIN routes r ON r.id = t.route_id WHERE DATE(t.started_at) BETWEEN ? AND ? $rf ORDER BY t.started_at DESC", [$from, $to]);
$absent = (int)val('SELECT COUNT(*) FROM absences a JOIN students s ON s.id = a.student_id WHERE a.absence_date BETWEEN ? AND ?' . ($rid ? " AND s.route_id = $rid" : ''), [$from, $to]);

$perDay = [];
for ($d = strtotime($from); $d <= strtotime($to) && count($perDay) < 62; $d += 86400) $perDay[date('Y-m-d', $d)] = 0;
foreach ($trips as $t) if (isset($perDay[$t['day']])) $perDay[$t['day']]++;
$list = array_map(fn($t) => ['day' => $t['day'], 'route_name' => $t['route_name'], 'started' => substr($t['started_at'], 11, 5), 'status' => $t['late'] ? 'Late' : 'On time'], $trips);

if (($_GET['format'] ?? '') === 'csv') {
    header('Content-Type: text/csv; charset=utf-8');
    header('Content-Disposition: attachment; filename="schooltrack-report.csv"');
    echo "Date,Route,Started,Status\n";
    foreach ($list as $r) echo "{$r['day']},\"{$r['route_name']}\",{$r['started']},{$r['status']}\n";
    exit;
}
out(['from' => $from, 'to' => $to, 'trips' => count($trips), 'late' => count(array_filter($trips, fn($t) => $t['late'])), 'absent' => $absent,
     'per_day' => array_map(fn($k, $v) => ['day' => $k, 'trips' => $v], array_keys($perDay), $perDay), 'rows' => array_slice($list, 0, 30)]);
