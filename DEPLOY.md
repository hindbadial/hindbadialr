# Deploying Hind Acc 10.0 to cPanel (`https://a.dnk.co.in/`)

No npm build is required. The frontend is a single self-contained `index.html` file and the backend is a single `api.php` file.

## 1. MySQL Schema Reference

Run this in **phpMyAdmin** inside your cPanel database if the tables do not already exist:

```sql
CREATE TABLE IF NOT EXISTS cmpmain (
  cmpid INT AUTO_INCREMENT PRIMARY KEY,
  cmpname VARCHAR(150) NOT NULL,
  yearname VARCHAR(50) NOT NULL,
  fystart DATE NOT NULL,
  password VARCHAR(255) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS accounts (
  accid INT AUTO_INCREMENT PRIMARY KEY,
  accname VARCHAR(150) NOT NULL,
  address VARCHAR(255) DEFAULT '',
  description VARCHAR(500) DEFAULT '',
  cityname VARCHAR(100) DEFAULT '',
  cmpid INT NOT NULL,
  INDEX idx_accounts_cmp (cmpid, accname)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS transdetails (
  transid INT AUTO_INCREMENT PRIMARY KEY,
  accid INT NOT NULL,
  transdate DATE NOT NULL,
  vouchno VARCHAR(50) DEFAULT '',
  description VARCHAR(500) DEFAULT '',
  amount DECIMAL(14,2) NOT NULL DEFAULT 0.00,
  isopening TINYINT(1) NOT NULL DEFAULT 0,
  vouchtype TINYINT NOT NULL DEFAULT 1,
  cmpid INT NOT NULL,
  INDEX idx_trans_cmp_acc (cmpid, accid, isopening, transdate)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

### Storing Hashed Company Passwords

`api.php` verifies passwords using PHP `password_verify()`. To generate a secure bcrypt hash for a company password (run once via cPanel Terminal or a temporary script that you delete immediately after):

```bash
php -r "echo password_hash('YourStrongPassword', PASSWORD_BCRYPT) . PHP_EOL;"
```

Update `cmpmain.password` with the generated hash.

## 2. Upload Backend Configuration (Outside `public_html`)

In **cPanel → File Manager**, create `/home/YOUR_USER/hindacc_config.php` **one folder above `public_html`** (so it is never publicly downloadable):

```php
<?php
return [
    'db_host' => 'localhost',
    'db_name' => 'your_cpanel_dbname',
    'db_user' => 'your_cpanel_dbuser',
    'db_pass' => 'your_strong_db_password',
    'token_secret' => 'replace-with-64-random-hex-chars',
    'allowed_origins' => ['https://a.dnk.co.in'],
    'require_auth_token' => true,
    'token_ttl_seconds' => 43200,
];
```

Generate `token_secret` with `openssl rand -hex 32`.

## 3. Upload `index.html` and `api.php`

Upload both files into the document root of `a.dnk.co.in` (e.g., `/home/YOUR_USER/a.dnk.co.in/` or `/home/YOUR_USER/public_html/`):

- `index.html` → `https://a.dnk.co.in/index.html`
- `api.php` → `https://a.dnk.co.in/api.php`

Set file permissions to `0644`.

## 4. Enable Live API in the App

1. Open `https://a.dnk.co.in/`.
2. On the login card (or inside the top-right Settings icon), switch from **Preview Mode** to **Live API**.
3. Confirm the endpoint URL is `https://a.dnk.co.in/api.php`.
4. Sign in with your company name and password.

## 5. Sign Convention & Voucher Rules

- Positive `amount` (`> 0`) = **Dr** (Debit / Receivable)
- Negative `amount` (`< 0`) = **Cr** (Credit / Payable)
- Voucher types: `1` Adjustment, `2` Cash, `3` Bank, `4` Sale (locked to **Dr**), `5` Purchase (locked to **Cr**)
- Dates must be on or after `cmpmain.fystart` (enforced on both client and server)
- Opening balance rows (`isopening = 1`) are locked in Account Ledger and managed from Accounts CRUD.

## 6. Apache `Authorization` Header Note

Some cPanel Apache/FastCGI setups strip the `Authorization` header. Add these two lines to `.htaccess` inside the `a.dnk.co.in` folder so Bearer tokens always reach `api.php`:

```apache
RewriteEngine On
RewriteCond %{HTTP:Authorization} ^(.*)
RewriteRule .* - [e=HTTP_AUTHORIZATION:%1]
```
