<?php
// Request a short-lived password reset code by email.
require __DIR__ . '/helpers.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') out(['error' => 'Method not allowed'], 405);

$email = strtolower(trim((string)(input()['email'] ?? '')));
$generic = [
    'ok' => true,
    'message' => 'If an account uses that email, a verification code will be sent shortly.'
];

if (!filter_var($email, FILTER_VALIDATE_EMAIL)) out($generic);

$user = row('SELECT id, full_name, email FROM users WHERE LOWER(email) = ? AND active = 1 LIMIT 1', [$email]);
if (!$user) out($generic);

// Limit code emails to one per account per minute. Keep the response generic.
$existing = row('SELECT created_at FROM password_reset_codes WHERE user_id = ?', [(int)$user['id']]);
if ($existing && strtotime($existing['created_at']) > time() - 60) out($generic);

$apiKey = getenv('BREVO_API_KEY');
$senderEmail = getenv('BREVO_SENDER_EMAIL');
$senderName = getenv('BREVO_SENDER_NAME') ?: 'SchoolTrack';
if (!$apiKey || !$senderEmail || !function_exists('curl_init')) {
    error_log('SchoolTrack password reset email is not configured (Brevo credentials or PHP cURL missing).');
    out($generic);
}

$code = str_pad((string)random_int(0, 999999), 6, '0', STR_PAD_LEFT);
$hash = password_hash($code, PASSWORD_DEFAULT);
q('INSERT INTO password_reset_codes (user_id, code_hash, expires_at, attempts, created_at)
   VALUES (?, ?, DATE_ADD(NOW(), INTERVAL 10 MINUTE), 0, NOW())
   ON DUPLICATE KEY UPDATE code_hash = VALUES(code_hash), expires_at = VALUES(expires_at), attempts = 0, created_at = NOW()',
   [(int)$user['id'], $hash]);

$payload = json_encode([
    'sender' => ['name' => $senderName, 'email' => $senderEmail],
    'to' => [['email' => $user['email'], 'name' => $user['full_name']]],
    'subject' => 'Your SchoolTrack verification code',
    'textContent' => "Your SchoolTrack password reset code is {$code}. It expires in 10 minutes. If you did not request this, you can ignore this email."
]);

$ch = curl_init('https://api.brevo.com/v3/smtp/email');
curl_setopt_array($ch, [
    CURLOPT_POST => true,
    CURLOPT_POSTFIELDS => $payload,
    CURLOPT_HTTPHEADER => ['accept: application/json', 'api-key: ' . $apiKey, 'content-type: application/json'],
    CURLOPT_RETURNTRANSFER => true,
    CURLOPT_CONNECTTIMEOUT => 5,
    CURLOPT_TIMEOUT => 12,
]);
$response = curl_exec($ch);
$status = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
$curlError = curl_error($ch);
curl_close($ch);

if ($response === false || $status < 200 || $status >= 300) {
    q('DELETE FROM password_reset_codes WHERE user_id = ?', [(int)$user['id']]);
    error_log('SchoolTrack Brevo email send failed. HTTP ' . $status . ($curlError ? ': ' . $curlError : ''));
}

out($generic);
