<?php
require __DIR__ . '/helpers.php';
if ($_SERVER['REQUEST_METHOD'] !== 'POST') out(['error' => 'POST only'], 405);
$u = auth();
$i = input();
$current = (string)($i['current_password'] ?? '');
$password = (string)($i['new_password'] ?? '');
$confirm = (string)($i['confirm_password'] ?? '');
if ($current === '' || $password === '' || $confirm === '') out(['error' => 'Fill in all password fields'], 422);
if (strlen($password) < 8) out(['error' => 'Use a password with at least 8 characters'], 422);
if ($password !== $confirm) out(['error' => 'The new passwords do not match'], 422);
$saved = row('SELECT password_hash FROM users WHERE id = ?', [(int)$u['id']]);
if (!$saved || !password_verify($current, $saved['password_hash'])) out(['error' => 'Current password is incorrect'], 401);
if (password_verify($password, $saved['password_hash'])) out(['error' => 'Choose a password different from your current one'], 422);
q('UPDATE users SET password_hash = ?, must_change_password = 0 WHERE id = ?', [password_hash($password, PASSWORD_DEFAULT), (int)$u['id']]);
out(['ok' => true, 'must_change_password' => false, 'message' => 'Password changed successfully']);
