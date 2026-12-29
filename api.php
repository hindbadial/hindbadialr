<?php
declare(strict_types=1);
/**
 * Hind Acc 10.0 — Secure Reference PHP/MySQL API (PDO)
 * Compatible with PHP 8.0 (ea-php80) and newer
 * Target deployment: https://a.dnk.co.in/api.php
 *
 * Configuration:
 * Uses db.php if present (providing $pdo), or environment variables /
 * dirname(__DIR__) . '/hindacc_config.php'.
 * Set HINDACC_TOKEN_SECRET (or token_secret in hindacc_config.php) to a random
 * 64-hex-char secret generated with: openssl rand -hex 32
 */

header('Content-Type: application/json; charset=utf-8');
header('X-Content-Type-Options: nosniff');

/* -------------------------------------------------------------------------
 * 1. LOAD CONFIGURATION (NO HARDCODED CREDENTIALS)
 * ------------------------------------------------------------------------- */
$configFile = dirname(__DIR__) . '/hindacc_config.php';
$loadedCfg = is_file($configFile) ? (require $configFile) : [];
$fileCfg = is_array($loadedCfg) ? $loadedCfg : [];

$cfg = [
    'db_host' => getenv('HINDACC_DB_HOST') ?: ($fileCfg['db_host'] ?? 'localhost'),
    'db_name' => getenv('HINDACC_DB_NAME') ?: ($fileCfg['db_name'] ?? ''),
    'db_user' => getenv('HINDACC_DB_USER') ?: ($fileCfg['db_user'] ?? ''),
    'db_pass' => getenv('HINDACC_DB_PASS') ?: ($fileCfg['db_pass'] ?? ''),
    'token_secret' => getenv('HINDACC_TOKEN_SECRET') ?: ($fileCfg['token_secret'] ?? ''),
    'allowed_origins' => $fileCfg['allowed_origins'] ?? ['https://a.dnk.co.in'],
    'require_auth_token' => (bool)($fileCfg['require_auth_token'] ?? true),
    'token_ttl_seconds' => (int)($fileCfg['token_ttl_seconds'] ?? 43200), // 12 hours
    // Supports existing plain-text cmpmain.password rows until migrated to password_hash()
    'allow_legacy_plaintext' => (bool)($fileCfg['allow_legacy_plaintext'] ?? true),
];

/* -------------------------------------------------------------------------
 * 2. CORS (EXPLICIT ALLOWLIST + AI STUDIO PREVIEW + LOCALHOST)
 *    Handled BEFORE database connection so preflight OPTIONS always succeeds.
 * ------------------------------------------------------------------------- */
function isAllowedOrigin(string $origin, array $allowlist): bool
{
    if ($origin === '') {
        return false;
    }
    if (in_array($origin, $allowlist, true)) {
        return true;
    }
    // AI Studio dev / shared preview origins
    if (preg_match('#^https://ais-(dev|pre)-[a-z0-9-]+\.[a-z0-9.-]+\.run\.app$#i', $origin) === 1) {
        return true;
    }
    // Local testing / Capacitor Android WebView
    if (preg_match('#^https?://localhost(:\d+)?$#i', $origin) === 1) {
        return true;
    }
    return false;
}

$origin = $_SERVER['HTTP_ORIGIN'] ?? '';
if (isAllowedOrigin($origin, $cfg['allowed_origins'])) {
    header('Access-Control-Allow-Origin: ' . $origin);
    header('Vary: Origin');
    header('Access-Control-Allow-Methods: GET, POST, OPTIONS');
    header('Access-Control-Allow-Headers: Content-Type, Authorization');
    header('Access-Control-Max-Age: 600');
}

if (($_SERVER['REQUEST_METHOD'] ?? 'GET') === 'OPTIONS') {
    http_response_code(204);
    exit;
}

/* -------------------------------------------------------------------------
 * 3. HELPERS
 * ------------------------------------------------------------------------- */
function respond(array $payload, int $status = 200): void
{
    http_response_code($status);
    echo json_encode($payload, JSON_UNESCAPED_UNICODE);
    exit;
}

function readJsonBody(): array
{
    $raw = file_get_contents('php://input');
    if ($raw === false || trim($raw) === '') {
        return [];
    }
    $decoded = json_decode($raw, true);
    if (!is_array($decoded)) {
        respond(['success' => false, 'error' => 'Invalid JSON request body.'], 400);
    }
    return $decoded;
}

function base64UrlEncode(string $data): string
{
    return rtrim(strtr(base64_encode($data), '+/', '-_'), '=');
}

function base64UrlDecode(string $data): string|false
{
    $pad = strlen($data) % 4;
    if ($pad > 0) {
        $data .= str_repeat('=', 4 - $pad);
    }
    return base64_decode(strtr($data, '-_', '+/'), true);
}

function issueToken(array $cmpids, string $cmpname, string $secret, int $ttl): string
{
    $payload = [
        'cmpids' => array_values(array_map('intval', $cmpids)),
        'cmpname' => $cmpname,
        'exp' => time() + $ttl,
    ];
    $encoded = base64UrlEncode(json_encode($payload, JSON_UNESCAPED_UNICODE));
    $sig = base64UrlEncode(hash_hmac('sha256', $encoded, $secret, true));
    return $encoded . '.' . $sig;
}

function verifyRequestToken(string $secret): ?array
{
    $auth = $_SERVER['HTTP_AUTHORIZATION'] ?? $_SERVER['REDIRECT_HTTP_AUTHORIZATION'] ?? '';
    if ($auth === '' && function_exists('getallheaders')) {
        $headers = getallheaders();
        if (is_array($headers)) {
            foreach ($headers as $name => $value) {
                if (strcasecmp((string)$name, 'Authorization') === 0) {
                    $auth = (string)$value;
                    break;
                }
            }
        }
    }
    if (!preg_match('/^Bearer\s+(.+)$/i', trim($auth), $m)) {
        return null;
    }
    $parts = explode('.', trim($m[1]));
    if (count($parts) !== 2) {
        return null;
    }
    [$encoded, $sig] = $parts;
    $expected = base64UrlEncode(hash_hmac('sha256', $encoded, $secret, true));
    if (!hash_equals($expected, $sig)) {
        return null;
    }
    $raw = base64UrlDecode($encoded);
    if ($raw === false) {
        return null;
    }
    $payload = json_decode($raw, true);
    if (!is_array($payload) || ($payload['exp'] ?? 0) < time()) {
        return null;
    }
    return $payload;
}

function requireCmpAccess(int $cmpid, array $cfg): void
{
    if ($cmpid <= 0) {
        respond(['success' => false, 'error' => 'Valid cmpid is required.'], 400);
    }
    if (!$cfg['require_auth_token']) {
        return;
    }
    $claims = verifyRequestToken($cfg['token_secret']);
    if ($claims === null) {
        respond(['success' => false, 'error' => 'Session expired or unauthorized. Please sign in again.'], 401);
    }
    $allowed = array_map('intval', $claims['cmpids'] ?? []);
    if (!in_array($cmpid, $allowed, true)) {
        respond(['success' => false, 'error' => 'Access denied for this company year.'], 403);
    }
}

function getFyStart(PDO $pdo, int $cmpid): string
{
    $stmt = $pdo->prepare('SELECT fystart FROM cmpmain WHERE cmpid = :cmpid LIMIT 1');
    $stmt->execute([':cmpid' => $cmpid]);
    $row = $stmt->fetch();
    if (!$row) {
        respond(['success' => false, 'error' => 'Company financial year not found.'], 404);
    }
    return substr((string)$row['fystart'], 0, 10);
}

function assertAccountBelongs(PDO $pdo, int $cmpid, int $accid): void
{
    $stmt = $pdo->prepare('SELECT 1 FROM accounts WHERE cmpid = :cmpid AND accid = :accid LIMIT 1');
    $stmt->execute([':cmpid' => $cmpid, ':accid' => $accid]);
    if (!$stmt->fetchColumn()) {
        respond(['success' => false, 'error' => 'Account not found in this company year.'], 404);
    }
}

function isValidIsoDate(string $date): bool
{
    if (!preg_match('/^\d{4}-\d{2}-\d{2}$/', $date)) {
        return false;
    }
    [$y, $m, $d] = array_map('intval', explode('-', $date));
    return checkdate($m, $d, $y);
}

function enforceVoucherAmountRule(int $vouchtype, float $amount): float
{
    if ($vouchtype === 4) {
        return abs($amount); // Sale locks to Dr (+)
    }
    if ($vouchtype === 5) {
        return -abs($amount); // Purchase locks to Cr (-)
    }
    return $amount;
}

/* -------------------------------------------------------------------------
 * 4. CONNECT TO MYSQL (REUSE db.php WHEN PRESENT)
 * ------------------------------------------------------------------------- */
$dbCandidates = [__DIR__ . '/db.php', dirname(__DIR__) . '/db.php'];
$pdo = null;

foreach ($dbCandidates as $dbFile) {
    if (is_file($dbFile)) {
        try {
            require_once $dbFile;
        } catch (Throwable $e) {
            respond(['success' => false, 'error' => 'Database connection failed. Check DB_HOST/credentials in db.php (on cPanel, DB_HOST is usually localhost).'], 500);
        }
        if ($pdo instanceof PDO) {
            break;
        }
    }
}

if (!($pdo instanceof PDO)) {
    if ($cfg['db_name'] === '' || $cfg['db_user'] === '') {
        respond([
            'success' => false,
            'error' => 'Server configuration incomplete. Upload db.php or configure hindacc_config.php / environment variables.'
        ], 500);
    }
    try {
        $dsn = sprintf('mysql:host=%s;dbname=%s;charset=utf8mb4', $cfg['db_host'], $cfg['db_name']);
        $pdo = new PDO($dsn, $cfg['db_user'], $cfg['db_pass'], [
            PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
            PDO::ATTR_EMULATE_PREPARES => false,
        ]);
    } catch (Throwable $e) {
        respond(['success' => false, 'error' => 'Database connection failed.'], 500);
    }
}

// Prefer explicit HINDACC_TOKEN_SECRET / hindacc_config.php secret; if unset while using db.php,
// derive a consistent server-side HMAC secret from db.php constants so login works out of the box.
if ($cfg['token_secret'] === '') {
    $seed = defined('DB_PASS') ? (DB_NAME . '|' . DB_USER . '|' . DB_PASS) : '';
    if ($seed === '') {
        respond([
            'success' => false,
            'error' => 'Server token secret missing. Set HINDACC_TOKEN_SECRET or token_secret in hindacc_config.php.'
        ], 500);
    }
    $cfg['token_secret'] = hash_hmac('sha256', 'hindacc-token-v1|' . __FILE__, $seed);
}

/* -------------------------------------------------------------------------
 * 5. ROUTE ACTIONS
 * ------------------------------------------------------------------------- */
$method = $_SERVER['REQUEST_METHOD'] ?? 'GET';
$action = trim((string)($_GET['action'] ?? ''));

try {
    /* --- COMPANY LOGIN --- */
    if ($action === 'company_login' && $method === 'POST') {
        $body = readJsonBody();
        $cmpname = trim((string)($body['cmpname'] ?? ''));
        $password = (string)($body['password'] ?? '');

        if ($cmpname === '' || $password === '') {
            respond(['success' => false, 'error' => 'Company name and password are required.'], 400);
        }

        $stmt = $pdo->prepare(
            'SELECT cmpid, cmpname, yearname, fystart, password
             FROM cmpmain
             WHERE LOWER(TRIM(cmpname)) = LOWER(:cmpname)
             ORDER BY fystart DESC'
        );
        $stmt->execute([':cmpname' => $cmpname]);
        $rows = $stmt->fetchAll();

        $matched = [];
        foreach ($rows as $row) {
            $stored = (string)($row['password'] ?? '');
            if ($stored === '') {
                continue;
            }
            $info = password_get_info($stored);
            $isValid = ($info['algo'] !== null)
                ? password_verify($password, $stored)
                : ($cfg['allow_legacy_plaintext'] && hash_equals($stored, $password));
            if ($isValid) {
                $matched[] = [
                    'cmpid' => (int)$row['cmpid'],
                    'cmpname' => (string)$row['cmpname'],
                    'yearname' => (string)$row['yearname'],
                    'fystart' => substr((string)$row['fystart'], 0, 10),
                ];
            }
        }

        if (!$matched) {
            respond(['success' => false, 'error' => 'Invalid company name or password.'], 401);
        }

        $cmpids = array_column($matched, 'cmpid');
        $token = issueToken($cmpids, $matched[0]['cmpname'], $cfg['token_secret'], $cfg['token_ttl_seconds']);

        respond([
            'success' => true,
            'cmpname' => $matched[0]['cmpname'],
            'token' => $token,
            'years' => $matched,
        ]);
    }

    /* --- LIST ACCOUNTS --- */
    if ($action === 'list' && $method === 'GET') {
        $cmpid = (int)($_GET['cmpid'] ?? 0);
        requireCmpAccess($cmpid, $cfg);
        $accname = trim((string)($_GET['accname'] ?? ''));

        $sql = 'SELECT a.accid, a.accname, COALESCE(a.cityname, \'\') AS cityname,
                       COALESCE(a.description, \'\') AS description,
                       COALESCE(op.opening_amount, 0) AS opening_amount
                FROM accounts a
                LEFT JOIN (
                    SELECT cmpid, accid, SUM(amount) AS opening_amount
                    FROM transdetails
                    WHERE cmpid = :op_cmpid AND isopening = 1
                    GROUP BY cmpid, accid
                ) op ON op.cmpid = a.cmpid AND op.accid = a.accid
                WHERE a.cmpid = :cmpid';
        $params = [':op_cmpid' => $cmpid, ':cmpid' => $cmpid];

        if ($accname !== '') {
            $sql .= ' AND a.accname LIKE :accname';
            $params[':accname'] = '%' . $accname . '%';
        }
        $sql .= ' ORDER BY a.accname ASC';

        $stmt = $pdo->prepare($sql);
        $stmt->execute($params);
        $rows = $stmt->fetchAll();

        $data = array_map(static fn($r) => [
            'accid' => (int)$r['accid'],
            'accname' => (string)$r['accname'],
            'cityname' => (string)$r['cityname'],
            'description' => (string)$r['description'],
            'opening_amount' => (float)$r['opening_amount'],
        ], $rows);

        respond(['data' => $data]);
    }

    /* --- GET ACCOUNT --- */
    if ($action === 'get' && $method === 'GET') {
        $cmpid = (int)($_GET['cmpid'] ?? 0);
        $accid = (int)($_GET['accid'] ?? 0);
        requireCmpAccess($cmpid, $cfg);

        $stmt = $pdo->prepare(
            'SELECT a.accid, a.accname, COALESCE(a.cityname, \'\') AS cityname,
                    COALESCE(a.description, \'\') AS description,
                    COALESCE((
                        SELECT SUM(t.amount)
                        FROM transdetails t
                        WHERE t.cmpid = a.cmpid AND t.accid = a.accid AND t.isopening = 1
                    ), 0) AS opening_amount
             FROM accounts a
             WHERE a.cmpid = :cmpid AND a.accid = :accid
             LIMIT 1'
        );
        $stmt->execute([':cmpid' => $cmpid, ':accid' => $accid]);
        $row = $stmt->fetch();
        if (!$row) {
            respond(['success' => false, 'error' => 'Account not found.'], 404);
        }

        $signed = (float)$row['opening_amount'];
        respond([
            'accid' => (int)$row['accid'],
            'accname' => (string)$row['accname'],
            'cityname' => (string)$row['cityname'],
            'description' => (string)$row['description'],
            'amount' => abs($signed),
            'drcr' => $signed < 0 ? 'Cr' : 'Dr',
        ]);
    }

    /* --- SAVE ACCOUNT (ADD / EDIT) --- */
    if ($action === 'save' && $method === 'POST') {
        $body = readJsonBody();
        $cmpid = (int)($body['cmpid'] ?? 0);
        requireCmpAccess($cmpid, $cfg);
        $fystart = getFyStart($pdo, $cmpid);

        $mode = ($body['mode'] ?? 'add') === 'edit' ? 'edit' : 'add';
        $accid = (int)($body['accid'] ?? 0);
        $accname = trim((string)($body['accname'] ?? ''));
        $cityname = trim((string)($body['cityname'] ?? ''));
        $description = trim((string)($body['description'] ?? ''));
        $rawAmt = abs((float)($body['amount'] ?? 0));
        $drcr = ($body['drcr'] ?? 'Dr') === 'Cr' ? 'Cr' : 'Dr';
        $signed = $rawAmt < 0.005 ? 0.0 : ($drcr === 'Cr' ? -$rawAmt : $rawAmt);

        if ($accname === '') {
            respond(['success' => false, 'error' => 'Account name is required.'], 400);
        }

        $pdo->beginTransaction();
        if ($mode === 'add') {
            $ins = $pdo->prepare(
                'INSERT INTO accounts (accname, address, description, cityname, cmpid)
                 VALUES (:accname, \'\', :description, :cityname, :cmpid)'
            );
            $ins->execute([
                ':accname' => $accname,
                ':description' => $description,
                ':cityname' => $cityname,
                ':cmpid' => $cmpid,
            ]);
            $accid = (int)$pdo->lastInsertId();
        } else {
            assertAccountBelongs($pdo, $cmpid, $accid);
            $upd = $pdo->prepare(
                'UPDATE accounts
                 SET accname = :accname, cityname = :cityname, description = :description
                 WHERE cmpid = :cmpid AND accid = :accid'
            );
            $upd->execute([
                ':accname' => $accname,
                ':cityname' => $cityname,
                ':description' => $description,
                ':cmpid' => $cmpid,
                ':accid' => $accid,
            ]);
        }

        // Sync opening balance row (isopening = 1)
        $opStmt = $pdo->prepare(
            'SELECT transid FROM transdetails WHERE cmpid = :cmpid AND accid = :accid AND isopening = 1 LIMIT 1'
        );
        $opStmt->execute([':cmpid' => $cmpid, ':accid' => $accid]);
        $opId = $opStmt->fetchColumn();

        if ($opId) {
            if (abs($signed) < 0.005) {
                $delOp = $pdo->prepare('DELETE FROM transdetails WHERE cmpid = :cmpid AND transid = :transid AND isopening = 1');
                $delOp->execute([':cmpid' => $cmpid, ':transid' => (int)$opId]);
            } else {
                $updOp = $pdo->prepare(
                    'UPDATE transdetails SET amount = :amount, transdate = :transdate
                     WHERE cmpid = :cmpid AND transid = :transid AND isopening = 1'
                );
                $updOp->execute([
                    ':amount' => $signed,
                    ':transdate' => $fystart,
                    ':cmpid' => $cmpid,
                    ':transid' => (int)$opId,
                ]);
            }
        } elseif (abs($signed) >= 0.005) {
            $insOp = $pdo->prepare(
                'INSERT INTO transdetails (accid, transdate, vouchno, description, amount, isopening, vouchtype, cmpid)
                 VALUES (:accid, :transdate, :vouchno, \'Opening Balance\', :amount, 1, 1, :cmpid)'
            );
            $insOp->execute([
                ':accid' => $accid,
                ':transdate' => $fystart,
                ':vouchno' => 'OP-' . $accid,
                ':amount' => $signed,
                ':cmpid' => $cmpid,
            ]);
        }

        $pdo->commit();
        respond(['success' => true, 'accid' => $accid]);
    }

    /* --- DELETE ACCOUNT --- */
    if ($action === 'delete' && $method === 'POST') {
        $body = readJsonBody();
        $cmpid = (int)($body['cmpid'] ?? 0);
        $accid = (int)($body['accid'] ?? 0);
        requireCmpAccess($cmpid, $cfg);
        assertAccountBelongs($pdo, $cmpid, $accid);

        $pdo->beginTransaction();
        $pdo->prepare('DELETE FROM transdetails WHERE cmpid = :cmpid AND accid = :accid')
            ->execute([':cmpid' => $cmpid, ':accid' => $accid]);
        $pdo->prepare('DELETE FROM accounts WHERE cmpid = :cmpid AND accid = :accid')
            ->execute([':cmpid' => $cmpid, ':accid' => $accid]);
        $pdo->commit();

        respond(['success' => true]);
    }

    /* --- SAVE VOUCHER --- */
    if ($action === 'save_voucher' && $method === 'POST') {
        $body = readJsonBody();
        $cmpid = (int)($body['cmpid'] ?? 0);
        $accid = (int)($body['accid'] ?? 0);
        requireCmpAccess($cmpid, $cfg);
        assertAccountBelongs($pdo, $cmpid, $accid);
        $fystart = getFyStart($pdo, $cmpid);

        $transdate = substr(trim((string)($body['transdate'] ?? '')), 0, 10);
        $vouchtype = (int)($body['vouchtype'] ?? 1);
        $vouchno = trim((string)($body['vouchno'] ?? ''));
        $description = trim((string)($body['description'] ?? ''));
        $amount = (float)($body['amount'] ?? 0);

        if (!in_array($vouchtype, [1, 2, 3, 4, 5], true)) {
            respond(['success' => false, 'error' => 'Invalid voucher type.'], 400);
        }
        if (!isValidIsoDate($transdate) || $transdate < $fystart) {
            respond(['success' => false, 'error' => "Voucher date must be on or after {$fystart}."], 400);
        }
        if (abs($amount) < 0.005) {
            respond(['success' => false, 'error' => 'Amount must be greater than zero.'], 400);
        }

        $amount = enforceVoucherAmountRule($vouchtype, $amount);

        $stmt = $pdo->prepare(
            'INSERT INTO transdetails (accid, transdate, vouchno, description, amount, isopening, vouchtype, cmpid)
             VALUES (:accid, :transdate, :vouchno, :description, :amount, 0, :vouchtype, :cmpid)'
        );
        $stmt->execute([
            ':accid' => $accid,
            ':transdate' => $transdate,
            ':vouchno' => $vouchno,
            ':description' => $description,
            ':amount' => $amount,
            ':vouchtype' => $vouchtype,
            ':cmpid' => $cmpid,
        ]);

        respond(['success' => true, 'transid' => (int)$pdo->lastInsertId()]);
    }

    /* --- GET VOUCHER --- */
    if ($action === 'get_voucher' && $method === 'GET') {
        $cmpid = (int)($_GET['cmpid'] ?? 0);
        $accid = (int)($_GET['accid'] ?? 0);
        $transid = (int)($_GET['transid'] ?? 0);
        requireCmpAccess($cmpid, $cfg);

        $stmt = $pdo->prepare(
            'SELECT transid, accid, transdate, COALESCE(vouchno, \'\') AS vouchno,
                    COALESCE(description, \'\') AS description, amount, isopening, vouchtype
             FROM transdetails
             WHERE cmpid = :cmpid AND accid = :accid AND transid = :transid
             LIMIT 1'
        );
        $stmt->execute([':cmpid' => $cmpid, ':accid' => $accid, ':transid' => $transid]);
        $row = $stmt->fetch();
        if (!$row) {
            respond(['success' => false, 'error' => 'Voucher not found.'], 404);
        }
        $row['transid'] = (int)$row['transid'];
        $row['accid'] = (int)$row['accid'];
        $row['amount'] = (float)$row['amount'];
        $row['isopening'] = (int)$row['isopening'];
        $row['vouchtype'] = (int)$row['vouchtype'];
        respond($row);
    }

    /* --- UPDATE VOUCHER --- */
    if ($action === 'update_voucher' && $method === 'POST') {
        $body = readJsonBody();
        $cmpid = (int)($body['cmpid'] ?? 0);
        $accid = (int)($body['accid'] ?? 0);
        $transid = (int)($body['transid'] ?? 0);
        requireCmpAccess($cmpid, $cfg);
        $fystart = getFyStart($pdo, $cmpid);

        $check = $pdo->prepare(
            'SELECT isopening FROM transdetails WHERE cmpid = :cmpid AND accid = :accid AND transid = :transid LIMIT 1'
        );
        $check->execute([':cmpid' => $cmpid, ':accid' => $accid, ':transid' => $transid]);
        $existing = $check->fetch();
        if (!$existing) {
            respond(['success' => false, 'error' => 'Voucher not found.'], 404);
        }
        if ((int)$existing['isopening'] === 1) {
            respond(['success' => false, 'error' => 'Opening balance rows are locked. Edit from Accounts.'], 403);
        }

        $transdate = substr(trim((string)($body['transdate'] ?? '')), 0, 10);
        $vouchtype = (int)($body['vouchtype'] ?? 1);
        $vouchno = trim((string)($body['vouchno'] ?? ''));
        $description = trim((string)($body['description'] ?? ''));
        $amount = (float)($body['amount'] ?? 0);

        if (!in_array($vouchtype, [1, 2, 3, 4, 5], true)) {
            respond(['success' => false, 'error' => 'Invalid voucher type.'], 400);
        }
        if (!isValidIsoDate($transdate) || $transdate < $fystart) {
            respond(['success' => false, 'error' => "Voucher date must be on or after {$fystart}."], 400);
        }
        if (abs($amount) < 0.005) {
            respond(['success' => false, 'error' => 'Amount must be greater than zero.'], 400);
        }

        $amount = enforceVoucherAmountRule($vouchtype, $amount);

        $upd = $pdo->prepare(
            'UPDATE transdetails
             SET transdate = :transdate, vouchtype = :vouchtype, vouchno = :vouchno,
                 description = :description, amount = :amount
             WHERE cmpid = :cmpid AND accid = :accid AND transid = :transid AND isopening = 0'
        );
        $upd->execute([
            ':transdate' => $transdate,
            ':vouchtype' => $vouchtype,
            ':vouchno' => $vouchno,
            ':description' => $description,
            ':amount' => $amount,
            ':cmpid' => $cmpid,
            ':accid' => $accid,
            ':transid' => $transid,
        ]);

        respond(['success' => true]);
    }

    /* --- DELETE VOUCHER --- */
    if ($action === 'delete_voucher' && $method === 'POST') {
        $body = readJsonBody();
        $cmpid = (int)($body['cmpid'] ?? 0);
        $accid = (int)($body['accid'] ?? 0);
        $transid = (int)($body['transid'] ?? 0);
        requireCmpAccess($cmpid, $cfg);

        $check = $pdo->prepare(
            'SELECT isopening FROM transdetails WHERE cmpid = :cmpid AND accid = :accid AND transid = :transid LIMIT 1'
        );
        $check->execute([':cmpid' => $cmpid, ':accid' => $accid, ':transid' => $transid]);
        $existing = $check->fetch();
        if (!$existing) {
            respond(['success' => false, 'error' => 'Voucher not found.'], 404);
        }
        if ((int)$existing['isopening'] === 1) {
            respond(['success' => false, 'error' => 'Opening balance rows are locked.'], 403);
        }

        $del = $pdo->prepare(
            'DELETE FROM transdetails WHERE cmpid = :cmpid AND accid = :accid AND transid = :transid AND isopening = 0'
        );
        $del->execute([':cmpid' => $cmpid, ':accid' => $accid, ':transid' => $transid]);

        respond(['success' => true]);
    }

    /* --- REPORT: ACCOUNT LEDGER --- */
    if ($action === 'report_ledger' && $method === 'GET') {
        $cmpid = (int)($_GET['cmpid'] ?? 0);
        $accid = (int)($_GET['accid'] ?? 0);
        requireCmpAccess($cmpid, $cfg);
        assertAccountBelongs($pdo, $cmpid, $accid);

        $stmt = $pdo->prepare(
            'SELECT transid, isopening, transdate, COALESCE(vouchno, \'\') AS vouchno,
                    vouchtype, COALESCE(description, \'\') AS description, amount
             FROM transdetails
             WHERE cmpid = :cmpid AND accid = :accid
             ORDER BY isopening DESC, transdate ASC, transid ASC'
        );
        $stmt->execute([':cmpid' => $cmpid, ':accid' => $accid]);
        $rows = $stmt->fetchAll();

        $closing = 0.0;
        $entries = [];
        foreach ($rows as $r) {
            $amt = (float)$r['amount'];
            $closing += $amt;
            $entries[] = [
                'transid' => (int)$r['transid'],
                'isopening' => (int)$r['isopening'],
                'transdate' => substr((string)$r['transdate'], 0, 10),
                'vouchno' => (string)$r['vouchno'],
                'vouchtype' => (int)$r['vouchtype'],
                'description' => (string)$r['description'],
                'amount' => $amt,
            ];
        }

        respond([
            'closing_balance' => round($closing, 2),
            'entries' => $entries,
        ]);
    }

    /* --- REPORT: RECEIVABLE / PAYABLES --- */
    if (($action === 'report_receivable' || $action === 'report_payables') && $method === 'GET') {
        $cmpid = (int)($_GET['cmpid'] ?? 0);
        requireCmpAccess($cmpid, $cfg);
        $isRec = $action === 'report_receivable';

        $having = $isRec ? 'HAVING balance > 0.004' : 'HAVING balance < -0.004';
        $order = $isRec ? 'ORDER BY balance DESC' : 'ORDER BY balance ASC';

        $stmt = $pdo->prepare(
            "SELECT a.accid, a.accname, COALESCE(a.cityname, '') AS cityname,
                    ROUND(COALESCE(SUM(t.amount), 0), 2) AS balance
             FROM accounts a
             LEFT JOIN transdetails t ON t.cmpid = a.cmpid AND t.accid = a.accid
             WHERE a.cmpid = :cmpid
             GROUP BY a.accid, a.accname, a.cityname
             {$having}
             {$order}"
        );
        $stmt->execute([':cmpid' => $cmpid]);
        $rows = $stmt->fetchAll();

        $data = array_map(static fn($r) => [
            'accid' => (int)$r['accid'],
            'accname' => (string)$r['accname'],
            'cityname' => (string)$r['cityname'],
            'balance' => (float)$r['balance'],
        ], $rows);

        respond(['data' => $data]);
    }

    respond(['success' => false, 'error' => 'Unknown API action.'], 404);
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    respond(['success' => false, 'error' => 'An unexpected server error occurred.'], 500);
}
