<?php
// Database settings (XAMPP defaults)
const DB_HOST = 'localhost';
const DB_NAME = 'schooltrack';
const DB_USER = 'root';
const DB_PASS = '';
// Create a HeiGIT/openrouteservice API key and set it here on the local PHP server.
// Keep this key out of the Android app and do not upload it to public hosting.
const ORS_API_KEY = 'YOUR_ORS_API_KEY_HERE';
date_default_timezone_set('Africa/Kigali');

function db(): PDO {
    static $pdo = null;
    if ($pdo === null) {
        $pdo = new PDO('mysql:host=' . DB_HOST . ';dbname=' . DB_NAME . ';charset=utf8mb4', DB_USER, DB_PASS, [
            PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
        ]);
        $pdo->exec("SET time_zone = '+02:00'");
    }
    return $pdo;
}
