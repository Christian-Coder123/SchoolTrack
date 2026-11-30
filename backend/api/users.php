<?php
// Admin only. GET ?role=driver|parent|admin&q=  |  POST {action: create | update | delete, ...}
require __DIR__ . '/helpers.php';
$me = auth(['admin']);
$m = $_SERVER['REQUEST_METHOD'];

if ($m === 'GET') {
    $role = in_array($_GET['role'] ?? '', ['driver', 'parent', 'admin'], true) ? $_GET['role'] : 'driver';
    $q = '%' . trim($_GET['q'] ?? '') . '%';
    $list = rows('SELECT u.id, u.full_name, u.phone, u.email, u.role, r.id AS route_id, r.name AS route_name, b.plate
                  FROM users u LEFT JOIN routes r ON r.driver_id = u.id LEFT JOIN buses b ON b.id = r.bus_id
                  WHERE u.role = ? AND u.active = 1 AND (u.full_name LIKE ? OR b.plate LIKE ? OR r.name LIKE ?) ORDER BY u.full_name', [$role, $q, $q, $q]);
    out(['users' => $list, 'total' => (int)val('SELECT COUNT(*) FROM users WHERE role = ? AND active = 1', [$role])]);
}
if ($m === 'POST') {
    $i = input();
    $act = $i['action'] ?? 'create';
    if ($act === 'delete') {
        $id = (int)($i['id'] ?? 0);
        if ($id === (int)$me['id']) out(['error' => 'You cannot delete your own account'], 422);
        q('UPDATE users SET active = 0, api_token = NULL, phone = NULL, email = NULL WHERE id = ?', [$id]);
        out(['ok' => true]);
    }
    $name = need($i, 'full_name', 'Name is required');
    $phone = nul(trim($i['phone'] ?? '')); $email = nul(trim($i['email'] ?? ''));
    if (!$phone && !$email) out(['error' => 'Enter a phone or an email'], 422);
    $role = in_array($i['role'] ?? '', ['driver', 'parent', 'admin'], true) ? $i['role'] : 'parent';
    $pass = (string)($i['password'] ?? '');
    try {
        if ($act === 'update') {
            $id = (int)($i['id'] ?? 0);
            q('UPDATE users SET full_name=?, phone=?, email=? WHERE id=?', [$name, $phone, $email, $id]);
            if ($pass !== '') {
                if (strlen($pass) < 8) out(['error' => 'Temporary password needs at least 8 characters'], 422);
                q('UPDATE users SET password_hash=?, must_change_password=1, api_token=NULL WHERE id=?', [password_hash($pass, PASSWORD_DEFAULT), $id]);
            }
            out(['ok' => true]);
        }
        if (strlen($pass) < 8) out(['error' => 'Temporary password needs at least 8 characters'], 422);
        q('INSERT INTO users (full_name, phone, email, password_hash, role, must_change_password) VALUES (?,?,?,?,?,1)', [$name, $phone, $email, password_hash($pass, PASSWORD_DEFAULT), $role]);
        out(['ok' => true, 'id' => (int)db()->lastInsertId()], 201);
    } catch (PDOException $e) {
        if ($e->getCode() === '23000') out(['error' => 'That phone or email is already used'], 409);
        throw $e;
    }
}
out(['error' => 'Method not allowed'], 405);
