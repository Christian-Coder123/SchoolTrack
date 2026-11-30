<?php
// Who am I? Used by the Admin profile screen (works for any role).
require __DIR__ . '/helpers.php';
$u = auth();
out(['user' => $u]);
