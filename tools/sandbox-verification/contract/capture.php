<?php
// SANDBOX-ONLY: captures real responses from the v4 backend (real Kernel, local MariaDB with the
// package's schema + seed) so the Android models can be checked against the actual JSON.
require_once '/home/claude/work/public_html/_app/tests/web/support.php';
$OUT = $argv[1];
function save($name, $r) { global $OUT; file_put_contents("$OUT/$name.json", json_encode($r['body'], JSON_UNESCAPED_SLASHES)); echo str_pad($name, 28), ' HTTP ', $r['status'], ' ', isset($r['body']['errors'][0]['code']) ? $r['body']['errors'][0]['code'] : 'OK', "\n"; }
function tok($e, $uuid) {
    $dev = Db::one('SELECT * FROM devices WHERE employee_id = :e AND device_uuid = :u', array('e' => $e['id'], 'u' => $uuid));
    $devId = $dev ? $dev['id'] : Db::insert('devices', array('company_id' => $e['company_id'], 'employee_id' => $e['id'], 'device_uuid' => $uuid,
        'device_name' => 'Contract phone', 'model' => 'Pixel 7', 'manufacturer' => 'Google', 'os_name' => 'Android', 'status' => 'APPROVED',
        'is_primary' => 1, 'approved_at' => Clock::nowUtc(), 'bound_at' => Clock::nowUtc(), 'last_seen_at' => Clock::nowUtc(), 'created_at' => Clock::nowUtc()));
    $access = Hash::randomToken(32);
    Db::insert('auth_tokens', array('user_id' => $e['user_id'], 'company_id' => $e['company_id'], 'device_id' => $devId,
        'token_hash' => Hash::token($access), 'refresh_hash' => Hash::token(Hash::randomToken(32)), 'scope' => 'FULL', 'channel' => 'API',
        'issued_at' => Clock::nowUtc(), 'expires_at' => Clock::addSeconds(7200), 'refresh_expires_at' => Clock::addSeconds(86400)));
    return $access;
}
function at($local) { $d = new DateTime($local, new DateTimeZone('Asia/Kolkata')); Clock::freeze(gmdate('Y-m-d H:i:s', $d->getTimestamp())); }

ShiftService::$enforcementOverride = null;
ProviderFactory::injectFace(new ScriptedFaceProvider());   // backend's own test double (D-01 pending); sandbox only
$e = Db::one("SELECT e.*, c.timezone FROM employees e JOIN companies c ON c.id = e.company_id WHERE employee_code = 'TESTCO-E0003'");
$co = (int) $e['company_id'];
$loc = Db::one("SELECT al.* FROM approved_locations al JOIN offices o ON o.id = al.office_id WHERE o.company_id = :c AND o.office_code = 'HO'", array('c' => $co));
$shift = Db::value("SELECT id FROM shifts WHERE company_id = :c AND shift_name = 'Contract Day'", array('c' => $co));
if (!$shift) $shift = Db::insert('shifts', array('company_id' => $co, 'shift_name' => 'Contract Day', 'start_time' => '09:00:00', 'end_time' => '18:00:00',
    'is_overnight' => 0, 'grace_minutes' => 15, 'half_day_minutes' => 240, 'full_day_minutes' => 480, 'week_offs' => 'SUN', 'created_at' => Clock::nowUtc()));
Db::update('employees', array('shift_id' => $shift), 'id = :id', array('id' => $e['id']));
foreach (array('attendance.shift_enforcement' => '1', 'attendance.checkin_early_minutes' => '60', 'attendance.max_late_minutes' => '0', 'attendance.face_enabled' => '1', 'attendance.qr_enabled' => '1', 'attendance.qr_require_face' => '0') as $k => $v) {
    Db::run('UPDATE company_settings SET setting_value = :v WHERE company_id = :c AND setting_key = :k', array('v' => $v, 'c' => $co, 'k' => $k));
}
Settings::flush();
if ((int) Db::value('SELECT COUNT(*) FROM face_profiles WHERE employee_id = :e', array('e' => $e['id'])) === 0) { enroll($e); }
$UUID = 'Android-CONTRACT';
$st = Db::one('SELECT * FROM qr_stations WHERE id = 1');
function qrPunch($t, $uuid, $st, $loc) {
    TestCase::clearRateLimits();
    $l = TestCase::call('POST', '/api/v1/location/verify', array('latitude' => (float) $loc['latitude'], 'longitude' => (float) $loc['longitude'],
        'accuracy_m' => 8, 'is_mock' => false, 'provider_source' => 'FUSED'), $t);
    return TestCase::call('POST', '/api/v1/attendance/qr-scan', array('device_uuid' => $uuid,
        'qr_token' => QrService::tokenFor(Db::one('SELECT * FROM qr_stations WHERE id = :i', array('i' => $st['id'])))['token'],
        'location_event_id' => $l['body']['data']['location_event_id'], 'device_time' => gmdate('c')), $t);
}

at('2030-01-09 21:02');                    // the reported case: 21:02 on a 09:00–18:00 shift
$t = tok($e, $UUID);
save('status_ended', TestCase::call('GET', '/api/v1/attendance/status', array('device_uuid' => $UUID), $t));
save('checkin_rejected_ended', qrPunch($t, $UUID, $st, $loc));
at('2030-01-09 07:00'); $t = tok($e, $UUID);
save('status_not_started', TestCase::call('GET', '/api/v1/attendance/status', array('device_uuid' => $UUID), $t));
at('2030-01-09 09:40'); $t = tok($e, $UUID);
save('status_late', TestCase::call('GET', '/api/v1/attendance/status', array('device_uuid' => $UUID), $t));
save('tracking_config_offduty', TestCase::call('GET', '/api/v1/location/tracking-config', array(), $t));
save('checkin_accepted_late', qrPunch($t, $UUID, $st, $loc));
save('status_on_duty', TestCase::call('GET', '/api/v1/attendance/status', array('device_uuid' => $UUID), $t));
save('today_on_duty', TestCase::call('GET', '/api/v1/attendance/today', array(), $t));
save('tracking_config_active', TestCase::call('GET', '/api/v1/location/tracking-config', array(), $t));
TestCase::clearRateLimits();
$ping = array('latitude' => (float) $loc['latitude'], 'longitude' => (float) $loc['longitude'], 'accuracy_m' => 9, 'provider_source' => 'FUSED',
    'is_mock' => false, 'battery_level' => 80, 'network_type' => 'WIFI', 'device_time' => '2030-01-09T09:41:00+05:30', 'client_ref' => 'and-contract-' . uniqid(), 'tracking_status' => 'OK');
save('ping_first', TestCase::call('POST', '/api/v1/location/ping', $ping, $t));
save('ping_retry_same_ref', TestCase::call('POST', '/api/v1/location/ping', $ping, $t));
save('tracking_status_denied', TestCase::call('POST', '/api/v1/location/tracking-status', array('tracking_status' => 'PERMISSION_DENIED', 'device_time' => '2030-01-09T09:51:00+05:30'), $t));
echo 'location_events with client_ref and-contract-1: ', Db::value("SELECT COUNT(*) FROM location_events WHERE client_ref = '" . $ping['client_ref'] . "'"), "\n";
// cleanup of the contract fixture (dev DB only)
Db::run('DELETE FROM qr_scan_events WHERE employee_id = :e', array('e' => $e['id']));
Db::run('DELETE FROM attendance_verification_events WHERE employee_id = :e', array('e' => $e['id']));
Db::run('UPDATE location_events SET attendance_id = NULL WHERE employee_id = :e', array('e' => $e['id']));
Db::run('DELETE FROM attendance WHERE employee_id = :e', array('e' => $e['id']));
Db::update('employees', array('shift_id' => null), 'id = :id', array('id' => $e['id']));
