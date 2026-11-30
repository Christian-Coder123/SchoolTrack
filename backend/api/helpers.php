<?php
require_once __DIR__ . '/config.php';
header('Content-Type: application/json; charset=utf-8');

function out($data, int $code = 200): void {
    http_response_code($code);
    echo json_encode($data);
    exit;
}
set_exception_handler(function ($e) {
    out(['error' => 'Server error. Check the database connection and tables.'], 500);
});

// Small query helpers
function q(string $sql, array $a = []): PDOStatement { $s = db()->prepare($sql); $s->execute($a); return $s; }
function rows(string $sql, array $a = []): array { return q($sql, $a)->fetchAll(); }
function row(string $sql, array $a = []) { return q($sql, $a)->fetch() ?: null; }
function val(string $sql, array $a = []) { return q($sql, $a)->fetchColumn(); }

// JSON body (from Volley) or normal form fields
function input(): array {
    static $body = null;
    if ($body === null) {
        $j = json_decode(file_get_contents('php://input'), true);
        $body = is_array($j) ? $j : $_POST;
    }
    return $body;
}
// "2026-10-25 08:12:00" from the phone, or now if missing/invalid
function dt($s): string {
    return (is_string($s) && preg_match('/^\d{4}-\d{2}-\d{2}[ T]\d{2}:\d{2}(:\d{2})?$/', $s)) ? str_replace('T', ' ', $s) : date('Y-m-d H:i:s');
}
function need(array $i, string $k, ?string $msg = null): string {
    $v = trim((string)($i[$k] ?? ''));
    if ($v === '') out(['error' => $msg ?? "$k is required"], 422);
    return $v;
}
function nul($v) { return ($v === '' || $v === null || $v === 0 || $v === '0') ? null : $v; }

/** Track whether the user has replaced the temporary password supplied by the admin. */
function ensureMustChangePasswordColumn(): void {
    static $ready = false;
    if ($ready) return;
    if (!val("SHOW COLUMNS FROM users LIKE 'must_change_password'")) {
        q('ALTER TABLE users ADD COLUMN must_change_password TINYINT(1) NOT NULL DEFAULT 0');
        // Older parent/driver accounts predate the flag; advise them to replace their admin-issued password.
        q("UPDATE users SET must_change_password = 1 WHERE active = 1 AND role IN ('parent', 'driver')");
    }
    $ready = true;
}

// Checks the token and (optionally) the role. Returns the user row.
function auth(array $roles = []): array {
    ensureMustChangePasswordColumn();
    $h = $_SERVER['HTTP_AUTHORIZATION'] ?? ($_SERVER['REDIRECT_HTTP_AUTHORIZATION'] ?? '');
    if (!$h && function_exists('getallheaders')) {
        foreach (getallheaders() as $k => $v) if (strtolower($k) === 'authorization') $h = $v;
    }
    $t = preg_match('/Bearer\s+(\S+)/i', $h, $m) ? $m[1] : ($_GET['token'] ?? '');
    if (!$t) out(['error' => 'Missing token'], 401);
    $u = row('SELECT id, full_name, phone, email, role, must_change_password FROM users WHERE api_token = ? AND active = 1', [$t]);
    if (!$u) out(['error' => 'Invalid token. Please log in again.'], 401);
    $u['must_change_password'] = (bool)$u['must_change_password'];
    if ($roles && !in_array($u['role'], $roles, true)) out(['error' => 'Not allowed for your role'], 403);
    return $u;
}

// Status shown on admin screens: idle | on_time | late | at_school
function routeStatus(array $r): string {
    if (!empty($r['active_trip'])) return !empty($r['open_delay']) ? 'late' : 'on_time';
    return !empty($r['done_today']) ? 'at_school' : 'idle';
}
const ROUTE_STATE_SQL = "(SELECT t.id FROM trips t WHERE t.route_id = r.id AND t.status = 'active' LIMIT 1) AS active_trip,
    (SELECT COUNT(*) FROM alerts a WHERE a.route_id = r.id AND a.type = 'delay' AND a.status = 'open') AS open_delay,
    (SELECT COUNT(*) FROM trips t WHERE t.route_id = r.id AND t.status = 'completed' AND DATE(t.ended_at) = CURDATE()) AS done_today";

// Decimal columns come out of MySQL as text; send them as real numbers.
function nums(?array $r, array $keys = ['lat', 'lng']): ?array {
    if (!$r) return $r;
    foreach ($keys as $k) if (isset($r[$k])) $r[$k] = (float)$r[$k];
    return $r;
}
function numsAll(array $rows, array $keys = ['lat', 'lng']): array { return array_map(fn($r) => nums($r, $keys), $rows); }
