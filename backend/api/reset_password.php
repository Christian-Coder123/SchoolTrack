<?php
// Verify a reset code, set the new password, and revoke existing sessions.
require __DIR__ . '/helpers.php';
ensureMustChangePasswordColumn();

if ($_SERVER['REQUEST_METHOD'] !== 'POST') out(['error' => 'Method not allowed'], 405);

$i = input();
$email = strtolower(trim((string)($i['email'] ?? '')));
$code = trim((string)($i['code'] ?? ''));
$password = (string)($i['password'] ?? '');
if (!filter_var($email, FILTER_VALIDATE_EMAIL) || !preg_match('/^\d{6}$/', $code))
    out(['error' => 'The code is invalid or expired. Request a new code and try again.'], 422);
if (strlen($password) < 8)
    out(['error' => 'Use a password with at least 8 characters.'], 422);

$user = row('SELECT id FROM users WHERE LOWER(email) = ? AND active = 1 LIMIT 1', [$email]);
if (!$user) out(['error' => 'The code is invalid or expired. Request a new code and try again.'], 422);

$d = db();
$d->beginTransaction();
try {
    $reset = row('SELECT code_hash, expires_at, attempts FROM password_reset_codes WHERE user_id = ? FOR UPDATE', [(int)$user['id']]);
    if (!$reset || strtotime($reset['expires_at']) <= time() || (int)$reset['attempts'] >= 5) {
        q('DELETE FROM password_reset_codes WHERE user_id = ?', [(int)$user['id']]);
        $d->commit();
        out(['error' => 'The code is invalid or expired. Request a new code and try again.'], 422);
    }

    if (!password_verify($code, $reset['code_hash'])) {
        $attempts = (int)$reset['attempts'] + 1;
        if ($attempts >= 5) q('DELETE FROM password_reset_codes WHERE user_id = ?', [(int)$user['id']]);
        else q('UPDATE password_reset_codes SET attempts = ? WHERE user_id = ?', [$attempts, (int)$user['id']]);
        $d->commit();
        out(['error' => 'The code is invalid or expired. Request a new code and try again.'], 422);
    }

    q('UPDATE users SET password_hash = ?, api_token = NULL, must_change_password = 0 WHERE id = ?', [password_hash($password, PASSWORD_DEFAULT), (int)$user['id']]);
    q('DELETE FROM password_reset_codes WHERE user_id = ?', [(int)$user['id']]);
    $d->commit();
    out(['ok' => true, 'message' => 'Password changed. You can now log in.']);
} catch (Throwable $e) {
    if ($d->inTransaction()) $d->rollBack();
    throw $e;
}
