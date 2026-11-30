<?php
require __DIR__ . '/helpers.php';
if ($_SERVER['REQUEST_METHOD'] !== 'POST') out(['error' => 'POST only'], 405);

$i = input();
ensureMustChangePasswordColumn();
$login = need($i, 'login', 'Enter your phone or email');
$pass = (string)($i['password'] ?? '');
if ($pass === '') out(['error' => 'Enter your password'], 422);

$u = row('SELECT * FROM users WHERE (phone = ? OR email = ?) AND active = 1', [$login, $login]);
if (!$u || !password_verify($pass, $u['password_hash'])) out(['error' => 'Wrong login details'], 401);

$token = bin2hex(random_bytes(24));
q('UPDATE users SET api_token = ? WHERE id = ?', [$token, $u['id']]);
out(['token' => $token, 'user' => [
    'id' => (int)$u['id'], 'full_name' => $u['full_name'], 'role' => $u['role'],
    'phone' => $u['phone'], 'email' => $u['email'], 'must_change_password' => (bool)$u['must_change_password'],
]]);
