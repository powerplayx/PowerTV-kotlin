<?php
declare(strict_types=1);

// The merged channel catalogue is large (~40k channels, 21 MB JSON).
@ini_set('memory_limit', '1024M');

/**
 * PowerTV web player (v3)
 * Loads channels from channels.m3u8 and plays them in the browser with hls.js.
 * Single file: PHP parses the playlist and embeds the channel data as JSON.
 */

$pwSource = __DIR__ . '/channels.m3u8';

$PW_COUNTRY_NAMES = [
    'AE' => 'United Arab Emirates', 'AF' => 'Afghanistan', 'AL' => 'Albania',
    'AM' => 'Armenia', 'AR' => 'Argentina', 'AT' => 'Austria', 'AU' => 'Australia',
    'BB' => 'Barbados', 'BE' => 'Belgium', 'BG' => 'Bulgaria', 'BO' => 'Bolivia',
    'BR' => 'Brazil', 'CA' => 'Canada', 'CD' => 'DR Congo', 'CH' => 'Switzerland',
    'CI' => "Côte d'Ivoire", 'CL' => 'Chile', 'CM' => 'Cameroon', 'CN' => 'China',
    'CO' => 'Colombia', 'CR' => 'Costa Rica', 'CY' => 'Cyprus', 'CZ' => 'Czechia',
    'DE' => 'Germany', 'EG' => 'Egypt', 'ES' => 'Spain', 'FI' => 'Finland',
    'FR' => 'France', 'GE' => 'Georgia', 'GM' => 'Gambia', 'GP' => 'Guadeloupe',
    'GR' => 'Greece', 'HT' => 'Haiti', 'HU' => 'Hungary', 'ID' => 'Indonesia',
    'IL' => 'Israel', 'IN' => 'India', 'INT' => 'International', 'IQ' => 'Iraq',
    'IR' => 'Iran', 'IT' => 'Italy', 'JO' => 'Jordan', 'JP' => 'Japan',
    'KG' => 'Kyrgyzstan', 'KR' => 'South Korea', 'KZ' => 'Kazakhstan',
    'LB' => 'Lebanon', 'LU' => 'Luxembourg', 'MK' => 'North Macedonia',
    'MX' => 'Mexico', 'NL' => 'Netherlands', 'OM' => 'Oman', 'PA' => 'Panama',
    'PE' => 'Peru', 'PK' => 'Pakistan', 'PL' => 'Poland', 'PS' => 'Palestine',
    'PT' => 'Portugal', 'QA' => 'Qatar', 'RU' => 'Russia', 'RW' => 'Rwanda',
    'SA' => 'Saudi Arabia', 'SE' => 'Sweden', 'SG' => 'Singapore', 'SK' => 'Slovakia',
    'SY' => 'Syria', 'TH' => 'Thailand', 'TJ' => 'Tajikistan', 'TM' => 'Turkmenistan',
    'TR' => 'Türkiye', 'TW' => 'Taiwan', 'TZ' => 'Tanzania', 'UA' => 'Ukraine',
    'UK' => 'United Kingdom', 'UNSORTED' => 'Unsorted', 'US' => 'United States',
    'VE' => 'Venezuela', 'VN' => 'Vietnam',
];

$PW_CATEGORY_LABELS = [
    'general' => 'General', 'news' => 'News', 'sports' => 'Sports',
    'movies' => 'Movies', 'kids' => 'Kids', 'music' => 'Music', 'radio' => 'Radio',
    'orbit-tv' => 'Orbit-TV',
    'framelack' => 'Framelack',
    'worldstvmobile' => 'World TV Mobile',
    'manual' => 'Manual',
    'religious' => 'Religious', 'documentary' => 'Documentary',
    'entertainment' => 'Entertainment', 'shopping' => 'Shopping',
    'adult' => 'Adult', 'education' => 'Education', 'travel' => 'Travel',
    'weather' => 'Weather', 'business' => 'Business', 'local' => 'Local',
    'legislative' => 'Legislative', 'lifestyle' => 'Lifestyle',
    'international' => 'International',
];

function pw_flag(string $code): string
{
    $code = strtoupper(trim($code));
    if ($code === 'UK') {
        $code = 'GB';
    }
    if ($code === 'INT' || $code === 'UNSORTED' || !preg_match('/^[A-Z]{2}$/', $code)) {
        return '🌐';
    }
    $out = '';
    for ($i = 0; $i < 2; $i++) {
        $cp = 0x1F1E6 + (ord($code[$i]) - 65);
        $out .= chr(0xF0 | ($cp >> 18))
            . chr(0x80 | (($cp >> 12) & 0x3F))
            . chr(0x80 | (($cp >> 6) & 0x3F))
            . chr(0x80 | ($cp & 0x3F));
    }
    return $out;
}

function pw_country_name(string $code): string
{
    global $PW_COUNTRY_NAMES;
    $code = strtoupper(trim($code));
    return isset($PW_COUNTRY_NAMES[$code]) ? $PW_COUNTRY_NAMES[$code] : ($code !== '' ? $code : 'Unknown');
}

function pw_parse_extinf(string $line): array
{
    $body = substr($line, 8); // strip "#EXTINF:"
    $attrs = [];
    if (preg_match_all('/([A-Za-z0-9_-]+)="([^"]*)"/', $body, $m, PREG_SET_ORDER)) {
        foreach ($m as $pair) {
            $attrs[strtolower($pair[1])] = $pair[2];
        }
    }

    // Display name is the text after the first comma that is outside quotes.
    $name = '';
    $inQuotes = false;
    $len = strlen($body);
    for ($i = 0; $i < $len; $i++) {
        $ch = $body[$i];
        if ($ch === '"') {
            $inQuotes = !$inQuotes;
        } elseif ($ch === ',' && !$inQuotes) {
            $name = trim(substr($body, $i + 1));
            break;
        }
    }
    return [$attrs, $name];
}

function pw_category(string $name, string $group): string
{
    global $PW_CATEGORY_LABELS;
    $groupMap = [
        'religious' => 'religious', 'local' => 'local', 'news' => 'news',
        'music' => 'music', 'xxx' => 'adult', 'sport' => 'sports',
        'sports' => 'sports', 'general' => 'general', 'business' => 'business',
        'entertainment' => 'entertainment', 'legislative' => 'legislative',
        'shop' => 'shopping', 'shopping' => 'shopping', 'education' => 'education',
        'lifestyle' => 'lifestyle', 'movies' => 'movies', 'movie' => 'movies',
        'travel' => 'travel', 'kids' => 'kids', 'documentary' => 'documentary',
        'weather' => 'weather', 'radio' => 'radio', 'manual' => 'manual',
    ];

    $g = strtolower(trim($group));
    if ($g !== '' && isset($groupMap[$g])) {
        return $groupMap[$g];
    }

    $n = function_exists('mb_strtolower') ? mb_strtolower($name, 'UTF-8') : strtolower($name);

    $rules = [
        'adult' => ['xxx', 'adult', 'erotic', 'porn', 'playboy', 'penthouse', 'hustler', 'brazzers', '18+'],
        'sports' => ['sport', 'football', 'soccer', 'futbol', 'fútbol', 'calcio', 'fussball', 'cricket', 'tennis', 'golf', 'racing', 'motogp', 'formula', 'nba', 'nfl', 'nhl', 'mlb', 'ufc', 'wwe', 'boxing', 'wrestling', 'olympic', 'arena', 'stadium', 'rugby', 'hockey', 'volleyball', 'badminton', 'billiards', 'darts', 'snooker', 'fight', 'espn', 'eurosport', 'dazn', 'bein', 'sky sport', 'liverpool', 'chelsea', 'barcelona', 'real madrid'],
        'news' => ['news', 'noticias', 'notícias', 'notizie', 'nouvelles', 'nachrichten', 'haber', 'actualidad', 'actualités', 'cnn', 'bbc', 'sky news', 'al jazeera', 'aljazeera', 'euronews', 'france 24', 'france24', 'deutsche welle', 'cgtn', 'ndtv', 'aaj tak', 'aajtak', 'republic', 'abp', 'times now', 'geo news', 'ary news', 'cnbc', 'bloomberg', 'press tv', 'i24', 'trt haber', 'anadolu', 'russia today', 'tagesschau', 'rai news', 'tgcom', 'rainews', 'novosti', 'новост', 'вести', '24h', '24 horas', 'telesur', 'tele sur'],
        'kids' => ['kid', 'kids', 'cartoon', 'baby', 'junior', 'nick', 'disney', 'boomerang', 'toon', 'niño', 'niños', 'enfant', 'kinder', 'spacetoon', 'majid', 'pogo', 'chutti', 'мульт', 'детск'],
        'movies' => ['movie', 'movies', 'film', 'cinema', 'ciné', 'cine', 'hbo', 'starz', 'cinemax', 'paramount', 'amc', 'syfy', 'thriller', 'box office', 'кино', 'фильм', 'película', 'pelicula', 'películas'],
        'music' => ['music', 'música', 'musica', 'musique', 'musik', 'mtv', 'vh1', 'vevo', 'radio', 'hits', 'dance', 'rock', 'pop', 'музык'],
        'religious' => ['religio', 'church', 'igreja', 'église', 'kirchen', 'god', 'jesus', 'christ', 'gospel', 'islam', 'quran', 'koran', 'sunnah', 'muslim', 'hindu', 'bhagavad', 'buddha', 'dhamma', 'jewish', 'torah', 'shalom', 'saint', 'catholic', 'vatican', 'ewtn', 'peace tv', 'islam channel', 'iqraa', 'risala', 'almajd', 'sat-7', 'daystar', 'tbn', 'церк', 'ислам', 'коран'],
        'documentary' => ['docu', 'documentary', 'documental', 'documentaire', 'dokumentation', 'discovery', 'nat geo', 'natgeo', 'national geographic', 'history', 'animal planet', 'science', 'smithsonian', 'curiosity', 'viasat explore', 'planeta', 'документ'],
        'education' => ['educat', 'learn', 'school', 'university', 'academy', 'knowledge', 'study'],
        'travel' => ['travel', 'voyage', 'reise', 'turismo', 'tourism', 'explorer', 'путешеств'],
        'weather' => ['weather', 'clima', 'météo', 'meteo', 'wetter', 'погода'],
        'business' => ['business', 'finance', 'market', 'econom', 'бизнес'],
        'shopping' => ['shop', 'teleshop', 'telemarket', 'qvc', 'hsn', 'jml', 'price', 'магазин'],
        'entertainment' => ['entertain', 'comedy', 'series', 'drama', 'reality', 'show', 'novela', 'telenovela', 'развлек'],
        'lifestyle' => ['lifestyle', 'food', 'cooking', 'home', 'garden', 'fashion', 'beauty', 'health', 'auto', 'motor'],
        'local' => ['local', 'community', 'city', 'municipal', 'regional'],
        'legislative' => ['legislative', 'parliament', 'senate', 'congress', 'council', 'government'],
    ];

    foreach ($rules as $cat => $keys) {
        foreach ($keys as $key) {
            if (mb_strpos($n, $key) !== false) {
                return $cat;
            }
        }
    }
    return 'general';
}


/* ------------------------------------------------------------------
 * Stream proxy (fallback for CDNs without CORS headers / mixed content)
 * ------------------------------------------------------------------ */
function pw_b64url_encode(string $value): string
{
    return rtrim(strtr(base64_encode($value), '+/', '-_'), '=');
}

function pw_b64url_decode(string $value): string
{
    $value = strtr($value, '-_', '+/');
    $pad = strlen($value) % 4;
    if ($pad > 0) {
        $value .= str_repeat('=', 4 - $pad);
    }
    $out = base64_decode($value, true);
    return $out === false ? '' : $out;
}

function pw_proxy_script(): string
{
    return isset($_SERVER['SCRIPT_NAME']) ? $_SERVER['SCRIPT_NAME'] : '/webplayer.php';
}

function pw_proxied_url(string $absolute): string
{
    return pw_proxy_script() . '?proxy=' . pw_b64url_encode($absolute);
}

function pw_host_is_public(string $host): bool
{
    $host = strtolower(trim($host, "[] \t\n\r\0\x0B"));
    if ($host === '' || $host === 'localhost' || preg_match('/\.(local|internal|localdomain|home|lan)$/', $host)) {
        return false;
    }
    $ips = [];
    if (filter_var($host, FILTER_VALIDATE_IP)) {
        $ips[] = $host;
    } else {
        $v4 = gethostbyname($host);
        if ($v4 !== $host) {
            $ips[] = $v4;
        }
        $v6 = @dns_get_record($host, DNS_AAAA);
        if (is_array($v6)) {
            foreach ($v6 as $rec) {
                if (!empty($rec['ipv6'])) {
                    $ips[] = $rec['ipv6'];
                }
            }
        }
    }
    if (count($ips) === 0) {
        return false;
    }
    foreach ($ips as $ip) {
        if (filter_var($ip, FILTER_VALIDATE_IP, FILTER_FLAG_NO_PRIV_RANGE | FILTER_FLAG_NO_RES_RANGE) === false) {
            return false;
        }
    }
    return true;
}

function pw_abs_url(string $rel, string $base): string
{
    $rel = trim($rel);
    if ($rel === '') {
        return $base;
    }
    if (preg_match('~^https?://~i', $rel)) {
        return $rel;
    }
    $b = parse_url($base);
    if ($b === false || empty($b['host'])) {
        return $rel;
    }
    $scheme = isset($b['scheme']) ? $b['scheme'] : 'http';
    $port = isset($b['port']) ? ':' . $b['port'] : '';
    $origin = $scheme . '://' . $b['host'] . $port;
    if (substr($rel, 0, 2) === '//') {
        return $scheme . ':' . $rel;
    }
    $basePath = isset($b['path']) ? $b['path'] : '/';
    $r = parse_url($rel);
    if ($r === false) {
        return $rel;
    }
    $path = isset($r['path']) ? $r['path'] : '';
    if ($path === '') {
        $out = $origin . $basePath;
        if (isset($r['query'])) {
            $out .= '?' . $r['query'];
        }
        if (isset($r['fragment'])) {
            $out .= '#' . $r['fragment'];
        }
        return $out;
    }
    if ($path[0] === '/') {
        $full = $path;
    } else {
        $slash = strrpos($basePath, '/');
        $dir = $slash === false ? '/' : substr($basePath, 0, $slash + 1);
        $full = $dir . $path;
    }
    $segments = [];
    foreach (explode('/', $full) as $seg) {
        if ($seg === '' || $seg === '.') {
            continue;
        }
        if ($seg === '..') {
            array_pop($segments);
            continue;
        }
        $segments[] = $seg;
    }
    $norm = '/' . implode('/', $segments);
    if (substr($full, -1) === '/') {
        $norm .= '/';
    }
    $out = $origin . $norm;
    if (isset($r['query'])) {
        $out .= '?' . $r['query'];
    }
    if (isset($r['fragment'])) {
        $out .= '#' . $r['fragment'];
    }
    return $out;
}

function pw_rewrite_manifest(string $body, string $base): string
{
    $lines = preg_split('/\r\n|\n|\r/', $body);
    if ($lines === false) {
        return $body;
    }
    foreach ($lines as $i => $line) {
        $t = trim($line);
        if ($t === '') {
            continue;
        }
        if ($t[0] === '#') {
            $lines[$i] = preg_replace_callback('/URI="([^"]+)"/i', static function (array $m) use ($base): string {
                return 'URI="' . pw_proxied_url(pw_abs_url($m[1], $base)) . '"';
            }, $line);
        } else {
            $lines[$i] = pw_proxied_url(pw_abs_url($t, $base));
        }
    }
    return implode("\n", $lines);
}

function pw_proxy(string $url): void
{
    $p = parse_url($url);
    if ($p === false || empty($p['host']) || empty($p['scheme'])
        || !in_array(strtolower($p['scheme']), ['http', 'https'], true)) {
        http_response_code(400);
        header('Content-Type: text/plain; charset=utf-8');
        echo 'Bad stream URL';
        return;
    }
    if (!pw_host_is_public($p['host'])) {
        http_response_code(403);
        header('Content-Type: text/plain; charset=utf-8');
        echo 'Blocked stream host';
        return;
    }

    $headers = [
        'User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36',
        'Accept: */*',
        'Referer: ' . strtolower($p['scheme']) . '://' . $p['host'] . '/',
    ];
    if (isset($_SERVER['HTTP_RANGE']) && $_SERVER['HTTP_RANGE'] !== '') {
        $headers[] = 'Range: ' . $_SERVER['HTTP_RANGE'];
    }

    $respHeaders = [];
    $ch = curl_init($url);
    curl_setopt_array($ch, [
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_FOLLOWLOCATION => true,
        CURLOPT_MAXREDIRS => 6,
        CURLOPT_CONNECTTIMEOUT => 8,
        CURLOPT_TIMEOUT => 30,
        CURLOPT_ENCODING => '',
        CURLOPT_HTTPHEADER => $headers,
        CURLOPT_SSL_VERIFYPEER => true,
        CURLOPT_SSL_VERIFYHOST => 2,
        CURLOPT_PROTOCOLS => CURLPROTO_HTTP | CURLPROTO_HTTPS,
        CURLOPT_REDIR_PROTOCOLS => CURLPROTO_HTTP | CURLPROTO_HTTPS,
        CURLOPT_MAXFILESIZE => 64 * 1024 * 1024,
        CURLOPT_HEADERFUNCTION => static function ($curl, string $line) use (&$respHeaders): int {
            $len = strlen($line);
            $pos = strpos($line, ':');
            if ($pos !== false) {
                $respHeaders[strtolower(trim(substr($line, 0, $pos)))] = trim(substr($line, $pos + 1));
            }
            return $len;
        },
    ]);
    $body = curl_exec($ch);
    $status = (int) curl_getinfo($ch, CURLINFO_RESPONSE_CODE);
    $ctype = (string) curl_getinfo($ch, CURLINFO_CONTENT_TYPE);
    $effective = (string) curl_getinfo($ch, CURLINFO_EFFECTIVE_URL);
    $err = curl_error($ch);
    curl_close($ch);

    if ($body === false || $status === 0) {
        http_response_code(502);
        header('Content-Type: text/plain; charset=utf-8');
        echo 'Upstream error: ' . $err;
        return;
    }
    if ($status >= 400) {
        http_response_code($status === 404 ? 404 : 502);
        header('Content-Type: text/plain; charset=utf-8');
        echo 'Upstream HTTP ' . $status;
        return;
    }

    $isManifest = stripos(ltrim($body), '#EXTM3U') === 0;
    if ($isManifest) {
        $body = pw_rewrite_manifest($body, $effective !== '' ? $effective : $url);
        header('Content-Type: application/vnd.apple.mpegurl; charset=utf-8');
        header('Cache-Control: no-store');
    } else {
        header('Content-Type: ' . ($ctype !== '' ? $ctype : 'application/octet-stream'));
        header('Cache-Control: public, max-age=30');
    }
    if ($status === 206 && isset($respHeaders['content-range'])) {
        http_response_code(206);
        header('Content-Range: ' . $respHeaders['content-range']);
    }
    header('Content-Length: ' . strlen($body));
    header('Access-Control-Allow-Origin: *');
    echo $body;
}

if (isset($_GET['proxy'])) {
    $pwProxyTarget = pw_b64url_decode((string) $_GET['proxy']);
    if ($pwProxyTarget === '') {
        http_response_code(400);
        echo 'Bad proxy request';
    } else {
        pw_proxy($pwProxyTarget);
    }
    exit;
}

function pw_channel_from_row(array $r): array {
    $channel = [
        'id' => $r['id'],
        'name' => $r['name'],
        'url' => $r['url'],
        'logo' => $r['logo'],
        'cat' => $r['cat'],
        'catName' => $r['cat_name'],
        'country' => $r['country'],
        'countryName' => $r['country_name'],
        'flag' => $r['flag'],
        'lang' => $r['lang'],
        'group' => $r['group_name'],
        'hd' => (bool) $r['hd'],
        'logoRemote' => $r['logo_remote'],
        'logoSource' => $r['logo_source'],
    ];
    $map = [
        'source' => 'source', 'page_url' => 'pageUrl', 'youtube_url' => 'youtubeUrl',
        'orbit_id' => 'orbitId', 'orbit_type' => 'orbitType', 'orbit_category' => 'orbitCategory',
        'web' => 'web', 'region' => 'region', 'epg' => 'epg',
        'famelack_id' => 'famelackId', 'famelack_kind' => 'famelackKind',
        'worldstv_id' => 'worldstvId', 'worldstv_categories' => 'worldstvCategories',
        'worldstv_category_names' => 'worldstvCategoryNames',
        'worldstv_network' => 'worldstvNetwork', 'worldstv_website' => 'worldstvWebsite',
        'worldstv_quality' => 'worldstvQuality', 'worldstv_feed' => 'worldstvFeed',
        'worldstv_stream_title' => 'worldstvStreamTitle',
    ];
    foreach ($map as $col => $key) {
        if (isset($r[$col]) && $r[$col] !== '') $channel[$key] = $r[$col];
    }
    if (!empty($r['youtube_urls'])) {
        $channel['youtubeUrls'] = array_values(array_filter(explode('|', $r['youtube_urls'])));
    }
    if (!empty($r['stream_urls'])) {
        $channel['streamUrls'] = array_values(array_filter(explode('|', $r['stream_urls'])));
    }
    if (!empty($r['is_geo_blocked'])) $channel['isGeoBlocked'] = true;
    if (!empty($r['worldstv_nsfw'])) $channel['worldstvNsfw'] = true;
    return $channel;
}

function pw_sqlite_json(string $dbPath, string $sql): ?array {
    if (!function_exists('shell_exec')) return null;
    $cmd = 'sqlite3 -readonly -json ' . escapeshellarg($dbPath) . ' ' . escapeshellarg($sql) . ' 2>/dev/null';
    $raw = @shell_exec($cmd);
    if (!is_string($raw) || trim($raw) === '') return [];
    $data = json_decode($raw, true);
    return is_array($data) ? $data : null;
}

// Web app manifest, served from PHP so the MIME type is right on any host.
// It gives the player a real icon when it is installed to a home screen and
// launched without browser chrome.
if (isset($_GET['manifest'])) {
    $pwManifest = [
        'name' => 'PowerTV — Web Player',
        'short_name' => 'PowerTV',
        'description' => 'Browse and watch a large catalogue of public IPTV and HLS channels in the browser.',
        'start_url' => '.',
        'scope' => '.',
        'display' => 'standalone',
        'display_override' => ['fullscreen', 'standalone'],
        'orientation' => 'any',
        'background_color' => '#06090d',
        'theme_color' => '#06090d',
        'categories' => ['entertainment', 'video'],
        'icons' => [
            ['src' => 'icons/icon-192.png', 'sizes' => '192x192', 'type' => 'image/png'],
            ['src' => 'icons/icon-512.png', 'sizes' => '512x512', 'type' => 'image/png'],
            ['src' => 'icons/icon-maskable-512.png', 'sizes' => '512x512', 'type' => 'image/png', 'purpose' => 'maskable'],
            ['src' => 'icons/icon.svg', 'sizes' => 'any', 'type' => 'image/svg+xml'],
        ],
    ];
    header('Content-Type: application/manifest+json; charset=utf-8');
    header('Cache-Control: public, max-age=3600');
    echo json_encode($pwManifest, JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT);
    exit;
}

$pwDbSource = __DIR__ . '/powertv-channels.sqlite';
$pwWantsJson = isset($_GET['json']);

if (!$pwWantsJson) {
    // Send the page shell immediately. The catalogue is ~22 MB, so it is served
    // separately (?json=1&js=1) and the browser paints a loading screen instead
    // of staying black until every byte has arrived.
    $error = null;
    if (!is_readable($pwDbSource) && !is_readable($pwSource)) {
        $error = 'No channel catalogue found next to index.php.';
    }
    header('Content-Type: text/html; charset=utf-8');
    header('Cache-Control: no-store, no-cache, must-revalidate, max-age=0');
    header('Pragma: no-cache');
    header('X-Content-Type-Options: nosniff');
} else {
    $channels = [];
    $error = null;
    $pwLoadedDb = false;
    $pwCountryMeta = [];

    // Cheap validator: a repeat visit revalidates to a 304 instead of rebuilding 22 MB.
    $pwStampFile = is_readable($pwDbSource) ? $pwDbSource : (is_readable($pwSource) ? $pwSource : null);
    if ($pwStampFile !== null) {
        $pwEtag = '"' . md5($pwStampFile . '|' . filemtime($pwStampFile) . '|' . filesize($pwStampFile)
            . '|' . (isset($_GET['js']) ? 'js' : 'json')) . '"';
        header('Vary: Accept-Encoding');
        header('ETag: ' . $pwEtag);
        header('Cache-Control: private, max-age=0, must-revalidate');
        $pwIfNoneMatch = isset($_SERVER['HTTP_IF_NONE_MATCH']) ? trim((string) $_SERVER['HTTP_IF_NONE_MATCH']) : '';
        if ($pwIfNoneMatch !== '' && $pwIfNoneMatch === $pwEtag) {
            http_response_code(304);
            exit;
        }
    }

if (!(defined('PW_FORCE_M3U8') && PW_FORCE_M3U8) && is_readable($pwDbSource)) {
    $pwRows = null;
    $pwCountryRows = null;
    $pwDrivers = class_exists('PDO') ? PDO::getAvailableDrivers() : [];
    if (in_array('sqlite', $pwDrivers, true)) {
        try {
            $pwDb = new PDO('sqlite:' . $pwDbSource);
            $pwDb->setAttribute(PDO::ATTR_ERRMODE, PDO::ERRMODE_EXCEPTION);
            $pwDb->setAttribute(PDO::ATTR_DEFAULT_FETCH_MODE, PDO::FETCH_ASSOC);
            $pwRows = $pwDb->query('SELECT * FROM channels')->fetchAll();
            $pwCountryRows = $pwDb->query('SELECT code, name, flag FROM countries')->fetchAll();
            $pwDb = null;
        } catch (Throwable $e) {
            $pwRows = null;
        }
    }
    if ($pwRows === null) {
        $pwRows = pw_sqlite_json($pwDbSource, 'SELECT * FROM channels');
        $pwCountryRows = pw_sqlite_json($pwDbSource, 'SELECT code, name, flag FROM countries');
    }
    if (is_array($pwRows) && count($pwRows) > 0) {
        foreach ($pwRows as $pwRow) {
            $channels[] = pw_channel_from_row($pwRow);
        }
        foreach (is_array($pwCountryRows) ? $pwCountryRows : [] as $pwCountry) {
            if (isset($pwCountry['code'])) {
                $pwCountryMeta[(string) $pwCountry['code']] = $pwCountry;
            }
        }
        $pwLoadedDb = true;
    } else {
        $error = 'powertv-channels.sqlite could not be read (install pdo_sqlite or sqlite3).';
    }
}

if (!$pwLoadedDb) {
if (!is_readable($pwSource)) {
    $error = 'channels.m3u8 was not found next to webplayer.php.';
} else {
    $lines = file($pwSource, FILE_IGNORE_NEW_LINES);
    if ($lines === false) {
        $error = 'channels.m3u8 could not be read.';
    } else {
        $pending = null;
        $nextId = 0;
        foreach ($lines as $raw) {
            $line = trim((string) $raw);
            if ($line === '') {
                continue;
            }
            if (stripos($line, '#EXTINF') === 0) {
                $pending = pw_parse_extinf($line);
                continue;
            }
            if ($line[0] === '#' || !preg_match('~^https?://~i', $line)) {
                continue;
            }

            $attrs = $pending !== null ? $pending[0] : [];
            $display = $pending !== null ? $pending[1] : '';
            $pending = null;

            $name = $display !== '' ? $display : (isset($attrs['tvg-name']) ? $attrs['tvg-name'] : '');
            $name = trim((string) preg_replace('/\s+/u', ' ', $name));
            if ($name === '') {
                $name = 'Channel ' . ($nextId + 1);
            }
            if (function_exists('mb_substr')) {
                $name = mb_substr($name, 0, 120, 'UTF-8');
            }

            $country = strtoupper(trim(isset($attrs['tvg-country']) ? $attrs['tvg-country'] : ''));
            if ($country === '') {
                $country = 'UNSORTED';
            }
            $group = trim(isset($attrs['group-title']) ? $attrs['group-title'] : '');
            $logo = trim(isset($attrs['tvg-logo']) ? $attrs['tvg-logo'] : '');
            if (!preg_match('~^https?://~i', $logo)) {
                $logo = '';
            }

            $lang = trim(isset($attrs['tvg-language']) ? $attrs['tvg-language'] : '');
            $lang = str_replace(
                ['Modern Greek (1453-)', 'Chinese;Mandarin Chinese'],
                ['Greek', 'Chinese'],
                $lang
            );

            $cat = pw_category($name, $group);
            $hd = (bool) preg_match('/(?:\b(?:FHD|UHD|4K|8K)\b|\[(?:FHD|UHD|HD)\]|\bHD\b)/iu', $name);

            $channels[] = [
                'id' => $nextId,
                'name' => $name,
                'url' => $line,
                'logo' => $logo,
                'cat' => $cat,
                'catName' => $PW_CATEGORY_LABELS[$cat],
                'country' => $country,
                'countryName' => pw_country_name($country),
                'flag' => pw_flag($country),
                'lang' => $lang,
                'group' => $group,
                'hd' => $hd,
            ];
            $nextId++;
        }
    }
}
}

$catCounts = [];
$countryCounts = [];
foreach ($channels as $channel) {
    $catCounts[$channel['cat']] = ($catCounts[$channel['cat']] ?? 0) + 1;
    $countryCounts[$channel['country']] = ($countryCounts[$channel['country']] ?? 0) + 1;
}

$categories = [];
foreach ($catCounts as $key => $count) {
    if (isset($PW_CATEGORY_LABELS[$key])) {
        $categories[] = ['key' => $key, 'label' => $PW_CATEGORY_LABELS[$key], 'count' => $count];
    }
}
usort($categories, static function (array $a, array $b): int {
    return strcasecmp($a['label'], $b['label']);
});

$countries = [];
foreach ($countryCounts as $code => $count) {
    $meta = $pwCountryMeta[$code] ?? null;
    $countries[] = [
        'code' => $code,
        'name' => ($meta !== null && !empty($meta['name'])) ? $meta['name'] : pw_country_name($code),
        'flag' => ($meta !== null && !empty($meta['flag'])) ? $meta['flag'] : pw_flag($code),
        'count' => $count,
    ];
}
usort($countries, static function (array $a, array $b): int {
    return strcasecmp($a['name'], $b['name']);
});

$pwCountryCodes = array_column($countries, 'code');
$pwGeoCountry = '';
foreach (['HTTP_CF_IPCOUNTRY', 'HTTP_X_GEO_COUNTRY', 'HTTP_GEOIP_COUNTRY_CODE', 'HTTP_X_COUNTRY_CODE'] as $geoHeader) {
    if (empty($_SERVER[$geoHeader])) {
        continue;
    }
    $candidate = strtoupper(trim((string) $_SERVER[$geoHeader]));
    if ($candidate === 'GB') {
        $candidate = 'UK';
    }
    if (preg_match('/^[A-Z]{2}$/', $candidate) && in_array($candidate, $pwCountryCodes, true)) {
        $pwGeoCountry = $candidate;
        break;
    }
}

$payload = [
    'channels' => $channels,
    'categories' => $categories,
    'countries' => $countries,
    'meta' => [
        'total' => count($channels),
        'countries' => count($countries),
        'source' => $pwLoadedDb ? 'powertv-channels.sqlite' : 'channels.m3u8',
        'generated' => gmdate('c'),
        'geoCountry' => $pwGeoCountry,
    ],
    'error' => $error,
];

$jsonFlags = JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES
    | JSON_HEX_TAG | JSON_HEX_AMP | JSON_HEX_APOS | JSON_HEX_QUOT
    | JSON_INVALID_UTF8_SUBSTITUTE;
$pwJson = json_encode($payload, $jsonFlags);
if ($pwJson === false) {
    $pwJson = '{"channels":[],"categories":[],"countries":[],"meta":{"total":0},"error":"Could not encode channel data."}';
}

    // ?js=1 wraps the payload as an executable script so the page can load it
    // with a plain <script src>; ?json=1 returns it as JSON for API use.
    $pwIsJs = isset($_GET['js']);
    $pwBody = $pwIsJs
        ? 'window.PW=' . $pwJson . ';window.PW.proxyBase=' . json_encode(pw_proxy_script(), JSON_UNESCAPED_SLASHES) . ';'
        : $pwJson;
    header('Content-Type: ' . ($pwIsJs ? 'application/javascript' : 'application/json') . '; charset=utf-8');
    $pwAccept = isset($_SERVER['HTTP_ACCEPT_ENCODING']) ? strtolower((string) $_SERVER['HTTP_ACCEPT_ENCODING']) : '';
    if ($pwAccept !== '' && strpos($pwAccept, 'gzip') !== false && function_exists('gzencode')) {
        $pwGz = gzencode($pwBody, 6);
        if ($pwGz !== false) {
            header('Content-Encoding: gzip');
            $pwBody = $pwGz;
        }
    }
    header('Content-Length: ' . strlen($pwBody));
    echo $pwBody;
    exit;
}
?>
<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<meta name="color-scheme" content="dark">
<meta name="theme-color" content="#06090d">
<link rel="icon" href="icons/favicon.ico" sizes="any">
<link rel="icon" href="icons/icon.svg" type="image/svg+xml">
<link rel="apple-touch-icon" href="icons/apple-touch-icon.png">
<link rel="manifest" href="?manifest=1">
<meta name="application-name" content="PowerTV">
<meta name="apple-mobile-web-app-title" content="PowerTV">
<meta name="apple-mobile-web-app-capable" content="yes">
<meta name="mobile-web-app-capable" content="yes">
<meta name="apple-mobile-web-app-status-bar-style" content="black-translucent">
<meta name="powertv-build" content="2026-12-11-sqlite">
<title>PowerTV — Web Player</title>
<style>
:root {
  --bg: #06090d;
  --panel: #0a1018;
  --panel-2: #0d1520;
  --edge: rgba(148, 163, 184, .14);
  --edge-strong: rgba(148, 163, 184, .26);
  --fg: #e8eef6;
  --muted: #93a4b8;
  --dim: #64748b;
  --accent: #5eead4;
  --accent-2: #38bdf8;
  --live: #fb7185;
  --danger: #f87171;
  --radius: 14px;
}
* { box-sizing: border-box; }
html, body { height: 100%; margin: 0; }
body {
  background: var(--bg);
  color: var(--fg);
  font-family: ui-sans-serif, system-ui, -apple-system, "Segoe UI", Roboto, "Noto Sans", Arial, sans-serif;
  font-size: 15px;
  line-height: 1.4;
  overflow: hidden;
  -webkit-font-smoothing: antialiased;
  text-rendering: optimizeLegibility;
}
button, input { font: inherit; color: inherit; }
button { border: 0; background: none; padding: 0; cursor: pointer; }
img { display: block; }
[hidden] { display: none !important; }
:focus { outline: none; }
:focus-visible { outline: 2px solid var(--accent); outline-offset: 2px; border-radius: 6px; }

.ico { width: 20px; height: 20px; display: block; fill: none; stroke: currentColor; stroke-width: 1.8; stroke-linecap: round; stroke-linejoin: round; }
.sprite { position: absolute; width: 0; height: 0; overflow: hidden; }

/* ---------- layout ---------- */
.app {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  height: 100vh;
  height: 100dvh;
}
.stage {
  position: relative;
  min-width: 0;
  height: 100%;
  overflow: hidden;
  background: #000;
}
#video {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: contain;
  background: #000;
}

/* ---------- stage overlays ---------- */
.nowbar {
  position: absolute;
  left: 20px;
  top: 18px;
  z-index: 4;
  display: flex;
  align-items: center;
  max-width: calc(100% - 150px);
  padding: 9px 14px 9px 11px;
  border-radius: var(--radius);
  background: rgba(5, 9, 14, .72);
  border: 1px solid rgba(148, 163, 184, .18);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  box-shadow: 0 12px 40px rgba(0, 0, 0, .35);
}
.live {
  display: inline-flex;
  align-items: center;
  flex: 0 0 auto;
  margin-right: 10px;
  padding: 3px 7px;
  border-radius: 5px;
  background: rgba(251, 113, 133, .12);
  border: 1px solid rgba(251, 113, 133, .32);
  color: #fecdd3;
  font-size: 9.5px;
  font-weight: 700;
  letter-spacing: .1em;
}
.live i {
  width: 5px;
  height: 5px;
  margin-right: 4px;
  border-radius: 50%;
  background: var(--live);
  animation: pulse 1.8s ease-in-out infinite;
}
@keyframes pulse { 0%, 100% { opacity: 1; } 50% { opacity: .35; } }
.now-cat {
  display: inline-flex;
  align-items: center;
  flex: 0 0 auto;
  margin-right: 8px;
  color: var(--cat, var(--accent));
}
.now-cat .ico { width: 17px; height: 17px; }
.now-cat-label {
  margin-left: 4px;
  font-size: 11px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: .05em;
  color: var(--muted);
}
.now-name {
  min-width: 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 13.5px;
  font-weight: 650;
}
.now-meta {
  flex: 0 1 auto;
  min-width: 0;
  margin-left: 9px;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 11.5px;
  color: var(--muted);
}

.controls {
  position: absolute;
  left: 50%;
  bottom: 20px;
  transform: translateX(-50%);
  z-index: 4;
  display: flex;
  align-items: center;
  padding: 7px;
  border-radius: 16px;
  background: rgba(5, 9, 14, .72);
  border: 1px solid rgba(148, 163, 184, .18);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  box-shadow: 0 12px 40px rgba(0, 0, 0, .35);
}
.ctl {
  width: 42px;
  height: 42px;
  display: grid;
  place-items: center;
  border-radius: 12px;
  color: #cbd5e1;
  transition: background .15s, color .15s;
}
.ctl + .ctl { margin-left: 2px; }
.ctl:hover { background: rgba(148, 163, 184, .16); color: #fff; }
.ctl.primary { color: #06121a; background: var(--accent); }
.ctl.primary:hover { background: #8ff5e6; }
.ctl.primary .ico { stroke-width: 2.2; }
.ctl.focused {
  background: rgba(94, 234, 212, .2);
  color: #fff;
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}
.ctl.primary.focused { outline-color: #fff; }
/* The favourite button only appears while a channel plays without error */
.ctl[hidden] { display: none !important; }
.ctl.fav.on { color: var(--accent); }
.ctl.fav.on .ico { fill: currentColor; }

.open-sb {
  position: absolute;
  right: 20px;
  top: 18px;
  z-index: 5;
  display: none;
  align-items: center;
  padding: 10px 14px;
  border-radius: 12px;
  background: rgba(5, 9, 14, .78);
  border: 1px solid var(--edge-strong);
  color: var(--fg);
  font-size: 12.5px;
  font-weight: 600;
  backdrop-filter: blur(14px);
}
.open-sb .ico { width: 18px; height: 18px; margin-right: 7px; }
.sb-hidden .open-sb { display: flex; }
.controls:not([hidden]) ~ .open-sb { display: none !important; }

/* ---------- boot (catalogue loading) ---------- */
.boot {
  position: fixed;
  inset: 0;
  z-index: 95;
  display: grid;
  place-items: center;
  padding: 28px;
  text-align: center;
  background:
    radial-gradient(ellipse at 50% 38%, rgba(56, 189, 248, .13), transparent 58%),
    radial-gradient(ellipse at 70% 80%, rgba(94, 234, 212, .06), transparent 55%),
    linear-gradient(180deg, #05080c 0%, #070c13 100%);
}
.boot[hidden] { display: none; }
.boot-spin {
  width: 44px;
  height: 44px;
  margin: 0 auto 20px;
  border-radius: 50%;
  border: 3px solid rgba(148, 163, 184, .2);
  border-top-color: var(--accent);
  animation: spin .8s linear infinite;
}
.boot-title { margin: 0 0 6px; font-size: 15px; font-weight: 700; letter-spacing: -.01em; }
.boot-meta { margin: 0; color: var(--muted); font-size: 12.5px; }

/* ---------- splash ---------- */
.splash {
  position: absolute;
  inset: 0;
  z-index: 6;
  display: grid;
  place-items: center;
  padding: 32px;
  text-align: center;
  background:
    radial-gradient(ellipse at 50% 38%, rgba(56, 189, 248, .13), transparent 58%),
    radial-gradient(ellipse at 70% 80%, rgba(94, 234, 212, .06), transparent 55%),
    linear-gradient(180deg, #05080c 0%, #070c13 100%);
  transition: opacity .2s ease;
}
.app:not(.sb-hidden) .splash { opacity: 0; }
.splash-inner { max-width: 460px; }
.splash-mark {
  width: 82px;
  height: 82px;
  margin: 0 auto 22px;
  display: grid;
  place-items: center;
  border-radius: 24px;
  color: var(--accent);
  background: linear-gradient(135deg, rgba(94, 234, 212, .18), rgba(56, 189, 248, .1));
  border: 1px solid rgba(94, 234, 212, .3);
  box-shadow: 0 24px 80px rgba(56, 189, 248, .16), inset 0 1px 0 rgba(255, 255, 255, .08);
}
.splash-mark .ico { width: 34px; height: 34px; stroke-width: 1.6; }
.splash-kicker {
  margin: 0 0 8px;
  color: var(--dim);
  font-size: 10.5px;
  font-weight: 700;
  letter-spacing: .22em;
  text-transform: uppercase;
}
.splash-name {
  margin: 0;
  font-size: 28px;
  line-height: 1.2;
  font-weight: 750;
  letter-spacing: -.02em;
}
.splash-meta {
  min-height: 18px;
  margin: 9px 0 24px;
  color: var(--muted);
  font-size: 12.5px;
}
.splash-play {
  display: inline-flex;
  align-items: center;
  padding: 13px 24px;
  border-radius: 999px;
  background: var(--accent);
  color: #04121a;
  font-size: 14px;
  font-weight: 750;
  box-shadow: 0 14px 40px rgba(94, 234, 212, .24);
  transition: transform .15s, box-shadow .15s, background .15s;
}
.splash-play:hover { background: #8ff5e6; transform: translateY(-1px); box-shadow: 0 18px 48px rgba(94, 234, 212, .3); }
.splash-play .ico { width: 18px; height: 18px; margin-right: 8px; stroke-width: 2.4; }
.splash-hint { margin: 22px 0 0; color: var(--dim); font-size: 11.5px; }
.splash-hint kbd { margin: 0 2px; }

.spinner {
  position: absolute;
  left: 50%;
  top: 50%;
  z-index: 7;
  width: 44px;
  height: 44px;
  margin: -22px 0 0 -22px;
  border-radius: 50%;
  border: 3px solid rgba(148, 163, 184, .2);
  border-top-color: var(--accent);
  animation: spin .8s linear infinite;
}
@keyframes spin { to { transform: rotate(360deg); } }

.stage-error {
  position: absolute;
  inset: 0;
  z-index: 8;
  display: grid;
  place-items: center;
  padding: 28px;
  background: rgba(3, 6, 10, .74);
  backdrop-filter: blur(3px);
}
.err-card {
  width: min(400px, 100%);
  padding: 26px 26px 22px;
  text-align: center;
  border-radius: 18px;
  background: #0b121b;
  border: 1px solid var(--edge-strong);
  box-shadow: 0 30px 90px rgba(0, 0, 0, .6);
}
.err-card .ico { width: 30px; height: 30px; margin: 0 auto 12px; color: var(--danger); }
.err-card h3 { margin: 0 0 8px; font-size: 17px; }
.err-card p { margin: 0 0 6px; color: var(--muted); font-size: 13px; }
.err-hint { margin-top: 14px !important; color: var(--dim) !important; font-size: 11.5px !important; }

.toast {
  position: fixed;
  left: 50%;
  bottom: 92px;
  z-index: 70;
  max-width: min(80vw, 520px);
  padding: 10px 16px;
  border-radius: 10px;
  background: rgba(8, 13, 20, .92);
  border: 1px solid var(--edge-strong);
  color: var(--fg);
  font-size: 12.5px;
  text-align: center;
  opacity: 0;
  transform: translate(-50%, 8px);
  pointer-events: none;
  transition: opacity .2s, transform .2s;
  box-shadow: 0 12px 40px rgba(0, 0, 0, .5);
}
.toast.show { opacity: 1; transform: translate(-50%, 0); }

/* auto-hidden UI while watching */
.nowbar, .controls, .open-sb { transition: opacity .3s ease, transform .3s ease; }
body.ui-idle { cursor: none; }
body.ui-idle .nowbar,
body.ui-idle .controls,
body.ui-idle .open-sb { opacity: 0; pointer-events: none; }

/* while the channel guide is open, the guide owns the screen */
.app:not(.sb-hidden) .nowbar,
.app:not(.sb-hidden) .controls { opacity: 0; pointer-events: none; }

/* ---------- channel guide overlay ---------- */
.sidebar {
  position: fixed;
  inset: 0;
  z-index: 55;
  display: flex;
  justify-content: center;
  background: rgba(4, 9, 14, .55);
  -webkit-backdrop-filter: blur(7px) saturate(1.05);
  backdrop-filter: blur(7px) saturate(1.05);
  opacity: 0;
  visibility: hidden;
  pointer-events: none;
  overflow: hidden;
  transition: opacity .2s ease, visibility .2s ease;
}
.app:not(.sb-hidden) .sidebar { opacity: 1; visibility: visible; pointer-events: auto; }
@supports not ((backdrop-filter: blur(1px)) or (-webkit-backdrop-filter: blur(1px))) {
  .sidebar { background: rgba(4, 9, 14, .9); }
}

.sb-panel {
  display: flex;
  flex-direction: column;
  width: 100%;
  max-width: 1720px;
  height: 100%;
  min-height: 0;
  padding: 18px 32px 0;
  transform: translateY(10px);
  transition: transform .22s ease;
}
.app:not(.sb-hidden) .sb-panel { transform: none; }

.sb-head {
  display: flex;
  align-items: center;
  padding: 0 0 14px;
}
.brand { display: flex; align-items: center; min-width: 0; flex: 1; }
.brand-mark {
  flex: 0 0 auto;
  width: 38px;
  height: 38px;
  margin-right: 11px;
  display: grid;
  place-items: center;
  border-radius: 11px;
  color: #06202a;
  background: linear-gradient(135deg, #5eead4, #38bdf8);
  box-shadow: 0 8px 24px rgba(56, 189, 248, .22);
}
.brand-mark .ico { width: 21px; height: 21px; stroke-width: 2.4; }
.brand-text { min-width: 0; }
.brand-text h1 {
  margin: 0;
  font-size: 16.5px;
  font-weight: 750;
  letter-spacing: -.01em;
}
.brand-text p {
  margin: 1px 0 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  color: var(--muted);
  font-size: 11px;
}
.sb-tools { display: flex; align-items: center; margin-left: 8px; }
.icon-btn {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border-radius: 9px;
  color: var(--muted);
}
.icon-btn + .icon-btn { margin-left: 2px; }
.icon-btn:hover { background: rgba(148, 163, 184, .12); color: var(--fg); }

.sb-toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding-bottom: 10px;
}
.search-wrap { position: relative; flex: 1 1 320px; max-width: 460px; min-width: 0; }
.search-wrap > .ico {
  position: absolute;
  left: 13px;
  top: 50%;
  margin-top: -9px;
  width: 18px;
  height: 18px;
  color: var(--dim);
  pointer-events: none;
}
#search {
  width: 100%;
  height: 40px;
  padding: 0 38px 0 38px;
  border-radius: 11px;
  border: 1px solid var(--edge);
  background: var(--panel-2);
  color: var(--fg);
  font-size: 13px;
  outline: none;
  transition: border-color .15s, background .15s;
}
#search::placeholder { color: var(--dim); }
#search:focus { border-color: rgba(94, 234, 212, .5); background: #0f1824; }
.clear-search {
  position: absolute;
  right: 8px;
  top: 50%;
  margin-top: -14px;
  width: 28px;
  height: 28px;
  display: grid;
  place-items: center;
  border-radius: 7px;
  color: var(--muted);
}
.clear-search:hover { background: rgba(148, 163, 184, .14); color: var(--fg); }
.clear-search .ico { width: 15px; height: 15px; }
.search-wrap.focused {
  outline: 3px solid #fff;
  outline-offset: 2px;
  border-radius: 11px;
  background: rgba(94, 234, 212, .06);
  box-shadow: 0 0 0 5px rgba(94, 234, 212, .30), 0 8px 26px rgba(94, 234, 212, .28);
}
.search-wrap.focused #search {
  border-color: var(--accent);
  background: #0f1824;
  box-shadow: inset 0 0 0 1px rgba(94, 234, 212, .35);
}
.search-wrap.focused > .ico { color: var(--accent); }
.search-wrap:focus, .search-wrap:focus-visible { outline: none; }

.type-switch {
  display: flex;
  align-items: center;
  flex: 0 0 auto;
  margin-right: 6px;
  padding: 3px;
  border-radius: 10px;
  border: 1px solid var(--edge);
  background: var(--panel-2);
}
.tsw {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 28px;
  padding: 0 10px;
  border-radius: 7px;
  color: var(--muted);
  font-size: 11.5px;
  font-weight: 620;
  transition: background .15s, color .15s, box-shadow .15s;
}
.tsw + .tsw { margin-left: 2px; }
.tsw .ico { width: 14px; height: 14px; margin-right: 5px; }
.tsw:hover { color: var(--fg); }
.tsw.active {
  background: rgba(94, 234, 212, .13);
  color: var(--fg);
  box-shadow: inset 0 0 0 1px rgba(94, 234, 212, .35);
}

.filters { display: flex; align-items: center; flex: 0 0 auto; }
.fbtn {
  flex: 0 1 auto;
  min-width: 150px;
  max-width: 220px;
  height: 36px;
  display: flex;
  align-items: center;
  padding: 0 9px;
  border-radius: 9px;
  border: 1px solid var(--edge);
  background: var(--panel-2);
  color: var(--muted);
  font-size: 11.5px;
  text-align: left;
  transition: border-color .15s, color .15s, background .15s;
}
.fbtn + .fbtn { margin-left: 6px; }
.fbtn:hover { border-color: var(--edge-strong); color: var(--fg); }
.fbtn.active { border-color: rgba(94, 234, 212, .4); color: var(--fg); background: rgba(94, 234, 212, .055); }
.fbtn > .ico { width: 15px; height: 15px; flex: 0 0 auto; margin-right: 6px; color: var(--dim); }
.fbtn.active > .ico { color: var(--accent); }
.fbtn .lbl { flex: 1 1 auto; min-width: 0; overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
.fbtn .chev { flex: 0 0 auto; width: 13px; height: 13px; margin-left: 4px; color: var(--dim); }
.reset-btn {
  flex: 0 0 auto;
  width: 34px;
  height: 36px;
  margin-left: 6px;
  display: grid;
  place-items: center;
  border-radius: 9px;
  border: 1px solid var(--edge);
  background: var(--panel-2);
  color: var(--muted);
}
.reset-btn:hover:not(:disabled) { color: var(--fg); border-color: var(--edge-strong); }
.reset-btn:disabled { opacity: .38; cursor: default; }
.reset-btn .ico { width: 16px; height: 16px; }
/* Favourites filter: sits in front of the TV / Radio switch */
.fav-btn {
  flex: 0 0 auto;
  width: 34px;
  height: 36px;
  margin-right: 6px;
  display: grid;
  place-items: center;
  border-radius: 9px;
  border: 1px solid var(--edge);
  background: var(--panel-2);
  color: var(--dim);
  transition: border-color .15s, color .15s, background .15s;
}
.fav-btn .ico { width: 16px; height: 16px; }
.fav-btn:hover { border-color: var(--edge-strong); color: var(--fg); }
.fav-btn.active {
  color: var(--accent);
  border-color: rgba(94, 234, 212, .45);
  background: rgba(94, 234, 212, .07);
}
.fav-btn.active .ico { fill: currentColor; }
/* High-contrast filter focus: bright fill + white ring for TV viewing distance. */
.tsw.focused,
.fbtn.focused,
.fav-btn.focused,
.pager-btn.focused,
.reset-btn.focused {
  outline: 3px solid #fff;
  outline-offset: 2px;
  border-color: var(--accent) !important;
  background: var(--accent) !important;
  color: #04141c !important;
  box-shadow: 0 0 0 5px rgba(94, 234, 212, .30), 0 8px 26px rgba(94, 234, 212, .28);
  transform: translateY(-1px);
  transition: none !important;
}
.tsw.focused .ico,
.fbtn.focused > .ico,
.fbtn.focused .chev,
.fav-btn.focused .ico,
.pager-btn.focused,
.reset-btn.focused .ico { color: #04141c !important; }
.tsw.active.focused { outline-color: #fff; }
.reset-btn.focused:disabled { opacity: .72; }
.tsw:focus, .tsw:focus-visible,
.fbtn:focus, .fbtn:focus-visible,
.fav-btn:focus, .fav-btn:focus-visible,
.reset-btn:focus, .reset-btn:focus-visible { outline: none; }

.list-meta {
  display: flex;
  align-items: center;
  padding: 0 4px 7px;
  color: var(--dim);
  font-size: 10.5px;
  text-transform: uppercase;
  letter-spacing: .08em;
}
.list-meta .grow { flex: 1; }
.list-meta .k { color: var(--muted); }
.pager { display: flex; align-items: center; gap: 4px; margin-right: 12px; }
.pager-btn {
  width: 26px; height: 24px; padding: 0;
  display: grid; place-items: center;
  border: 1px solid var(--edge); border-radius: 6px;
  background: var(--panel-2); color: var(--muted);
  font-size: 17px; line-height: 1;
}
.pager-btn:hover:not(:disabled) { color: var(--fg); border-color: var(--edge-strong); }
.pager-btn:disabled { opacity: .32; cursor: default; }
.page-info { min-width: 52px; text-align: center; color: var(--muted); font-variant-numeric: tabular-nums; letter-spacing: 0; }

.list {
  flex: 1 1 auto;
  min-height: 0;
  margin: 0;
  padding: 6px 6px 16px;
  list-style: none;
  overflow-y: auto;
  overscroll-behavior: contain;
  scrollbar-width: thin;
  scrollbar-color: #253244 transparent;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
  grid-auto-rows: max-content;
  align-content: start;
  gap: 10px;
}
#list:focus { outline: none; }
#list:focus-visible {
  box-shadow: inset 0 0 0 1px rgba(94, 234, 212, .35);
  border-radius: 10px;
}
.list::-webkit-scrollbar { width: 8px; }
.list::-webkit-scrollbar-thumb { background: #24303f; border-radius: 8px; }
.list::-webkit-scrollbar-track { background: transparent; }

.ch {
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 0;
  padding: 6px;
  border-radius: 12px;
  border: 1px solid var(--edge);
  background: rgba(148, 163, 184, .035);
  cursor: pointer;
  overflow: hidden;
  user-select: none;
  transition: background .12s, border-color .12s, box-shadow .18s, transform .18s ease;
}
.ch:hover { background: rgba(148, 163, 184, .09); border-color: var(--edge-strong); }
.ch.playing { border-color: rgba(94, 234, 212, .35); }
.ch.playing .ch-name { color: var(--accent); }
.ch.selected {
  z-index: 3;
  background:
    linear-gradient(160deg, rgba(94, 234, 212, .20), rgba(94, 234, 212, .055) 55%, rgba(56, 189, 248, .075));
  border-color: var(--accent);
  box-shadow:
    0 0 0 1px rgba(94, 234, 212, .65),
    0 0 0 4px rgba(94, 234, 212, .13),
    0 16px 34px rgba(0, 0, 0, .48),
    0 0 28px rgba(94, 234, 212, .14);
  transform: translateY(-3px) scale(1.022);
}
.ch.selected::before {
  content: "";
  position: absolute;
  left: 0;
  top: 12px;
  bottom: 12px;
  width: 3px;
  border-radius: 0 4px 4px 0;
  background: linear-gradient(180deg, #5eead4, #38bdf8);
  box-shadow: 0 0 12px rgba(94, 234, 212, .6);
}
.ch.selected .ch-thumb { border-color: rgba(94, 234, 212, .45); }
.ch.selected .ch-thumb::after {
  content: "";
  position: absolute;
  right: 7px;
  bottom: 7px;
  z-index: 2;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: var(--accent);
  box-shadow: 0 4px 12px rgba(0, 0, 0, .45);
}
.ch.selected .ch-thumb::before {
  content: "";
  position: absolute;
  right: 14px;
  bottom: 14px;
  z-index: 3;
  border-left: 6px solid #06121a;
  border-top: 4px solid transparent;
  border-bottom: 4px solid transparent;
}
.ch.selected .ch-logo { background: #fff; }
.ch.selected .ch-name { color: #fff; }
.ch.selected .ch-sub { color: #c9f4ed; }
.ch.selected .sub-sep { color: rgba(201, 244, 237, .35); }
.ch.selected .cat-dot {
  background: var(--accent);
  box-shadow: 0 0 8px rgba(94, 234, 212, .65);
}
.ch.playing .ch-thumb::before,
.ch.playing .ch-thumb::after { display: none; }
@media (prefers-reduced-motion: reduce) {
  .ch, .ch.selected { transition: none; transform: none; }
}

.ch-thumb {
  position: relative;
  flex: 0 0 auto;
  width: 100%;
  aspect-ratio: 16 / 9;
  margin: 0 0 6px;
  border-radius: 7px;
  overflow: hidden;
  background: rgba(148, 163, 184, .07);
  border: 1px solid rgba(148, 163, 184, .08);
}
.ch-glyph {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  color: var(--cat, var(--muted));
}
.ch-glyph .ico { width: 24px; height: 24px; }
.ch-logo {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: contain;
  padding: 3px;
  background: #f4f7fa;
  border-radius: 7px;
  opacity: 0;
  transition: opacity .18s ease;
}
.ch-logo.loaded { opacity: 1; }
.ch-info { flex: 1 1 auto; min-width: 0; padding: 0 1px; }
.ch-title { display: flex; align-items: center; gap: 5px; min-width: 0; }
.ch-title .ch-name { flex: 1 1 auto; min-width: 0; }
.ch-name {
  display: block;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 12px;
  font-weight: 620;
  color: #eef4fa;
  letter-spacing: -.005em;
}
.ch-sub {
  display: flex;
  align-items: center;
  margin-top: 1px;
  overflow: hidden;
  white-space: nowrap;
  color: var(--muted);
  font-size: 9.5px;
}
.cat-dot {
  flex: 0 0 auto;
  width: 5px;
  height: 5px;
  margin-right: 5px;
  border-radius: 50%;
  background: var(--cat, var(--muted));
}
.sub-cat { flex: 0 0 auto; }
.sub-sep { flex: 0 0 auto; margin: 0 5px; color: #3d4c5e; }
.sub-flag { flex: 0 0 auto; }
.sub-lang {
  flex: 0 1 auto;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
}
.ch-right {
  position: absolute;
  top: 10px;
  right: 10px;
  display: flex;
  align-items: center;
}
.fail-badge {
  width: 18px;
  height: 18px;
  margin-left: 0;
  flex: 0 0 auto;
  display: grid;
  place-items: center;
  border-radius: 6px;
  color: #fecaca;
  background: rgba(239, 68, 68, .18);
  border: 1px solid rgba(239, 68, 68, .55);
}
.fail-badge .ico { width: 13px; height: 13px; stroke-width: 2.2; }
.fav-badge {
  width: 18px;
  height: 18px;
  flex: 0 0 auto;
  display: grid;
  place-items: center;
  border-radius: 6px;
  color: var(--accent);
  background: rgba(94, 234, 212, .12);
  border: 1px solid rgba(94, 234, 212, .35);
}
.fav-badge .ico { width: 12px; height: 12px; fill: currentColor; stroke-width: 1.4; }
.ch.failed { border-color: rgba(239, 68, 68, .42); }
.ch.failed .ch-thumb { opacity: .8; }
.hd {
  margin-left: 5px;
  padding: 1px 4px;
  border-radius: 4px;
  border: 1px solid rgba(226, 232, 240, .28);
  background: rgba(8, 14, 22, .72);
  color: #cbd5e1;
  font-size: 8.5px;
  font-weight: 750;
  letter-spacing: .04em;
}
.eq { display: none; align-items: flex-end; width: 13px; height: 12px; }
.eq i {
  width: 2.5px;
  margin-right: 2px;
  border-radius: 2px;
  background: var(--accent);
  transform-origin: bottom;
  animation: eq 1s ease-in-out infinite;
}
.eq i:nth-child(1) { height: 45%; animation-delay: -.2s; }
.eq i:nth-child(2) { height: 100%; animation-delay: -.5s; }
.eq i:nth-child(3) { height: 65%; animation-delay: -.8s; }
.ch.playing .eq { display: flex; }
@keyframes eq { 0%, 100% { transform: scaleY(.45); } 50% { transform: scaleY(1); } }

.empty {
  padding: 44px 28px;
  text-align: center;
  color: var(--muted);
  font-size: 12.5px;
}
.empty strong { display: block; margin-bottom: 4px; color: var(--fg); font-size: 13.5px; }

.sb-foot {
  flex: 0 0 auto;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  padding: 10px 4px 14px;
  border-top: 1px solid var(--edge);
  color: var(--dim);
  font-size: 10px;
}
.sb-foot span { display: inline-flex; align-items: center; margin: 2px 9px 2px 0; }
kbd {
  display: inline-block;
  min-width: 17px;
  margin-right: 3px;
  padding: 1px 4px;
  border-radius: 4px;
  border: 1px solid rgba(148, 163, 184, .26);
  border-bottom-width: 2px;
  background: rgba(148, 163, 184, .08);
  color: #cbd5e1;
  font-family: inherit;
  font-size: 9.5px;
  text-align: center;
  line-height: 1.35;
}
.notice {
  margin: 0 16px 10px;
  padding: 10px 12px;
  border-radius: 9px;
  border: 1px solid rgba(248, 113, 113, .3);
  background: rgba(248, 113, 113, .08);
  color: #fecaca;
  font-size: 11.5px;
}

/* ---------- picker ---------- */
.picker {
  position: fixed;
  z-index: 60;
  display: flex;
  flex-direction: column;
  max-height: min(58vh, 430px);
  border-radius: 13px;
  border: 1px solid var(--edge-strong);
  background: #0a1119;
  box-shadow: 0 26px 70px rgba(0, 0, 0, .62);
  overflow: hidden;
  visibility: hidden;
}
.picker.ready { visibility: visible; }
.picker-head {
  display: flex;
  align-items: center;
  padding: 10px 12px 8px;
  color: var(--muted);
  font-size: 10px;
  font-weight: 700;
  letter-spacing: .12em;
  text-transform: uppercase;
}
.picker-head span { flex: 1; }
.picker-close { width: 26px; height: 26px; display: grid; place-items: center; border-radius: 7px; color: var(--muted); }
.picker-close:hover { background: rgba(148, 163, 184, .14); color: var(--fg); }
.picker-close .ico { width: 14px; height: 14px; }
.picker-search { padding: 0 12px 8px; }
.picker-search input {
  width: 100%;
  height: 32px;
  padding: 0 10px;
  border-radius: 8px;
  border: 1px solid var(--edge);
  background: var(--panel-2);
  color: var(--fg);
  font-size: 12px;
  outline: none;
}
.picker-list {
  flex: 1 1 auto;
  min-height: 0;
  margin: 0;
  padding: 4px 6px 7px;
  list-style: none;
  overflow-y: auto;
  scrollbar-width: thin;
}
.picker-list::-webkit-scrollbar { width: 7px; }
.picker-list::-webkit-scrollbar-thumb { background: #24303f; border-radius: 7px; }
.pop-opt {
  width: 100%;
  display: flex;
  align-items: center;
  padding: 8px 8px;
  border-radius: 8px;
  color: var(--fg);
  font-size: 12.5px;
  text-align: left;
}
.pop-opt + .pop-opt { margin-top: 1px; }
.pop-opt:hover { background: rgba(148, 163, 184, .08); }
.pop-opt.active { background: rgba(94, 234, 212, .12); }
.pop-opt.checked { color: var(--accent); }
.pop-ico {
  flex: 0 0 auto;
  width: 26px;
  height: 26px;
  margin-right: 9px;
  display: grid;
  place-items: center;
  border-radius: 7px;
  background: rgba(148, 163, 184, .08);
  color: var(--cat, var(--muted));
}
.pop-ico .ico { width: 15px; height: 15px; }
.pop-flag {
  flex: 0 0 auto;
  width: 26px;
  margin-right: 9px;
  font-size: 14px;
  text-align: center;
}
.pop-label { flex: 1 1 auto; min-width: 0; overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
.pop-code { flex: 0 0 auto; margin-left: 7px; color: var(--dim); font-size: 10px; letter-spacing: .04em; }
.pop-count { flex: 0 0 auto; margin-left: 8px; color: var(--dim); font-size: 10.5px; }
.pop-check { flex: 0 0 auto; width: 15px; height: 15px; margin-left: 6px; color: var(--accent); }
.pop-check .ico { width: 14px; height: 14px; stroke-width: 2.4; }
.pop-none { padding: 22px 14px; text-align: center; color: var(--muted); font-size: 12px; }

/* ---------- help modal ---------- */
.modal {
  position: fixed;
  inset: 0;
  z-index: 90;
  display: grid;
  place-items: center;
  padding: 24px;
  background: rgba(2, 5, 9, .7);
  backdrop-filter: blur(4px);
}
.modal-card {
  width: min(440px, 100%);
  padding: 22px 22px 18px;
  border-radius: 16px;
  background: #0b121b;
  border: 1px solid var(--edge-strong);
  box-shadow: 0 30px 90px rgba(0, 0, 0, .6);
}
.modal-head { display: flex; align-items: center; margin-bottom: 14px; }
.modal-head h3 { flex: 1; margin: 0; font-size: 16px; }
.modal-close { width: 30px; height: 30px; display: grid; place-items: center; border-radius: 8px; color: var(--muted); }
.modal-close:hover { background: rgba(148, 163, 184, .14); color: var(--fg); }
.keylist { display: grid; grid-template-columns: auto 1fr; gap: 9px 14px; align-items: center; }
.keylist dt { display: flex; align-items: center; }
.keylist dd { margin: 0; color: var(--muted); font-size: 12.5px; }
.help-note {
  margin: 14px 0 0;
  padding-top: 12px;
  border-top: 1px solid var(--edge);
  color: var(--dim);
  font-size: 11.5px;
}

/* ---------- radio / manual ---------- */
.cat-radio { --cat: #f59e0b; }
.cat-orbit-tv { --cat: #a78bfa; }
.cat-framelack { --cat: #f472b6; }
.cat-worldstvmobile { --cat: #2dd4bf; }
.cat-manual { --cat: #a5b4fc; }
.radio-art {
  position: absolute;
  inset: 0;
  z-index: 2;
  display: grid;
  place-items: center;
  padding: 32px;
  text-align: center;
  background:
    radial-gradient(ellipse at 50% 42%, rgba(245, 158, 11, .14), transparent 55%),
    radial-gradient(ellipse at 50% 100%, rgba(94, 234, 212, .07), transparent 60%),
    linear-gradient(180deg, #080b10 0%, #0a0f16 100%);
  pointer-events: none;
}
.radio-art[hidden] { display: none !important; }
.radio-art-inner { width: 100%; max-width: 560px; }
.radio-art-icon {
  width: 92px;
  height: 92px;
  margin: 0 auto 22px;
  display: grid;
  place-items: center;
  border-radius: 28px;
  color: #f59e0b;
  background: linear-gradient(135deg, rgba(245, 158, 11, .2), rgba(245, 158, 11, .05));
  border: 1px solid rgba(245, 158, 11, .32);
  box-shadow: 0 24px 80px rgba(245, 158, 11, .16), inset 0 1px 0 rgba(255, 255, 255, .07);
}
.radio-art-icon .ico { width: 40px; height: 40px; stroke-width: 1.6; }
.radio-art-kicker {
  margin: 0 0 8px;
  color: #d97706;
  font-size: 10.5px;
  font-weight: 750;
  letter-spacing: .24em;
}
.radio-art-name {
  margin: 0;
  font-size: 30px;
  font-weight: 750;
  letter-spacing: -.02em;
}
.radio-art-meta { margin: 7px 0 0; color: var(--muted); font-size: 12.5px; }
.radio-wave {
  display: block;
  width: 100%;
  max-width: 560px;
  height: 122px;
  margin: 20px auto 0;
}

/* ---------- category accents ---------- */
.cat-general { --cat: #94a3b8; }
.cat-news { --cat: #38bdf8; }
.cat-sports { --cat: #34d399; }
.cat-movies { --cat: #f472b6; }
.cat-kids { --cat: #fbbf24; }
.cat-music { --cat: #a78bfa; }
.cat-religious { --cat: #fcd34d; }
.cat-documentary { --cat: #60a5fa; }
.cat-entertainment { --cat: #fb7185; }
.cat-shopping { --cat: #f97316; }
.cat-adult { --cat: #ef4444; }
.cat-education { --cat: #2dd4bf; }
.cat-travel { --cat: #22d3ee; }
.cat-weather { --cat: #7dd3fc; }
.cat-business { --cat: #eab308; }
.cat-local { --cat: #4ade80; }
.cat-legislative { --cat: #c084fc; }
.cat-lifestyle { --cat: #f9a8d4; }
.cat-international { --cat: #93c5fd; }

/* ---------- responsive ---------- */
@media (max-width: 920px) {
  .sb-panel { padding: 14px 18px 0; }
  .sb-toolbar { flex-direction: column; align-items: stretch; gap: 8px; }
  .search-wrap { flex-basis: auto; max-width: none; }
  .filters { width: 100%; flex-wrap: wrap; }
  .type-switch { flex: 1 0 100%; margin: 0 0 6px; }
  .tsw { flex: 1 1 0; }
  .fbtn { flex: 1 1 0; min-width: 0; max-width: none; }
  .stage { grid-column: 1; }
  .nowbar { max-width: calc(100% - 130px); }
}
@media (max-width: 560px) {
  .sb-panel { padding: 10px 12px 0; }
  .sb-head { padding-bottom: 10px; }
  .nowbar { left: 10px; top: 10px; padding: 7px 10px; max-width: calc(100% - 110px); }
  .now-meta, .now-cat-label { display: none; }
  .controls { left: 50%; bottom: 12px; transform: translateX(-50%); }
  .open-sb { right: 10px; top: 10px; }
  .splash-name { font-size: 23px; }
  .splash { padding: 22px; }
  .sb-foot span:nth-child(n+4) { display: none; }
}
</style>
</head>
<body>

<svg class="sprite" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
  <symbol id="i-tv" viewBox="0 0 24 24"><rect x="2.5" y="4" width="19" height="13" rx="2.5"/><path d="M8 21h8M12 17v4"/></symbol>
  <symbol id="i-general" viewBox="0 0 24 24"><rect x="2.5" y="4" width="19" height="13" rx="2.5"/><path d="M8 21h8M12 17v4"/></symbol>
  <symbol id="i-news" viewBox="0 0 24 24"><path d="M4 5.5h12.5v13H4z"/><path d="M16.5 9H20v7.5a2 2 0 0 1-2 2H4"/><path d="M6.5 8.5h7M6.5 11.5h7M6.5 14.5h4"/></symbol>
  <symbol id="i-sports" viewBox="0 0 24 24"><path d="M7 4h10v4a5 5 0 0 1-10 0V4z"/><path d="M7 6H4.5v1.5A3.5 3.5 0 0 0 8 11M17 6h2.5v1.5A3.5 3.5 0 0 1 16 11"/><path d="M12 13v3M8.5 20h7M9.5 16.5h5V20h-5z"/></symbol>
  <symbol id="i-movies" viewBox="0 0 24 24"><rect x="3" y="5" width="18" height="14" rx="2"/><path d="M7 5v14M17 5v14M3 9h4M3 15h4M17 9h4M17 15h4"/></symbol>
  <symbol id="i-kids" viewBox="0 0 24 24"><circle cx="12" cy="12" r="8.5"/><path d="M8.5 14.5c.9 1.2 2.1 1.8 3.5 1.8s2.6-.6 3.5-1.8M9 9.5h.01M15 9.5h.01"/></symbol>
  <symbol id="i-music" viewBox="0 0 24 24"><path d="M9 18V6l10-2v12"/><circle cx="6.5" cy="18" r="2.5"/><circle cx="16.5" cy="16" r="2.5"/></symbol>
  <symbol id="i-radio" viewBox="0 0 24 24"><rect x="3" y="8.5" width="18" height="11.5" rx="2"/><path d="M7 8.5L17 4"/><circle cx="15.5" cy="14" r="2.3"/><path d="M6.5 12h4M6.5 15.5h4"/></symbol>
  <symbol id="i-manual" viewBox="0 0 24 24"><path d="M6.5 3.5h11v17l-5.5-3.7-5.5 3.7z"/></symbol>
  <symbol id="i-religious" viewBox="0 0 24 24"><path d="M12 3v5M9.5 5.5h5"/><path d="M4 21v-7l8-4.5 8 4.5v7"/><path d="M9.5 21v-4h5v4"/></symbol>
  <symbol id="i-documentary" viewBox="0 0 24 24"><rect x="3" y="4.5" width="18" height="15" rx="2"/><path d="M10 9.5l4.5 2.5L10 14.5z"/></symbol>
  <symbol id="i-entertainment" viewBox="0 0 24 24"><path d="M12 3.5l2.4 5 5.6.8-4 3.9.9 5.5-4.9-2.6-4.9 2.6.9-5.5-4-3.9 5.6-.8z"/></symbol>
  <symbol id="i-shopping" viewBox="0 0 24 24"><path d="M5.5 8h13l-1.2 12H6.7z"/><path d="M9 8V6a3 3 0 0 1 6 0v2"/></symbol>
  <symbol id="i-adult" viewBox="0 0 24 24"><circle cx="12" cy="12" r="8.5"/><text x="12" y="15.5" text-anchor="middle" font-size="8" font-weight="700" fill="currentColor" stroke="none" font-family="inherit">18+</text></symbol>
  <symbol id="i-education" viewBox="0 0 24 24"><path d="M3 9l9-4 9 4-9 4z"/><path d="M7 11v4.5c0 1.4 2.2 2.5 5 2.5s5-1.1 5-2.5V11M21 9v5"/></symbol>
  <symbol id="i-travel" viewBox="0 0 24 24"><path d="M21 3L3 10.5l6 2.4L11.5 20 21 3z"/><path d="M9 12.9L21 3"/></symbol>
  <symbol id="i-weather" viewBox="0 0 24 24"><circle cx="8.5" cy="8.5" r="2.5"/><path d="M8.5 3v1.5M8.5 12.5V14M3 8.5h1.5M12.5 8.5H14M4.6 4.6l1 1M11.4 11.4l1 1M4.6 12.4l1-1M11.4 5.6l1-1"/><path d="M8 18h9a3 3 0 0 0 .3-6 4.5 4.5 0 0 0-8.7 1.2A2.4 2.4 0 0 0 8 18z"/></symbol>
  <symbol id="i-business" viewBox="0 0 24 24"><rect x="3" y="7.5" width="18" height="12" rx="2"/><path d="M9 7.5V5.5A1.5 1.5 0 0 1 10.5 4h3A1.5 1.5 0 0 1 15 5.5v2M3 12h18M12 12v2"/></symbol>
  <symbol id="i-local" viewBox="0 0 24 24"><path d="M12 21s-6.5-5.6-6.5-10.5a6.5 6.5 0 1 1 13 0C18.5 15.4 12 21 12 21z"/><circle cx="12" cy="10.5" r="2.4"/></symbol>
  <symbol id="i-legislative" viewBox="0 0 24 24"><path d="M3 9l9-5 9 5"/><path d="M5 9v8M9.5 9v8M14.5 9v8M19 9v8"/><path d="M3 17h18M4 21h16"/></symbol>
  <symbol id="i-lifestyle" viewBox="0 0 24 24"><path d="M12 20s-7-4.3-7-9.5A4 4 0 0 1 12 7a4 4 0 0 1 7 3.5C19 15.7 12 20 12 20z"/></symbol>
  <symbol id="i-international" viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c2.7 2.5 4 5.5 4 9s-1.3 6.5-4 9c-2.7-2.5-4-5.5-4-9s1.3-6.5 4-9z"/></symbol>

  <symbol id="i-search" viewBox="0 0 24 24"><circle cx="11" cy="11" r="6.5"/><path d="M16 16l4.5 4.5"/></symbol>
  <symbol id="i-x" viewBox="0 0 24 24"><path d="M6 6l12 12M18 6L6 18"/></symbol>
  <symbol id="i-chev" viewBox="0 0 24 24"><path d="M6 9l6 6 6-6"/></symbol>
  <symbol id="i-filter" viewBox="0 0 24 24"><path d="M4 5h16l-6.2 7.2V19l-3.6 1.8v-8.6z"/></symbol>
  <symbol id="i-globe" viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c2.7 2.5 4 5.5 4 9s-1.3 6.5-4 9c-2.7-2.5-4-5.5-4-9s1.3-6.5 4-9z"/></symbol>
  <symbol id="i-reset" viewBox="0 0 24 24"><path d="M4 4v6h6"/><path d="M5.5 15a7.5 7.5 0 1 0 1.3-7.8L4 10"/></symbol>
  <symbol id="i-check" viewBox="0 0 24 24"><path d="M5 12l5 5L20 7"/></symbol>
  <symbol id="i-play" viewBox="0 0 24 24"><path d="M8 5.5l11 6.5-11 6.5z"/></symbol>
  <symbol id="i-pause" viewBox="0 0 24 24"><path d="M9 5v14M15 5v14"/></symbol>
  <symbol id="i-prev" viewBox="0 0 24 24"><path d="M18 6l-8 6 8 6z"/><path d="M7 5v14"/></symbol>
  <symbol id="i-next" viewBox="0 0 24 24"><path d="M6 6l8 6-8 6z"/><path d="M17 5v14"/></symbol>
  <symbol id="i-vol" viewBox="0 0 24 24"><path d="M4 10v4h4l5 4V6L8 10z"/><path d="M16 9a4 4 0 0 1 0 6M18.5 6.5a7.5 7.5 0 0 1 0 11"/></symbol>
  <symbol id="i-mute" viewBox="0 0 24 24"><path d="M4 10v4h4l5 4V6L8 10z"/><path d="M16 9l5 6M21 9l-5 6"/></symbol>
  <symbol id="i-expand" viewBox="0 0 24 24"><path d="M8 3H3v5M16 3h5v5M21 16v5h-5M3 16v5h5"/></symbol>
  <symbol id="i-compress" viewBox="0 0 24 24"><path d="M8 3v5H3M16 3v5h5M21 16h-5v5M3 16h5v5"/></symbol>
  <symbol id="i-panel" viewBox="0 0 24 24"><rect x="3" y="4" width="18" height="16" rx="2"/><path d="M14 4v16"/></symbol>
  <symbol id="i-help" viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="M9.5 9.5a2.5 2.5 0 1 1 3.5 2.3c-.7.4-1 .9-1 1.7v.5M12 17h.01"/></symbol>
  <symbol id="i-alert" viewBox="0 0 24 24"><path d="M12 3L2.5 20h19z"/><path d="M12 9v5M12 17h.01"/></symbol>
  <symbol id="i-menu" viewBox="0 0 24 24"><path d="M4 7h16M4 12h16M4 17h16"/></symbol>
<symbol id="i-star" viewBox="0 0 24 24"><path d="M12 3.4l2.66 5.4 5.84.85-4.25 4.15 1.01 5.85L12 16.87l-5.26 2.78 1.01-5.85-4.25-4.15 5.84-.85z"/></symbol>
</svg>

<div class="app" id="app">
  <main class="stage" id="stage">
    <video id="video" playsinline preload="metadata"></video>

    <div class="radio-art" id="radioArt" hidden>
      <div class="radio-art-inner">
        <div class="radio-art-icon"><svg class="ico" aria-hidden="true"><use href="#i-radio"></use></svg></div>
        <p class="radio-art-kicker">LIVE RADIO</p>
        <h2 class="radio-art-name" id="radioArtName"></h2>
        <p class="radio-art-meta" id="radioArtMeta"></p>
        <canvas class="radio-wave" id="radioWave" width="640" height="120" aria-hidden="true"></canvas>
      </div>
    </div>

    <div class="nowbar" id="nowbar" hidden>
      <span class="live"><i></i>LIVE</span>
      <span class="now-cat" id="nowCat"></span>
      <strong class="now-name" id="nowName"></strong>
      <span class="now-meta" id="nowMeta"></span>
    </div>

    <div class="splash" id="splash">
      <div class="splash-inner">
        <div class="splash-mark"><svg class="ico" aria-hidden="true"><use href="#i-play"></use></svg></div>
        <p class="splash-kicker">PowerTV · web player</p>
        <h2 class="splash-name" id="splashName">Select a channel</h2>
        <p class="splash-meta" id="splashMeta">Choose a channel from the guide</p>
        <button type="button" class="splash-play" id="splashPlay">
          <svg class="ico" aria-hidden="true"><use href="#i-play"></use></svg>
          <span>Start watching</span>
        </button>
        <p class="splash-hint"><kbd>↑</kbd><kbd>↓</kbd><kbd>←</kbd><kbd>→</kbd> select &nbsp;·&nbsp; <kbd>OK</kbd> play &nbsp;·&nbsp; <kbd>/</kbd> search</p>
      </div>
    </div>

    <div class="controls" id="controls" hidden>
      <button type="button" class="ctl primary" id="sideBtn" title="Channel guide (L)" aria-label="Open channel guide"><svg class="ico" aria-hidden="true"><use href="#i-panel"></use></svg></button>
      <button type="button" class="ctl" id="muteBtn" title="Mute (M)" aria-label="Mute"><svg class="ico" aria-hidden="true"><use href="#i-vol"></use></svg></button>
      <button type="button" class="ctl" id="fullBtn" title="Fullscreen (F)" aria-label="Fullscreen"><svg class="ico" aria-hidden="true"><use href="#i-expand"></use></svg></button>
      <button type="button" class="ctl fav" id="favNowBtn" title="Add to favourites" aria-label="Add to favourites" aria-pressed="false" hidden><svg class="ico" aria-hidden="true"><use href="#i-star"></use></svg></button>
    </div>

    <button type="button" class="open-sb" id="openSb" aria-label="Open channel guide">
      <svg class="ico" aria-hidden="true"><use href="#i-menu"></use></svg> Channels
    </button>

    <div class="spinner" id="spinner" hidden></div>

    <div class="stage-error" id="stageError" hidden>
      <div class="err-card">
        <svg class="ico" aria-hidden="true"><use href="#i-alert"></use></svg>
        <h3>Stream unavailable</h3>
        <p id="errorText">The channel could not be played.</p>
        <p class="err-hint">Press <kbd>OK</kbd> to retry</p>
      </div>
    </div>

    <div class="toast" id="toast" role="status" aria-live="polite"></div>
  </main>

  <aside class="sidebar" id="sidebar" aria-label="Channel list">
    <div class="sb-panel">
    <div class="sb-head">
      <div class="brand">
        <span class="brand-mark"><svg class="ico" aria-hidden="true"><use href="#i-play"></use></svg></span>
        <div class="brand-text">
          <h1>PowerTV</h1>
          <p id="brandSub">Loading channels…</p>
        </div>
      </div>
      <div class="sb-tools">
        <button type="button" class="icon-btn" id="helpBtn" title="Keyboard / remote help (?)" aria-label="Help">
          <svg class="ico" aria-hidden="true"><use href="#i-help"></use></svg>
        </button>
        <button type="button" class="icon-btn" id="closeSb" title="Close channel guide" aria-label="Close channel guide">
          <svg class="ico" aria-hidden="true"><use href="#i-x"></use></svg>
        </button>
      </div>
    </div>

    <?php if ($error !== null): ?>
      <div class="notice"><?= htmlspecialchars($error, ENT_QUOTES, 'UTF-8') ?></div>
    <?php endif; ?>

    <div class="sb-toolbar">
    <div class="search-wrap" id="searchWrap" tabindex="-1">
      <svg class="ico" aria-hidden="true"><use href="#i-search"></use></svg>
      <input id="search" type="search" placeholder="Search channels by name…" autocomplete="off" spellcheck="false" aria-label="Search channels by name">
      <button type="button" class="clear-search" id="clearSearch" hidden aria-label="Clear search">
        <svg class="ico" aria-hidden="true"><use href="#i-x"></use></svg>
      </button>
    </div>

    <div class="filters">
      <button type="button" class="fav-btn" id="favBtn" aria-pressed="false" title="Show only favourites" aria-label="Show only favourites">
        <svg class="ico" aria-hidden="true"><use href="#i-star"></use></svg>
      </button>
      <div class="type-switch" id="typeSwitch" role="group" aria-label="Channel type">
        <button type="button" class="tsw active" data-kind="all" aria-pressed="true">All</button>
        <button type="button" class="tsw" data-kind="tv" aria-pressed="false"><svg class="ico" aria-hidden="true"><use href="#i-tv"></use></svg>TV</button>
        <button type="button" class="tsw" data-kind="radio" aria-pressed="false"><svg class="ico" aria-hidden="true"><use href="#i-radio"></use></svg>Radio</button>
      </div>
      <button type="button" class="fbtn" id="catBtn" aria-haspopup="listbox" aria-expanded="false" title="Filter by category">
        <svg class="ico" aria-hidden="true"><use href="#i-filter"></use></svg>
        <span class="lbl">All categories</span>
        <svg class="ico chev" aria-hidden="true"><use href="#i-chev"></use></svg>
      </button>
      <button type="button" class="fbtn" id="countryBtn" aria-haspopup="listbox" aria-expanded="false" title="Filter by country">
        <svg class="ico" aria-hidden="true"><use href="#i-globe"></use></svg>
        <span class="lbl">All countries</span>
        <svg class="ico chev" aria-hidden="true"><use href="#i-chev"></use></svg>
      </button>
      <button type="button" class="reset-btn" id="resetBtn" title="Reset filters" aria-label="Reset filters" disabled>
        <svg class="ico" aria-hidden="true"><use href="#i-reset"></use></svg>
      </button>
    </div>
    </div>

    <div class="list-meta">
      <span class="grow" id="listCount">Loading…</span>
      <div class="pager" aria-label="Channel pages">
        <button type="button" class="pager-btn" id="prevPage" aria-label="Previous page" disabled>‹</button>
        <span class="page-info" id="pageInfo">1 / 1</span>
        <button type="button" class="pager-btn" id="nextPage" aria-label="Next page">›</button>
      </div>
      <span class="k">A–Z</span>
    </div>

    <ul class="list" id="list" role="listbox" aria-label="Channels" tabindex="0"></ul>
    <div class="empty" id="empty" hidden>
      <strong>No channels found</strong>
      Try a different name, category or country.
    </div>

    <div class="sb-foot">
      <span><kbd>↑</kbd><kbd>↓</kbd><kbd>←</kbd><kbd>→</kbd> Select</span>
      <span><kbd>OK</kbd> Watch</span>
      <span><kbd>CH</kbd>± Zap</span>
      <span><kbd>BACK</kbd> Close</span>
    </div>
    </div>
  </aside>
</div>

<div class="boot" id="boot" role="status" aria-live="polite">
  <div>
    <div class="boot-spin"></div>
    <p class="boot-title">PowerTV</p>
    <p class="boot-meta" id="bootMeta">Loading channel catalogue…</p>
  </div>
</div>

<div class="picker" id="picker" hidden>
  <div class="picker-head">
    <span id="pickerTitle">Filter</span>
    <button type="button" class="picker-close" id="pickerClose" aria-label="Close filter">
      <svg class="ico" aria-hidden="true"><use href="#i-x"></use></svg>
    </button>
  </div>
  <div class="picker-search" id="pickerSearchWrap">
    <input id="pickerSearch" type="search" placeholder="Type to filter…" autocomplete="off" spellcheck="false" aria-label="Filter options">
  </div>
  <ul class="picker-list" id="pickerList" role="listbox" aria-label="Filter options"></ul>
</div>

<div class="modal" id="help" hidden>
  <div class="modal-card" role="dialog" aria-modal="true" aria-labelledby="helpTitle">
    <div class="modal-head">
      <h3 id="helpTitle">Keyboard &amp; remote</h3>
      <button type="button" class="modal-close" id="helpClose" aria-label="Close help">
        <svg class="ico" aria-hidden="true"><use href="#i-x"></use></svg>
      </button>
    </div>
    <dl class="keylist">
      <dt><kbd>↑</kbd><kbd>↓</kbd><kbd>←</kbd><kbd>→</kbd></dt><dd>Move around the channel grid (the highlight does not start playback)</dd>
      <dt><kbd>↑</kbd> top row</dt><dd>Jump to the search box; → walks the filters, OK opens; ↓ returns to the channel list</dd>
      <dt><kbd>OK</kbd> / <kbd>Enter</kbd></dt><dd>Play the selected channel, or activate the focused toolbar button</dd>
      <dt><kbd>CH+</kbd> / <kbd>CH−</kbd></dt><dd>Zap to the next / previous channel</dd>
      <dt><kbd>←</kbd><kbd>→</kbd></dt><dd>Move through the player toolbar when the channel guide is closed</dd>
      <dt><kbd>M</kbd></dt><dd>Mute / unmute</dd>
      <dt><kbd>F</kbd></dt><dd>Toggle fullscreen</dd>
      <dt><kbd>L</kbd></dt><dd>Open / close the channel guide</dd>
      <dt><kbd>/</kbd></dt><dd>Jump to search</dd>
      <dt><kbd>BACK</kbd> / <kbd>Esc</kbd></dt><dd>Close filters, help or the channel guide</dd>
    </dl>
    <p class="help-note">The channel guide and controls hide after 10 seconds without activity. Press <kbd>OK</kbd> to bring them back.</p>
  </div>
</div>

<script>window.PW = window.PW || {}; window.PW.proxyBase = <?= json_encode(pw_proxy_script(), JSON_UNESCAPED_SLASHES) ?>;</script>
<script src="?json=1&amp;js=1"></script>
<script src="hls.min.js"></script>
<script>
(function () {
  'use strict';

  var PW = window.PW || { channels: [], categories: [], countries: [], meta: {}, error: 'No data.' };
  var $ = function (id) { return document.getElementById(id); };

  var app = $('app'), stage = $('stage'), video = $('video'), list = $('list'), empty = $('empty');
  var search = $('search'), clearSearch = $('clearSearch'), listCount = $('listCount');
  var catBtn = $('catBtn'), countryBtn = $('countryBtn'), resetBtn = $('resetBtn');
  var prevPage = $('prevPage'), nextPage = $('nextPage'), pageInfo = $('pageInfo');
  var searchWrap = $('searchWrap');
  var typeSwitch = $('typeSwitch');
  var picker = $('picker'), pickerTitle = $('pickerTitle'), pickerSearch = $('pickerSearch');
  var pickerSearchWrap = $('pickerSearchWrap'), pickerList = $('pickerList');
  var splash = $('splash'), splashName = $('splashName'), splashMeta = $('splashMeta');
  var splashPlay = $('splashPlay'), nowbar = $('nowbar'), nowName = $('nowName');
  var nowMeta = $('nowMeta'), nowCat = $('nowCat'), controls = $('controls');
  var spinner = $('spinner'), stageError = $('stageError'), errorText = $('errorText');
  var toastEl = $('toast'), help = $('help'), openSb = $('openSb');
  var boot = $('boot'), bootMeta = $('bootMeta');
  var muteBtn = $('muteBtn'), fullBtn = $('fullBtn');
  var favBtn = $('favBtn'), favNowBtn = $('favNowBtn');
  var radioArt = $('radioArt'), radioArtName = $('radioArtName'), radioArtMeta = $('radioArtMeta');
  var radioWave = $('radioWave'), waveCtx = radioWave ? radioWave.getContext('2d') : null;
  var brandSub = $('brandSub'), sideBtn = $('sideBtn'), closeSb = $('closeSb');
  var toolbarButtons = [sideBtn, muteBtn, fullBtn, favNowBtn];
  var filterItems = [];
  (function () {
    if (searchWrap) filterItems.push(searchWrap);
    filterItems.push(favBtn);
    var segs = typeSwitch.querySelectorAll('.tsw');
    for (var i = 0; i < segs.length; i++) filterItems.push(segs[i]);
    filterItems.push(catBtn, countryBtn, resetBtn, prevPage, nextPage);
  })();

  var PAGE_SIZE = 100;
  var collator = new Intl.Collator(undefined, { numeric: true, sensitivity: 'base' });
  var channels = (PW.channels || []).slice().sort(function (a, b) { return collator.compare(a.name, b.name); });
  var byId = new Map();
  channels.forEach(function (c) { byId.set(String(c.id), c); });

  var CATS = new Map();
  (PW.categories || []).forEach(function (c) { CATS.set(c.key, c); });
  var COUNTRIES = new Map();
  (PW.countries || []).forEach(function (c) { COUNTRIES.set(c.code, c); });

  var ALLOWED = {
    general: 1, news: 1, sports: 1, movies: 1, kids: 1, music: 1, religious: 1,
    documentary: 1, entertainment: 1, shopping: 1, adult: 1, education: 1,
    travel: 1, weather: 1, business: 1, local: 1, legislative: 1, lifestyle: 1,
    international: 1, radio: 1, 'orbit-tv': 1, 'framelack': 1, 'worldstvmobile': 1, manual: 1
  };

  var LAST_KEY = 'powertv.v3.lastUrl';
  var mq = window.matchMedia ? window.matchMedia('(max-width: 920px)') : null;

  var state = {
    query: '', cat: 'all', country: 'all', kind: 'all', page: 0,
    filtered: channels.slice(), selectedId: null, playingId: null,
    hls: null, token: 0, error: false, picker: null, helpOpen: false,
    searchTimer: 0, useProxy: false,
    filtersTouched: false, geoDone: false, ready: false,
    intentPlaying: false, idleTimer: 0, autoHidden: false, errorLoggedToken: -1,
    playStart: 0, attemptStart: 0, readyLoggedToken: -1, silentPlay: false, failed: {}, retryId: null,
    favs: {}, favOnly: false,
    toolbarFocus: -1, filterFocus: -1
  };

  /* ---------- helpers ---------- */
  function safeCat(cat) { return ALLOWED[cat] ? cat : 'general'; }

  function isRadioChannel(c) {
    if (!c) return false;
    var cat = safeCat(c.cat);
    return cat === 'radio' || (cat === 'framelack' && c.famelackKind === 'radio');
  }

  function catIconName(cat) {
    if (cat === 'orbit-tv' || cat === 'framelack' || cat === 'worldstvmobile') return 'tv';
    return cat;
  }

  function icon(name, cls) {
    return '<svg class="ico ' + (cls || '') + '" viewBox="0 0 24 24" aria-hidden="true"><use href="#i-' + name + '"></use></svg>';
  }

  function norm(s) {
    s = String(s || '');
    try { return s.toLowerCase().normalize('NFKD').replace(/[\u0300-\u036f]/g, ''); }
    catch (e) { return s.toLowerCase(); }
  }

  function catLabel(c) { return c.catName || (CATS.get(c.cat) ? CATS.get(c.cat).label : 'General'); }

  function proxied(url) {
    try {
      var b = btoa(url).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
      return (PW.proxyBase || '/webplayer.php') + '?proxy=' + b;
    } catch (e) {
      return url;
    }
  }

  function countryMeta(code) { return COUNTRIES.get(code) || { code: code, name: code, flag: '🌐' }; }

  function isHlsUrl(url) { return /\.m3u8(\?|#|$)/i.test(String(url || '')); }

  /* ---------- audio waveform ---------- */
  var audioCtx = null, analyser = null, audioSource = null, waveData = null, waveRaf = 0;

  function canAnalyse() {
    var c = currentPlayingChannel();
    if (!c || !isRadioChannel(c) || (c.cat === 'framelack' && c.famelackKind === 'radio')) return false;
    // Avoid routing native HLS through Web Audio on browsers without MSE.
    if (!window.Hls || !window.Hls.isSupported()) return false;
    return true;
  }

  function setupAnalyserSource() {
    if (!audioCtx || audioSource) return;
    try {
      audioSource = audioCtx.createMediaElementSource(video);
      analyser = audioCtx.createAnalyser();
      analyser.fftSize = 2048;
      analyser.smoothingTimeConstant = 0.82;
      waveData = new Uint8Array(analyser.fftSize);
      audioSource.connect(analyser);
      analyser.connect(audioCtx.destination);
    } catch (e) {
      audioSource = null;
      analyser = null;
    }
  }

  function ensureAnalyser() {
    if (!canAnalyse() || !waveCtx) return null;
    var AC = window.AudioContext || window.webkitAudioContext;
    if (!AC) return null;
    if (!audioCtx) {
      try { audioCtx = new AC(); } catch (e) { return null; }
    }
    if (audioCtx.state === 'suspended') {
      audioCtx.resume().then(function () {
        if (audioCtx && audioCtx.state === 'running') setupAnalyserSource();
      }).catch(function () { /* ignore */ });
      return null;
    }
    if (audioCtx.state !== 'running') return null;
    setupAnalyserSource();
    return analyser;
  }

  function resumeAudioGraph() {
    if (audioCtx && audioCtx.state === 'suspended') {
      audioCtx.resume().catch(function () { /* ignore */ });
    }
  }

  function resizeWave() {
    if (!radioWave || !waveCtx || radioArt.hidden) return;
    var dpr = window.devicePixelRatio || 1;
    var width = Math.max(1, Math.round(radioWave.clientWidth * dpr));
    var height = Math.max(1, Math.round(radioWave.clientHeight * dpr));
    if (radioWave.width !== width || radioWave.height !== height) {
      radioWave.width = width;
      radioWave.height = height;
    }
    waveCtx.setTransform(dpr, 0, 0, dpr, 0, 0);
  }

  function drawWave(ts) {
    waveRaf = 0;
    if (!waveCtx || radioArt.hidden) return;
    waveRaf = requestAnimationFrame(drawWave);

    var w = radioWave.clientWidth;
    var h = radioWave.clientHeight;
    if (!w || !h) return;
    var dpr = window.devicePixelRatio || 1;
    if (radioWave.width !== Math.round(w * dpr) || radioWave.height !== Math.round(h * dpr)) {
      resizeWave();
    }

    var ctx = waveCtx;
    ctx.clearRect(0, 0, w, h);

    var mid = h * 0.54;
    var playing = state.playingId !== null && !video.paused && !state.error;
    var amp = h * 0.34 * (playing ? 1 : 0.24);

    ctx.save();
    ctx.strokeStyle = 'rgba(148, 163, 184, .16)';
    ctx.lineWidth = 1;
    ctx.beginPath();
    ctx.moveTo(0, mid);
    ctx.lineTo(w, mid);
    ctx.stroke();
    ctx.restore();

    var grad = ctx.createLinearGradient(0, 0, w, 0);
    grad.addColorStop(0, 'rgba(245, 158, 11, .18)');
    grad.addColorStop(0.22, '#fbbf24');
    grad.addColorStop(0.5, '#f59e0b');
    grad.addColorStop(0.78, '#fbbf24');
    grad.addColorStop(1, 'rgba(245, 158, 11, .18)');

    ctx.save();
    ctx.lineWidth = 2.2;
    ctx.strokeStyle = grad;
    ctx.shadowColor = 'rgba(245, 158, 11, .38)';
    ctx.shadowBlur = 12;
    ctx.lineJoin = 'round';
    ctx.beginPath();

    var real = analyser && audioCtx && audioCtx.state === 'running' && waveData;
    if (real) {
      analyser.getByteTimeDomainData(waveData);
      var peak = 0;
      var n = waveData.length;
      for (var p = 0; p < n; p++) {
        var dev = Math.abs(waveData[p] - 128);
        if (dev > peak) peak = dev;
      }
      if (peak < 2) real = false;
    }
    if (real) {
      for (var i = 0; i < n; i++) {
        var x = (i / (n - 1)) * w;
        var v = (waveData[i] - 128) / 128;
        var y = mid + v * amp;
        if (i === 0) ctx.moveTo(x, y);
        else ctx.lineTo(x, y);
      }
    } else {
      var t = playing ? (ts || 0) / 1000 : 0;
      var steps = Math.max(80, Math.round(w / 2));
      for (var s = 0; s <= steps; s++) {
        var xx = (s / steps) * w;
        var norm = xx / w;
        var env = Math.sin(Math.PI * norm);
        var yy = mid + (
          Math.sin(xx * 0.045 + t * 3.1) * 0.55 +
          Math.sin(xx * 0.016 - t * 1.7) * 0.3 +
          Math.sin(xx * 0.11 + t * 5.3) * 0.15
        ) * amp * (0.35 + 0.65 * env);
        if (s === 0) ctx.moveTo(xx, yy);
        else ctx.lineTo(xx, yy);
      }
    }
    ctx.stroke();
    ctx.restore();
    var mode = real ? 'live' : 'sim';
    if (radioWave.dataset.mode !== mode) radioWave.dataset.mode = mode;
  }

  function startWave() {
    if (!radioWave || !waveCtx || radioArt.hidden) return;
    resizeWave();
    ensureAnalyser();
    if (!waveRaf) waveRaf = requestAnimationFrame(drawWave);
  }

  function stopWave() {
    if (waveRaf) {
      cancelAnimationFrame(waveRaf);
      waveRaf = 0;
    }
  }

  function catIcon(c) {
    var cat = safeCat(c.cat);
    if (cat === 'framelack' && c.famelackKind === 'radio') return icon('radio');
    return icon(catIconName(cat));
  }

  /* ---------- remembered session + idle UI ---------- */
  var SESSION_KEY = 'powertv.v3.session';
  var FAILED_KEY = 'powertv.failed.v1';
  var IDLE_MS = 10000;

  function readFailed() {
    var out = {};
    try {
      var raw = localStorage.getItem(FAILED_KEY);
      if (!raw) return out;
      var data = JSON.parse(raw);
      var now = Date.now();
      for (var key in data) {
        if (!Object.prototype.hasOwnProperty.call(data, key)) continue;
        var ts = Number(data[key]) || 0;
        if (ts && now - ts < 7 * 24 * 60 * 60 * 1000) out[key] = ts;
      }
    } catch (e) { /* ignore */ }
    return out;
  }

  function saveFailed() {
    try { localStorage.setItem(FAILED_KEY, JSON.stringify(state.failed || {})); }
    catch (e) { /* ignore */ }
  }

  function isChannelFailed(id) {
    return !!(state.failed && state.failed[String(id)]);
  }

  /* ---------- favourites ---------- */
  var FAV_KEY = 'powertv.favs.v1';

  function readFavs() {
    var out = {};
    try {
      var raw = localStorage.getItem(FAV_KEY);
      if (!raw) return out;
      var data = JSON.parse(raw);
      for (var key in data) {
        if (Object.prototype.hasOwnProperty.call(data, key) && data[key]) out[key] = 1;
      }
    } catch (e) { /* ignore */ }
    return out;
  }

  function saveFavs() {
    try { localStorage.setItem(FAV_KEY, JSON.stringify(state.favs || {})); }
    catch (e) { /* ignore */ }
  }

  function isFavorite(id) {
    return !!(state.favs && state.favs[String(id)]);
  }

  function favoriteCount() {
    var n = 0;
    for (var key in state.favs) {
      if (Object.prototype.hasOwnProperty.call(state.favs, key)) n++;
    }
    return n;
  }

  // The bottom-bar star is only useful while something actually plays: it is
  // shown once frames are decoding and hidden again on pause or stream error.
  function updateFavNow() {
    if (!favNowBtn) return;
    var c = currentPlayingChannel();
    var playable = !!c && !state.error && state.intentPlaying
      && !video.paused && video.readyState >= 2;
    favNowBtn.hidden = !playable;
    if (!playable) {
      favNowBtn.classList.remove('on');
      return;
    }
    var on = isFavorite(c.id);
    favNowBtn.classList.toggle('on', on);
    favNowBtn.setAttribute('aria-pressed', on ? 'true' : 'false');
    favNowBtn.title = on ? 'Remove from favourites' : 'Add to favourites';
    favNowBtn.setAttribute('aria-label', favNowBtn.title);
  }

  function updateFavButtons() {
    if (favBtn) {
      favBtn.classList.toggle('active', !!state.favOnly);
      favBtn.setAttribute('aria-pressed', state.favOnly ? 'true' : 'false');
      favBtn.title = state.favOnly ? 'Show all channels' : 'Show only favourites';
    }
    updateFavNow();
  }

  function toggleFavorite(c, quiet) {
    if (!c) return;
    var key = String(c.id);
    if (state.favs[key]) delete state.favs[key];
    else state.favs[key] = 1;
    saveFavs();
    var on = !!state.favs[key];
    if (state.favOnly && !on) applyFilters(true);
    else { renderList(); markSelection(false); }
    updateFavButtons();
    if (!quiet) toast(on ? c.name + ' added to favourites' : c.name + ' removed from favourites', 1600);
  }

  function toggleFavFilter() {
    state.favOnly = !state.favOnly;
    state.filtersTouched = true;
    applyFilters(true);
    if (state.favOnly && !favoriteCount()) toast('No favourites yet — press the star on a channel', 2200);
    else toast(state.favOnly ? 'Favourites only (' + favoriteCount() + ')' : 'Showing all channels', 1200);
  }

  function toggleFavoriteCurrent() {
    var c = currentPlayingChannel() || selectedChannel();
    if (!c) { toast('No channel selected'); return; }
    toggleFavorite(c);
  }

  state.favs = readFavs();

  function readSession() {
    try {
      var raw = localStorage.getItem(SESSION_KEY);
      if (!raw) return null;
      var data = JSON.parse(raw);
      if (!data || data.v !== 3) return null;
      return data;
    } catch (e) {
      return null;
    }
  }

  function currentPlayingChannel() {
    if (state.playingId === null) return null;
    return byId.get(String(state.playingId)) || null;
  }

  function saveSession() {
    if (!state.ready) return;
    var playing = currentPlayingChannel();
    var selected = playing || selectedChannel();
    var data = {
      v: 3,
      url: selected ? selected.url : '',
      query: state.query,
      cat: state.cat,
      country: state.country,
      kind: state.kind,
      playing: !!(state.playingId !== null && state.intentPlaying && !state.error),
      favOnly: !!state.favOnly,
      muted: !!video.muted,
      ts: Date.now()
    };
    try {
      localStorage.setItem(SESSION_KEY, JSON.stringify(data));
      if (data.url) localStorage.setItem(LAST_KEY, data.url);
    } catch (e) { /* ignore */ }
  }

  function autoHideUi() {
    state.idleTimer = 0;
    if (state.picker || state.helpOpen || state.filterFocus >= 0
        || document.activeElement === search || document.hidden) return;
    var guideOpen = !isSidebarHidden();
    var watching = !!state.playingId && !(video.paused && !state.intentPlaying);
    if (!guideOpen && !watching) return;
    clearToolbarFocus();
    if (guideOpen) setSidebar(false);
    if (watching) {
      state.autoHidden = true;
      document.body.classList.add('ui-idle');
    }
  }

  function scheduleAutoHide() {
    clearTimeout(state.idleTimer);
    state.idleTimer = 0;
    // Keep the guide open while the user is inside the filter toolbar. The
    // 10-second idle hide was clearing the filter focus and making OK appear
    // to stop working after a pause.
    if (state.picker || state.helpOpen || state.filterFocus >= 0
        || document.activeElement === search || document.hidden) return;
    var guideOpen = !isSidebarHidden();
    var watching = !!state.playingId && !(video.paused && !state.intentPlaying);
    if (!guideOpen && !watching) return;
    state.idleTimer = setTimeout(function () {
      state.idleTimer = 0;
      autoHideUi();
    }, IDLE_MS);
  }

  function wakeUi() {
    clearTimeout(state.idleTimer);
    state.idleTimer = 0;
    document.body.classList.remove('ui-idle');
    state.autoHidden = false;
    scheduleAutoHide();
  }

  function toast(msg, ms) {
    toastEl.textContent = msg;
    toastEl.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(function () {
      toastEl.classList.remove('show');
    }, ms || 2200);
  }

  function setLoading(on) { spinner.hidden = !on; }

  function hideBoot() {
    if (!boot) return;
    boot.hidden = true;
  }

  function destroyHls() {
    if (state.hls) {
      try { state.hls.destroy(); } catch (e) { /* ignore */ }
      state.hls = null;
    }
  }

  function saveLast(c) {
    try { localStorage.setItem(LAST_KEY, c.url); } catch (e) { /* ignore */ }
  }

  function lastUrl() {
    try { return localStorage.getItem(LAST_KEY) || ''; } catch (e) { return ''; }
  }

  /* ---------- location-based country detection ---------- */
  var GEO_KEY = 'powertv.v3.geoCountry';

  var TZ_COUNTRY = {
    'Asia/Bangkok': 'TH', 'Asia/Kolkata': 'IN', 'Asia/Calcutta': 'IN', 'Asia/Karachi': 'PK',
    'Asia/Kabul': 'AF', 'Asia/Tehran': 'IR', 'Asia/Baghdad': 'IQ', 'Asia/Riyadh': 'SA',
    'Asia/Qatar': 'QA', 'Asia/Dubai': 'AE', 'Asia/Muscat': 'OM', 'Asia/Amman': 'JO',
    'Asia/Beirut': 'LB', 'Asia/Damascus': 'SY', 'Asia/Jerusalem': 'IL', 'Asia/Hebron': 'PS',
    'Asia/Gaza': 'PS', 'Asia/Istanbul': 'TR', 'Europe/Istanbul': 'TR', 'Asia/Tbilisi': 'GE',
    'Asia/Yerevan': 'AM', 'Asia/Almaty': 'KZ', 'Asia/Aqtau': 'KZ', 'Asia/Bishkek': 'KG',
    'Asia/Dushanbe': 'TJ', 'Asia/Ashgabat': 'TM', 'Asia/Seoul': 'KR', 'Asia/Tokyo': 'JP',
    'Asia/Taipei': 'TW', 'Asia/Shanghai': 'CN', 'Asia/Chongqing': 'CN', 'Asia/Urumqi': 'CN',
    'Asia/Singapore': 'SG', 'Asia/Jakarta': 'ID', 'Asia/Ho_Chi_Minh': 'VN', 'Asia/Saigon': 'VN',
    'Europe/London': 'UK', 'Europe/Paris': 'FR', 'Europe/Berlin': 'DE', 'Europe/Rome': 'IT',
    'Europe/Madrid': 'ES', 'Europe/Lisbon': 'PT', 'Europe/Amsterdam': 'NL', 'Europe/Brussels': 'BE',
    'Europe/Zurich': 'CH', 'Europe/Vienna': 'AT', 'Europe/Stockholm': 'SE', 'Europe/Helsinki': 'FI',
    'Europe/Warsaw': 'PL', 'Europe/Prague': 'CZ', 'Europe/Budapest': 'HU', 'Europe/Athens': 'GR',
    'Europe/Sofia': 'BG', 'Europe/Skopje': 'MK', 'Europe/Tirane': 'AL', 'Europe/Luxembourg': 'LU',
    'Europe/Nicosia': 'CY', 'Europe/Moscow': 'RU', 'Europe/Kiev': 'UA', 'Europe/Kyiv': 'UA',
    'America/New_York': 'US', 'America/Chicago': 'US', 'America/Denver': 'US',
    'America/Los_Angeles': 'US', 'America/Phoenix': 'US', 'America/Anchorage': 'US',
    'Pacific/Honolulu': 'US', 'America/Toronto': 'CA', 'America/Vancouver': 'CA',
    'America/Edmonton': 'CA', 'America/Winnipeg': 'CA', 'America/Mexico_City': 'MX',
    'America/Bogota': 'CO', 'America/Lima': 'PE', 'America/Santiago': 'CL',
    'America/Argentina/Buenos_Aires': 'AR', 'America/Sao_Paulo': 'BR', 'America/Caracas': 'VE',
    'America/Port-au-Prince': 'HT', 'America/Panama': 'PA', 'America/Costa_Rica': 'CR',
    'Australia/Sydney': 'AU', 'Australia/Melbourne': 'AU', 'Australia/Brisbane': 'AU',
    'Australia/Perth': 'AU', 'Australia/Adelaide': 'AU', 'Africa/Cairo': 'EG',
    'Africa/Kigali': 'RW', 'Africa/Dar_es_Salaam': 'TZ'
  };

  function geoCountryByCode(code) {
    code = String(code || '').toUpperCase().replace(/[^A-Z]/g, '');
    if (code === 'GB') code = 'UK';
    return COUNTRIES.has(code) ? code : '';
  }

  function geoLocaleCountry() {
    var langs = navigator.languages || [navigator.language || ''];
    for (var i = 0; i < langs.length; i++) {
      var m = /(?:^|[-_])([A-Za-z]{2})$/.exec(String(langs[i] || ''));
      var code = m ? geoCountryByCode(m[1]) : '';
      if (code) return code;
    }
    return '';
  }

  function geoTimeZoneCountry() {
    var tz = '';
    try { tz = Intl.DateTimeFormat().resolvedOptions().timeZone || ''; } catch (e) { tz = ''; }
    return tz && TZ_COUNTRY[tz] ? geoCountryByCode(TZ_COUNTRY[tz]) : '';
  }

  function fetchWithTimeout(url, ms, parse) {
    return new Promise(function (resolve, reject) {
      if (!window.fetch) { reject(new Error('no fetch')); return; }
      var done = false;
      var ctl = null;
      var timer = 0;
      function finish(err, value) {
        if (done) return;
        done = true;
        clearTimeout(timer);
        if (ctl) { try { ctl.abort(); } catch (e) { /* ignore */ } }
        if (err) reject(err);
        else resolve(value);
      }
      if (window.AbortController) ctl = new AbortController();
      timer = setTimeout(function () { finish(new Error('timeout')); }, ms);
      var options = { cache: 'no-store', credentials: 'omit' };
      if (ctl) options.signal = ctl.signal;
      fetch(url, options).then(function (res) {
        if (!res.ok) throw new Error('http ' + res.status);
        return parse(res);
      }).then(function (value) {
        finish(null, value);
      }).catch(function (err) {
        finish(err);
      });
    });
  }

  function parseCloudflareTrace(res) {
    return res.text().then(function (text) {
      var m = /(?:^|\n)loc=([A-Z]{2})/.exec(text);
      return m ? m[1] : '';
    });
  }

  function parseGeoJson(res) {
    return res.json().then(function (data) {
      return data && data.country ? data.country : '';
    });
  }

  function detectIpCountry() {
    return fetchWithTimeout('https://1.1.1.1/cdn-cgi/trace', 3000, parseCloudflareTrace)
      .then(function (code) {
        if (geoCountryByCode(code)) return code;
        throw new Error('no country');
      })
      .catch(function () {
        return fetchWithTimeout('https://get.geojs.io/v1/ip/country.json', 3000, parseGeoJson);
      })
      .catch(function () {
        return fetchWithTimeout('https://ipinfo.io/json', 3000, parseGeoJson);
      });
  }

  function readGeoCache() {
    try {
      var raw = sessionStorage.getItem(GEO_KEY);
      if (!raw) return '';
      var obj = JSON.parse(raw);
      if (!obj || !obj.t || (Date.now() - obj.t) > 12 * 3600 * 1000) return '';
      return geoCountryByCode(obj.code);
    } catch (e) {
      return '';
    }
  }

  function writeGeoCache(code) {
    try {
      sessionStorage.setItem(GEO_KEY, JSON.stringify({ code: code, t: Date.now() }));
    } catch (e) { /* ignore */ }
  }

  function applyGeoCountry(code) {
    if (state.filtersTouched || state.country !== 'all') return false;
    var country = geoCountryByCode(code);
    if (!country) return false;
    var available = false;
    for (var i = 0; i < channels.length; i++) {
      if (channels[i].country === country) { available = true; break; }
    }
    if (!available) return false;
    state.geoDone = true;
    state.country = country;
    updateFilterButtons();
    applyFilters(true);
    var meta = countryMeta(country);
    toast('Location: ' + meta.name + ' — showing ' + state.filtered.length + ' channels', 3400);
    return true;
  }

  function autoDetectCountry() {
    if (state.filtersTouched || state.country !== 'all') return;
    var server = geoCountryByCode(PW.meta && PW.meta.geoCountry);
    if (server && applyGeoCountry(server)) return;
    var cached = readGeoCache();
    if (cached && applyGeoCountry(cached)) return;
    var fallback = geoTimeZoneCountry() || geoLocaleCountry();
    detectIpCountry().then(function (code) {
      var ip = geoCountryByCode(code);
      if (ip && applyGeoCountry(ip)) {
        writeGeoCache(ip);
        return;
      }
      if (fallback && applyGeoCountry(fallback)) writeGeoCache(fallback);
    }).catch(function () {
      if (fallback && applyGeoCountry(fallback)) writeGeoCache(fallback);
    });
  }

  function isSidebarHidden() { return app.classList.contains('sb-hidden'); }

  function setSidebar(show) {
    app.classList.toggle('sb-hidden', !show);
    clearFilterFocus();
    if (show) {
      clearToolbarFocus();
      clearTimeout(state.idleTimer);
      state.idleTimer = 0;
      document.body.classList.remove('ui-idle');
      scheduleAutoHide();
    } else {
      // Do not let a hidden search/filter input keep eating D-pad keys.
      var active = document.activeElement;
      if (active && active !== document.body && active.blur) {
        try { active.blur(); } catch (e) { /* ignore */ }
      }
    }
  }

  function toggleSidebar() { setSidebar(isSidebarHidden()); }

  function focusSearch() {
    state.filtersTouched = true;
    setSidebar(true);
    setTimeout(function () {
      search.focus();
      try { search.select(); } catch (e) { /* ignore */ }
      notifyNativeKeyboard();
    }, 30);
  }

  /* ---------- list rendering ---------- */
  function makeRow(c) {
    var cat = safeCat(c.cat);
    var li = document.createElement('li');
    li.className = 'ch cat-' + cat;
    li.id = 'ch-' + c.id;
    li.dataset.id = String(c.id);
    li.setAttribute('role', 'option');
    li.title = c.name + (c.countryName ? ' — ' + c.countryName : '') + (c.lang ? ' (' + c.lang + ')' : '');

    var thumb = document.createElement('span');
    thumb.className = 'ch-thumb';

    var glyph = document.createElement('span');
    glyph.className = 'ch-glyph';
    glyph.innerHTML = catIcon(c);
    thumb.appendChild(glyph);

    if (c.logo) {
      var img = document.createElement('img');
      img.className = 'ch-logo';
      img.alt = '';
      img.loading = 'lazy';
      img.decoding = 'async';
      img.referrerPolicy = 'no-referrer';
      img.addEventListener('load', function () { img.classList.add('loaded'); });
      img.addEventListener('error', function () { img.remove(); });
      img.src = c.logo;
      thumb.appendChild(img);
    }
    li.appendChild(thumb);

    var info = document.createElement('span');
    info.className = 'ch-info';

    var name = document.createElement('span');
    name.className = 'ch-name';
    name.textContent = c.name;

    var title = document.createElement('span');
    title.className = 'ch-title';
    title.appendChild(name);
    if (isChannelFailed(c.id)) title.appendChild(makeFailBadge());
    if (isFavorite(c.id)) title.appendChild(makeFavBadge());
    info.appendChild(title);

    var sub = document.createElement('span');
    sub.className = 'ch-sub';

    var dot = document.createElement('i');
    dot.className = 'cat-dot';
    sub.appendChild(dot);

    var catName = document.createElement('span');
    catName.className = 'sub-cat';
    catName.textContent = catLabel(c);
    sub.appendChild(catName);

    function sep() {
      var s = document.createElement('span');
      s.className = 'sub-sep';
      s.textContent = '·';
      return s;
    }

    if (c.country) {
      sub.appendChild(sep());
      var flag = document.createElement('span');
      flag.className = 'sub-flag';
      flag.textContent = (c.flag || '🌐') + ' ' + c.country;
      sub.appendChild(flag);
    }
    if (c.lang) {
      sub.appendChild(sep());
      var lang = document.createElement('span');
      lang.className = 'sub-lang';
      lang.textContent = c.lang;
      sub.appendChild(lang);
    }
    info.appendChild(sub);
    li.appendChild(info);

    var right = document.createElement('span');
    right.className = 'ch-right';

    var eq = document.createElement('span');
    eq.className = 'eq';
    eq.innerHTML = '<i></i><i></i><i></i>';
    right.appendChild(eq);

    if (c.hd) {
      var hd = document.createElement('span');
      hd.className = 'hd';
      hd.textContent = 'HD';
      right.appendChild(hd);
    }
    li.appendChild(right);
    if (isChannelFailed(c.id)) li.classList.add('failed');
    return li;
  }

  function makeFailBadge() {
    var b = document.createElement('span');
    b.className = 'fail-badge';
    b.title = 'Connection failed or timed out';
    b.innerHTML = icon('alert');
    return b;
  }

  function makeFavBadge() {
    var b = document.createElement('span');
    b.className = 'fav-badge';
    b.title = 'Favourite';
    b.innerHTML = icon('star');
    return b;
  }

  function setFailedRow(id, on) {
    var row = document.getElementById('ch-' + String(id));
    if (!row) return;
    row.classList.toggle('failed', !!on);
    var title = row.querySelector('.ch-title');
    var badge = title ? title.querySelector('.fail-badge') : null;
    if (on && title && !badge) title.appendChild(makeFailBadge());
    if (!on && badge) badge.remove();
  }

  function markChannelFailed(c) {
    if (!c) return;
    state.failed[String(c.id)] = Date.now();
    saveFailed();
    setFailedRow(c.id, true);
  }

  function clearChannelFailed(c) {
    if (!c) return;
    var key = String(c.id);
    if (!state.failed || !state.failed[key]) return;
    delete state.failed[key];
    saveFailed();
    setFailedRow(c.id, false);
  }

  function updatePager(total) {
    var pages = Math.max(1, Math.ceil(total / PAGE_SIZE));
    if (state.page >= pages) state.page = pages - 1;
    if (state.page < 0) state.page = 0;
    if (prevPage) prevPage.disabled = state.page <= 0;
    if (nextPage) nextPage.disabled = state.page >= pages - 1;
    if (pageInfo) pageInfo.textContent = (state.page + 1) + ' / ' + pages;
  }

  function renderList() {
    var total = state.filtered.length;
    updatePager(total);
    var start = state.page * PAGE_SIZE;
    var end = Math.min(start + PAGE_SIZE, total);
    var frag = document.createDocumentFragment();
    for (var i = start; i < end; i++) {
      frag.appendChild(makeRow(state.filtered[i]));
    }
    list.innerHTML = '';
    list.appendChild(frag);
    empty.hidden = total > 0;
    markSelection(false);
    markPlaying();
  }

  function markSelection(scroll) {
    var id = state.selectedId === null ? '' : String(state.selectedId);
    var rows = list.children;
    list.removeAttribute('aria-activedescendant');
    for (var i = 0; i < rows.length; i++) {
      var on = rows[i].dataset.id === id;
      rows[i].classList.toggle('selected', on);
      rows[i].setAttribute('aria-selected', on ? 'true' : 'false');
      if (on) list.setAttribute('aria-activedescendant', rows[i].id);
      if (on && scroll) {
        rows[i].scrollIntoView({ block: 'nearest' });
      }
    }
  }

  function markPlaying() {
    var id = state.playingId === null ? '' : String(state.playingId);
    var rows = list.children;
    for (var i = 0; i < rows.length; i++) {
      rows[i].classList.toggle('playing', rows[i].dataset.id === id);
    }
  }

  function selectChannel(c, scroll) {
    if (!c) return;
    state.selectedId = c.id;
    var idx = -1;
    for (var i = 0; i < state.filtered.length; i++) {
      if (String(state.filtered[i].id) === String(c.id)) { idx = i; break; }
    }
    if (idx >= 0) {
      var page = Math.floor(idx / PAGE_SIZE);
      if (page !== state.page) {
        state.page = page;
        renderList();
        updateCounts();
      }
    }
    markSelection(scroll);
    updateSplash();
  }

  function changePage(delta) {
    var pages = Math.max(1, Math.ceil(state.filtered.length / PAGE_SIZE));
    var page = Math.min(Math.max(0, state.page + delta), pages - 1);
    if (page === state.page) return;
    state.page = page;
    renderList();
    var first = state.filtered[state.page * PAGE_SIZE];
    if (first) {
      state.selectedId = first.id;
      markSelection(true);
      updateSplash();
    }
    updateCounts();
    saveSession();
  }

  function selectedChannel() {
    if (state.selectedId === null) return null;
    return byId.get(String(state.selectedId)) || null;
  }

  function focusChannelList() {
    setSidebar(true);
    if (!state.filtered.length) return;
    if (state.selectedId === null) state.selectedId = state.filtered[0].id;
    var fsel = selectedChannel();
    if (fsel) { var fi = state.filtered.indexOf(fsel); var fp = fi < 0 ? 0 : Math.floor(fi / PAGE_SIZE); if (fp !== state.page) { state.page = fp; renderList(); updateCounts(); } }
    markSelection(true);
    try {
      list.focus({ preventScroll: true });
    } catch (e) {
      try { list.focus(); } catch (e2) { /* ignore */ }
    }
  }

  function restoreWindowsAndFocus() {
    wakeUi();
    setSidebar(true);
    focusChannelList();
  }

  function gridColumns() {
    var cols = (window.getComputedStyle(list).gridTemplateColumns || '').split(' ').filter(Boolean).length;
    return Math.max(1, cols || 1);
  }

  function revealGrid() {
    if (!state.filtered.length) return;
    if (isSidebarHidden()) setSidebar(true);
    if (state.selectedId === null) {
      state.selectedId = state.filtered[0].id;
      markSelection(true);
    }
  }

  /* Arrow keys only move the highlight around the grid — OK starts playback. */
  function moveSelection(dx, dy) {
    if (!state.filtered.length) return;
    state.filtersTouched = true;
    revealGrid();
    var cols = gridColumns();
    var last = state.filtered.length - 1;
    var idx = -1;
    for (var i = 0; i < state.filtered.length; i++) {
      if (String(state.filtered[i].id) === String(state.selectedId)) { idx = i; break; }
    }
    if (idx < 0) idx = 0;
    var next = idx;
    if (dx !== 0) {
      var rowStart = Math.floor(idx / cols) * cols;
      var rowEnd = Math.min(rowStart + cols - 1, last);
      next = Math.min(Math.max(idx + dx, rowStart), rowEnd);
    } else if (dy !== 0) {
      next = idx + dy * cols;
      if (next < 0) {
        next = idx;
      } else if (next > last) {
        var lastRowStart = Math.floor(last / cols) * cols;
        next = idx < lastRowStart ? last : idx;
      }
    }
    if (next === idx) return;
    selectChannel(state.filtered[next], true);
  }

  /* ---------- filters ---------- */
  function applyFilters(scroll) {
    var tokens = norm(state.query).trim().split(/\s+/);
    var out = [];
    for (var i = 0; i < channels.length; i++) {
      var c = channels[i];
      if (state.cat !== 'all' && c.cat !== state.cat) continue;
      if (state.country !== 'all' && c.country !== state.country) continue;
      if (state.kind === 'tv' && isRadioChannel(c)) continue;
      if (state.kind === 'radio' && !isRadioChannel(c)) continue;
      if (state.favOnly && !isFavorite(c.id)) continue;
      if (tokens.length && tokens[0] !== '') {
        var hay = norm(c.name);
        var ok = true;
        for (var t = 0; t < tokens.length; t++) {
          if (hay.indexOf(tokens[t]) < 0) { ok = false; break; }
        }
        if (!ok) continue;
      }
      out.push(c);
    }
    state.filtered = out;
    state.page = 0;
    var visible = false;
    for (var j = 0; j < out.length; j++) {
      if (String(out[j].id) === String(state.selectedId)) { visible = true; break; }
    }
    if (!visible) state.selectedId = out.length ? out[0].id : null;
    renderList();
    updateCounts();
    updateSplash();
    updateFilterButtons();
    saveSession();
    if (scroll) {
      var el = list.querySelector('.ch.selected');
      if (el) el.scrollIntoView({ block: 'nearest' });
    }
  }

  function updateCounts() {
    var total = channels.length;
    var n = state.filtered.length;
    if (!n) {
      listCount.textContent = '0 channels';
    } else {
      var start = state.page * PAGE_SIZE + 1;
      var end = Math.min((state.page + 1) * PAGE_SIZE, n);
      listCount.textContent = start + '–' + end + ' of ' + n + (n === total ? ' channels' : ' channels (of ' + total + ')');
    }
    brandSub.textContent = total + ' channels · ' + (PW.countries || []).length + ' countries';
  }

  function updateFilterButtons() {
    var catLbl = catBtn.querySelector('.lbl');
    var ctryLbl = countryBtn.querySelector('.lbl');
    catLbl.textContent = state.cat === 'all' ? 'All categories' : (CATS.get(state.cat) ? CATS.get(state.cat).label : state.cat);
    var cm = countryMeta(state.country);
    ctryLbl.textContent = state.country === 'all' ? 'All countries' : (cm.flag + ' ' + cm.name);
    catBtn.classList.toggle('active', state.cat !== 'all');
    countryBtn.classList.toggle('active', state.country !== 'all');
    var types = typeSwitch.querySelectorAll('.tsw');
    for (var i = 0; i < types.length; i++) {
      var on = types[i].dataset.kind === state.kind;
      types[i].classList.toggle('active', on);
      types[i].setAttribute('aria-pressed', on ? 'true' : 'false');
    }
    resetBtn.disabled = state.cat === 'all' && state.country === 'all' && state.kind === 'all'
      && !state.query && !state.favOnly;
    updateFavButtons();
  }

  /* ---------- splash / now playing ---------- */
  function updateSplash() {
    var c = selectedChannel();
    if (!c) {
      splashName.textContent = 'No channels available';
      splashMeta.textContent = 'Check channels.m3u8 and reload';
      splashPlay.disabled = true;
      return;
    }
    splashPlay.disabled = false;
    splashName.textContent = c.name;
    var parts = [catLabel(c)];
    if (c.countryName) parts.push((c.flag || '') + ' ' + c.countryName);
    if (c.lang) parts.push(c.lang);
    splashMeta.textContent = parts.join(' · ');
  }

  function showNow(c) {
    var cat = safeCat(c.cat);
    nowCat.className = 'now-cat cat-' + cat;
    nowCat.innerHTML = catIcon(c) + '<span class="now-cat-label"></span>';
    var label = nowCat.querySelector('.now-cat-label');
    if (label) label.textContent = catLabel(c);
    nowName.textContent = c.name;
    var parts = [];
    if (c.countryName) parts.push((c.flag || '') + ' ' + c.countryName);
    if (c.lang) parts.push(c.lang);
    nowMeta.textContent = parts.join(' · ');
    nowbar.hidden = false;
    controls.hidden = false;
    setToolbarFocus(0);
    if (isRadioChannel(c)) {
      radioArtName.textContent = c.name;
      radioArtMeta.textContent = [c.countryName || '', c.lang || ''].filter(Boolean).join(' · ');
      radioArt.hidden = false;
      startWave();
      ensureAnalyser();
    } else {
      radioArt.hidden = true;
      stopWave();
    }
  }

  function hideError() {
    state.error = false;
    stageError.hidden = true;
  }

  function stopCurrentPlayback() {
    state.intentPlaying = false;
    try { video.pause(); } catch (e) { /* ignore */ }
    destroyHls();
    try { video.removeAttribute('src'); video.load(); } catch (e) { /* ignore */ }
    notifyNativePlaying(false);
  }

  function showError(msg) {
    var failed = currentPlayingChannel();
    notifyNativePlaying(false);
    markChannelFailed(failed);
    if (state.errorLoggedToken !== state.token) {
      state.errorLoggedToken = state.token;
      var secs = state.attemptStart ? (performance.now() - state.attemptStart) / 1000 : 0;
      logChannelEvent('error', failed, secs);
    }
    stopCurrentPlayback();
    state.playingId = null;
    state.retryId = failed ? failed.id : null;
    state.error = false;
    state.intentPlaying = false;
    stageError.hidden = true;
    setLoading(false);
    markPlaying();
    if (state.filterFocus >= 0) clearFilterFocus();
    setSidebar(true);
    focusChannelList();
    toast((failed ? failed.name + ' — ' : '') + 'stream unavailable. Choose another channel.', 5200);
    clearTimeout(state.idleTimer);
    state.idleTimer = 0;
    wakeUi();
    saveSession();
    updateFavNow();
  }

  /* ---------- channel logging ---------- */
  function logChannelEvent(type, c, seconds) {
    try {
      var secs = Number(seconds);
      if (!isFinite(secs) || secs < 0) secs = 0;
      secs = Math.round(secs * 100) / 100;
      var payload = JSON.stringify({
        type: type,
        channel: c && c.name ? String(c.name) : '',
        connection: secs
      });
      if (navigator.sendBeacon) {
        var blob = new Blob([payload], { type: 'application/json' });
        if (navigator.sendBeacon('channel-log.php', blob)) return;
      }
      fetch('channel-log.php', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: payload,
        keepalive: true
      }).catch(function () { /* logging must never break playback */ });
    } catch (e) { /* ignore */ }
  }

  function markChannelReady() {
    if (state.playingId === null) return;
    if (state.readyLoggedToken === state.token) return;
    var c = currentPlayingChannel();
    if (!c) return;
    state.readyLoggedToken = state.token;
    clearChannelFailed(c);
    if (state.silentPlay) return;
    var secs = state.playStart ? (performance.now() - state.playStart) / 1000 : 0;
    logChannelEvent('play', c, secs);
  }

  /* ---------- playback ---------- */
  function attemptPlay() {
    if (!video.paused) return;
    var p = video.play();
    if (p && p.catch) {
      p.catch(function (err) {
        if (err && err.name === 'NotAllowedError') {
          video.muted = true;
          updateMuteIcon();
          var p2 = video.play();
          if (p2 && p2.catch) p2.catch(function () {
            setLoading(false);
            splash.hidden = false;
            toast('Press OK to start playback.');
          });
          toast('Autoplay blocked — started muted. Press M to unmute.');
        }
      });
    }
  }

  function startStream(c, attempt) {
    attempt = attempt || 0;
    state.token += 1;
    var token = state.token;
    state.attemptStart = performance.now();

    destroyHls();
    try { video.pause(); } catch (e) { /* ignore */ }
    video.removeAttribute('src');
    try { video.load(); } catch (e) { /* ignore */ }
    setLoading(true);
    hideError();
    updateFavNow();

    if (!isHlsUrl(c.url)) {
      // Radio stations can be plain MP3/AAC HTTP streams rather than HLS.
      // CORS is needed for the waveform analyser. Famelack radio streams often
      // reject cross-origin media requests, so play them without crossOrigin.
      if (c.cat === 'framelack' && c.famelackKind === 'radio') {
        video.removeAttribute('crossorigin');
      } else {
        video.crossOrigin = 'anonymous';
      }
      video.src = state.useProxy ? proxied(c.url) : c.url;
      video.load();
      video.addEventListener('loadedmetadata', function () {
        if (token !== state.token) return;
        attemptPlay();
      }, { once: true });
      attemptPlay();
      return;
    }

    video.removeAttribute('crossorigin');
    var H = window.Hls;
    if (H && H.isSupported()) {
      var hls = new H({
        enableWorker: true,
        lowLatencyMode: false,
        capLevelToPlayerSize: true,
        backBufferLength: 60,
        maxBufferLength: 30
      });
      state.hls = hls;

      var source = state.useProxy ? proxied(c.url) : c.url;
      hls.on(H.Events.MEDIA_ATTACHED, function () {
        if (token !== state.token) return;
        hls.loadSource(source);
      });
      hls.on(H.Events.MANIFEST_PARSED, function () {
        if (token !== state.token) return;
        // Keep the spinner up: the manifest is parsed long before a frame is
        // decoded, and hiding it here leaves the viewer on a black screen.
        attemptPlay();
      });
      hls.on(H.Events.ERROR, function (_evt, data) {
        if (token !== state.token) return;
        if (!data.fatal) return;
        if (data.type === H.ErrorTypes.MEDIA_ERROR) {
          try { hls.recoverMediaError(); } catch (e) { /* ignore */ }
          return;
        }
        if (!state.useProxy) {
          // Most browser network failures are CORS or mixed-content blocks.
          // Retry through the same-origin PHP proxy.
          state.useProxy = true;
          toast('Retrying via server proxy…');
          startStream(c, 0);
          return;
        }
        if (attempt < 1) {
          setTimeout(function () {
            if (token === state.token) startStream(c, attempt + 1);
          }, 1200);
          toast('Reconnecting…');
        } else {
          showError('The channel may be offline, geo-blocked, or refusing this connection.');
        }
      });
      hls.attachMedia(video);
    } else if (video.canPlayType('application/vnd.apple.mpegurl')) {
      video.src = state.useProxy ? proxied(c.url) : c.url;
      video.load();
      video.addEventListener('loadedmetadata', function () {
        if (token !== state.token) return;
        attemptPlay();
      }, { once: true });
    } else {
      setLoading(false);
      showError('This browser does not support HLS playback.');
    }
  }

  function openExternalPage(c) {
    var url = c && (c.youtubeUrl || c.url || c.web) ? String(c.youtubeUrl || c.url || c.web) : '';
    if (!/^https?:\/\//i.test(url)) {
      toast('No browser page for this channel');
      return;
    }
    try {
      if (window.PowerTVNative && typeof PowerTVNative.openExternal === 'function') {
        PowerTVNative.openExternal(url);
        return;
      }
    } catch (e) { /* fall through */ }
    try {
      var win = window.open(url, '_blank', 'noopener');
      if (!win) window.location.href = url;
    } catch (e2) {
      try { window.location.href = url; } catch (e3) { /* ignore */ }
    }
  }

  function playChannel(c, silentLog) {
    if (!c) return;
    if (c.cat === 'orbit-tv' && (c.orbitType === 'wv' || c.orbitType === 'wv_r')) {
      if (!silentLog) openExternalPage(c);
      return;
    }
    if ((c.cat === 'framelack' && c.famelackKind === 'webcams') || (!c.url && c.youtubeUrl)) {
      if (!silentLog) openExternalPage(c);
      return;
    }
    state.silentPlay = !!silentLog;
    state.retryId = null;
    state.playStart = performance.now();
    state.readyLoggedToken = -1;
    state.filtersTouched = true;
    state.selectedId = c.id;
    markSelection(true);
    setSidebar(false);

    if (String(state.playingId) === String(c.id) && !state.error &&
        (state.hls || video.currentSrc)) {
      clearChannelFailed(c);
      if (!silentLog) logChannelEvent('play', c, 0);
      if (video.paused) attemptPlay();
      scheduleAutoHide();
      return;
    }

    state.playingId = c.id;
    state.intentPlaying = true;
    state.useProxy = window.location.protocol === 'https:' && /^http:/i.test(c.url);
    markPlaying();
    showNow(c);
    splash.hidden = true;
    saveLast(c);
    startStream(c, 0);
    saveSession();
    scheduleAutoHide();
  }

  function playSelected() {
    var c = selectedChannel();
    if (c) playChannel(c);
    else toast('No channel selected');
  }

  function retryCurrent() {
    var id = state.playingId !== null ? state.playingId : state.retryId;
    var c = id !== null ? byId.get(String(id)) : null;
    if (!c) { playSelected(); return; }
    state.playingId = c.id;
    state.retryId = null;
    state.error = false;
    state.intentPlaying = true;
    state.silentPlay = false;
    markPlaying();
    showNow(c);
    state.playStart = performance.now();
    state.readyLoggedToken = -1;
    startStream(c, 0);
  }

  function zap(delta) {
    if (!state.filtered.length) return;
    var base = state.playingId !== null ? byId.get(String(state.playingId)) : selectedChannel();
    var idx = -1;
    if (base) {
      for (var i = 0; i < state.filtered.length; i++) {
        if (String(state.filtered[i].id) === String(base.id)) { idx = i; break; }
      }
    }
    idx = (idx + delta + state.filtered.length) % state.filtered.length;
    playChannel(state.filtered[idx]);
  }

  function ensurePlaying() {
    if (state.playingId === null) { playSelected(); return; }
    state.intentPlaying = true;
    if (video.paused) {
      var p = video.play();
      if (p && p.catch) p.catch(function () { toast('Cannot resume playback'); });
    }
    scheduleAutoHide();
    saveSession();
  }

  /* ---------- player toolbar (remote left/right) ---------- */
  function visibleToolbarButtons() {
    var out = [];
    for (var i = 0; i < toolbarButtons.length; i++) {
      var b = toolbarButtons[i];
      if (b && !b.hidden) out.push(b);
    }
    return out;
  }

  function setToolbarFocus(index) {
    var btns = visibleToolbarButtons();
    var n = btns.length;
    if (!n) return;
    index = ((index % n) + n) % n;
    state.toolbarFocus = index;
    for (var i = 0; i < toolbarButtons.length; i++) {
      toolbarButtons[i].classList.remove('focused');
    }
    btns[index].classList.add('focused');
  }

  function clearToolbarFocus() {
    state.toolbarFocus = -1;
    for (var i = 0; i < toolbarButtons.length; i++) {
      toolbarButtons[i].classList.remove('focused');
    }
  }

  function moveToolbarFocus(delta) {
    if (state.toolbarFocus < 0) {
      setToolbarFocus(0);
      return;
    }
    setToolbarFocus(state.toolbarFocus + delta);
  }

  function activateToolbarFocus() {
    var btns = visibleToolbarButtons();
    var btn = btns[state.toolbarFocus];
    if (!btn) return;
    if (btn === sideBtn) setSidebar(true);
    else if (btn === muteBtn) toggleMute();
    else if (btn === fullBtn) toggleFullscreen();
    else if (btn === favNowBtn) toggleFavoriteCurrent();
  }

  /* ---------- channel guide filter bar (remote navigation) ---------- */
  function setFilterFocus(index) {
    var n = filterItems.length;
    if (!n) return;
    index = Math.max(0, Math.min(n - 1, index));
    state.filterFocus = index;
    clearTimeout(state.idleTimer);
    state.idleTimer = 0;
    for (var i = 0; i < n; i++) {
      filterItems[i].classList.toggle('focused', i === index);
    }
    // Put real DOM focus on the item too. This makes Android TV's native
    // DPAD_CENTER click the focused button even if the page never sees Enter.
    var active = filterItems[index];
    if (active && !active.disabled && active.focus) {
      try { active.focus({ preventScroll: true }); }
      catch (e) { try { active.focus(); } catch (e2) { /* ignore */ } }
      // The user may have scrolled the guide; make sure the filter bar is on
      // screen so the .focused outline is actually visible.
      if (active.scrollIntoView) {
        try { active.scrollIntoView({ block: 'nearest', inline: 'nearest' }); }
        catch (e3) { /* ignore */ }
      }
    }
  }

  function clearFilterFocus() {
    state.filterFocus = -1;
    for (var i = 0; i < filterItems.length; i++) {
      filterItems[i].classList.remove('focused');
    }
    var active = document.activeElement;
    if (active && filterItems.indexOf(active) >= 0) {
      try { active.blur(); } catch (e) { /* ignore */ }
    }
    scheduleAutoHide();
  }

  function enterFilterFocus() {
    // Up from the top channel row goes to the search box first; Right then
    // walks through the type/category/country/reset controls.
    setFilterFocus(0);
  }

  function moveFilterFocus(delta) {
    if (state.filterFocus < 0) { enterFilterFocus(); return; }
    setFilterFocus(state.filterFocus + delta);
  }

  function isTopGridRow() {
    if (!state.filtered.length || state.selectedId === null) return false;
    var idx = -1;
    for (var i = 0; i < state.filtered.length; i++) {
      if (String(state.filtered[i].id) === String(state.selectedId)) { idx = i; break; }
    }
    if (idx < 0) return false;
    return idx < gridColumns();
  }

  function setKind(kind) {
    state.filtersTouched = true;
    state.kind = kind;
    closePicker();
    applyFilters(true);
    toast(kind === 'all' ? 'Showing all channels' :
          kind === 'tv' ? 'TV channels' : 'Radio channels', 1100);
  }

  function activateFilterFocus() {
    if (state.filterFocus < 0) return;
    var item = filterItems[state.filterFocus];
    if (!item) return;
    if (item === searchWrap) { focusSearch(); return; }
    if (item === favBtn) {
      toggleFavFilter();
      setFilterFocus(filterItems.indexOf(favBtn));
      return;
    }
    if (item === catBtn) { openPicker('cat', catBtn); return; }
    if (item === countryBtn) { openPicker('country', countryBtn); return; }
    if (item === resetBtn) {
      if (!resetBtn.disabled) { resetFilters(); enterFilterFocus(); }
      else toast('Filters already reset', 1000);
      return;
    }
    if (item === prevPage) { if (!prevPage.disabled) changePage(-1); else toast('First page', 900); return; }
    if (item === nextPage) { if (!nextPage.disabled) changePage(1); else toast('Last page', 900); return; }
    var kind = item.dataset ? item.dataset.kind : '';
    if (kind) setKind(kind);
  }

  function toggleMute() {
    video.muted = !video.muted;
    updateMuteIcon();
    toast(video.muted ? 'Muted' : 'Sound on', 1200);
  }

  function updateMuteIcon() {
    muteBtn.innerHTML = icon(video.muted ? 'mute' : 'vol');
    muteBtn.setAttribute('aria-label', video.muted ? 'Unmute' : 'Mute');
  }

  function toggleFullscreen() {
    if (document.fullscreenElement) {
      if (document.exitFullscreen) document.exitFullscreen().catch(function () {});
      return;
    }
    var el = document.documentElement;
    if (el.requestFullscreen) {
      el.requestFullscreen().catch(function () { toast('Fullscreen is not available'); });
    } else {
      toast('Fullscreen is not available');
    }
  }

  /* ---------- picker ---------- */
  function buildOptions(kind) {
    var opts = [];
    if (kind === 'cat') {
      opts.push({ value: 'all', label: 'All categories', count: channels.length });
      (PW.categories || []).forEach(function (c) {
        opts.push({ value: c.key, label: c.label, count: c.count, cat: c.key });
      });
    } else {
      opts.push({ value: 'all', label: 'All countries', count: channels.length, flag: '🌐' });
      (PW.countries || []).forEach(function (c) {
        opts.push({ value: c.code, label: c.name, count: c.count, flag: c.flag, code: c.code });
      });
    }
    return opts;
  }

  function openPicker(kind, trigger) {
    state.filtersTouched = true;
    clearTimeout(state.idleTimer);
    state.idleTimer = 0;
    if (state.picker && state.picker.kind === kind) {
      closePicker();
      return;
    }
    closePicker();
    var opts = buildOptions(kind);
    state.picker = {
      kind: kind, trigger: trigger, options: opts, filtered: opts, active: 0
    };
    pickerTitle.textContent = kind === 'cat' ? 'Filter by category' : 'Filter by country';
    pickerSearchWrap.hidden = kind === 'cat';
    pickerSearch.value = '';
    picker.hidden = false;
    picker.classList.remove('ready');

    var cur = kind === 'cat' ? state.cat : state.country;
    for (var i = 0; i < opts.length; i++) {
      if (String(opts[i].value) === String(cur)) { state.picker.active = i; break; }
    }
    renderPicker();
    positionPicker();
    picker.classList.add('ready');
    trigger.setAttribute('aria-expanded', 'true');
  }

  function renderPicker() {
    if (!state.picker) return;
    var q = norm(pickerSearch.value).trim();
    var opts = state.picker.options.filter(function (o) {
      if (!q) return true;
      if (norm(o.label).indexOf(q) === 0) return true;
      if (o.code && norm(o.code).indexOf(q) === 0) return true;
      return norm(o.label).indexOf(q) > -1;
    });
    state.picker.filtered = opts;
    if (state.picker.active >= opts.length) state.picker.active = Math.max(0, opts.length - 1);
    if (state.picker.active < 0) state.picker.active = 0;

    var kind = state.picker.kind;
    var cur = kind === 'cat' ? state.cat : state.country;
    var frag = document.createDocumentFragment();

    if (!opts.length) {
      var none = document.createElement('div');
      none.className = 'pop-none';
      none.textContent = 'No matches';
      pickerList.innerHTML = '';
      pickerList.appendChild(none);
      return;
    }

    for (var i = 0; i < opts.length; i++) {
      var o = opts[i];
      var b = document.createElement('button');
      b.type = 'button';
      b.className = 'pop-opt' + (i === state.picker.active ? ' active' : '') +
        (String(o.value) === String(cur) ? ' checked' : '');
      b.dataset.i = String(i);

      if (kind === 'cat') {
        var ic = document.createElement('span');
        ic.className = 'pop-ico cat-' + safeCat(o.value === 'all' ? 'general' : o.value);
        ic.innerHTML = icon(o.value === 'all' ? 'tv' : catIconName(safeCat(o.value)));
        b.appendChild(ic);
      } else {
        var fl = document.createElement('span');
        fl.className = 'pop-flag';
        fl.textContent = o.flag || '🌐';
        b.appendChild(fl);
      }

      var lbl = document.createElement('span');
      lbl.className = 'pop-label';
      lbl.textContent = o.label;
      b.appendChild(lbl);

      if (o.code) {
        var code = document.createElement('span');
        code.className = 'pop-code';
        code.textContent = o.code;
        b.appendChild(code);
      }

      var count = document.createElement('span');
      count.className = 'pop-count';
      count.textContent = String(o.count);
      b.appendChild(count);

      if (String(o.value) === String(cur)) {
        var check = document.createElement('span');
        check.className = 'pop-check';
        check.innerHTML = icon('check');
        b.appendChild(check);
      }
      frag.appendChild(b);
    }
    pickerList.innerHTML = '';
    pickerList.appendChild(frag);

    var active = pickerList.children[state.picker.active];
    if (active && active.scrollIntoView) active.scrollIntoView({ block: 'nearest' });
  }

  function positionPicker() {
    if (!state.picker) return;
    var r = state.picker.trigger.getBoundingClientRect();
    var width = Math.min(340, window.innerWidth - 24);
    var height = picker.offsetHeight;
    var left = Math.max(12, Math.min(r.left, window.innerWidth - width - 12));
    var top = r.bottom + 8;
    if (top + height > window.innerHeight - 12) {
      top = Math.max(12, r.top - height - 8);
    }
    picker.style.width = width + 'px';
    picker.style.left = left + 'px';
    picker.style.top = top + 'px';
  }

  function closePicker() {
    if (!state.picker) return;
    var trigger = state.picker.trigger;
    state.picker = null;
    picker.hidden = true;
    picker.classList.remove('ready');
    if (trigger) trigger.setAttribute('aria-expanded', 'false');
    // Never leave focus on the hidden picker/search; that used to swallow the
    // next remote OK. Restore the filter-focus ring on the trigger control.
    var active = document.activeElement;
    if (active && (active === pickerSearch || pickerList.contains(active) || active === picker)) {
      try { active.blur(); } catch (e) { /* ignore */ }
    }
    if (trigger && state.filterFocus >= 0) {
      var idx = filterItems.indexOf(trigger);
      if (idx >= 0) setFilterFocus(idx);
      else if (trigger.focus) { try { trigger.focus(); } catch (e2) { /* ignore */ } }
    }
    scheduleAutoHide();
  }

  function choosePicker(index) {
    if (!state.picker) return;
    var opts = state.picker.filtered;
    var opt = opts[index];
    if (!opt) return;
    var kind = state.picker.kind;
    state.filtersTouched = true;
    if (kind === 'cat') state.cat = opt.value;
    else state.country = opt.value;
    closePicker();
    applyFilters(true);
  }

  function movePicker(delta) {
    if (!state.picker) return;
    var n = state.picker.filtered.length;
    if (!n) return;
    var idx = (state.picker.active + delta) % n;
    if (idx < 0) idx += n;
    state.picker.active = idx;
    var nodes = pickerList.children;
    for (var i = 0; i < nodes.length; i++) {
      nodes[i].classList.toggle('active', i === idx);
    }
    var active = nodes[idx];
    if (active && active.scrollIntoView) active.scrollIntoView({ block: 'nearest' });
  }

  /* ---------- help ---------- */
  function openHelp() {
    closePicker();
    clearTimeout(state.idleTimer);
    state.idleTimer = 0;
    state.helpOpen = true;
    help.hidden = false;
  }

  function closeHelp() {
    state.helpOpen = false;
    help.hidden = true;
    scheduleAutoHide();
  }

  /* ---------- keyboard / remote ---------- */
  function handlePickerKey(e) {
    var key = e.key || '';
    if (e.target === pickerSearch) {
      if (key === 'Escape') {
        e.preventDefault();
        closePicker();
        return;
      }
      if (key === 'ArrowDown' || key === 'Enter') {
        e.preventDefault();
        if (key === 'Enter') choosePicker(state.picker.active);
        else { pickerSearch.blur(); movePicker(1); }
        return;
      }
      if (key === 'ArrowUp') {
        e.preventDefault();
        pickerSearch.blur();
        movePicker(-1);
        return;
      }
      return;
    }

    switch (key) {
      case 'ArrowDown': e.preventDefault(); movePicker(1); break;
      case 'ArrowUp': e.preventDefault(); movePicker(-1); break;
      case 'PageDown': e.preventDefault(); movePicker(6); break;
      case 'PageUp': e.preventDefault(); movePicker(-6); break;
      case 'Home': e.preventDefault(); state.picker.active = 0; renderPicker(); break;
      case 'End': e.preventDefault(); state.picker.active = state.picker.filtered.length - 1; renderPicker(); break;
      case 'Enter': case ' ': case 'OK': e.preventDefault(); choosePicker(state.picker.active); break;
      case 'Escape': case 'Backspace': e.preventDefault(); closePicker(); break;
      default: break;
    }
  }

  function keyToAction(e) {
    var key = e.key || '';
    switch (key) {
      case 'ArrowUp': return 'up';
      case 'ArrowDown': return 'down';
      case 'ArrowLeft': return 'left';
      case 'ArrowRight': return 'right';
      case 'Enter': case ' ': return 'ok';
      case 'Escape': return 'back';
      case 'Backspace': return 'back';
      case 'MediaPlayPause': return 'playpause';
      case 'MediaPlay': case 'MediaPause': return 'playpause';
      case 'ChannelUp': return 'chup';
      case 'ChannelDown': return 'chdown';
      case 'MediaTrackNext': return 'chup';
      case 'MediaTrackPrevious': return 'chdown';
      case '?': return 'help';
      default: break;
    }
    var lk = key.toLowerCase();
    if (lk === 'm') return 'mute';
    if (lk === 'f') return 'full';
    if (lk === 'l') return 'sidebar';
    if (lk === '/' || lk === 's') return 'search';
    if (lk === 'h') return 'help';

    var code = e.keyCode || e.which || 0;
    var map = {
      4: 'back', 8: 'back', 13: 'ok', 19: 'up', 20: 'down', 21: 'left', 22: 'right',
      23: 'ok', 27: 'back', 33: 'chup', 34: 'chdown', 37: 'left', 38: 'up', 39: 'right',
      40: 'down', 66: 'ok', 85: 'playpause', 126: 'playpause', 127: 'playpause', 415: 'playpause', 427: 'chup',
      428: 'chdown', 461: 'back', 10009: 'back', 10252: 'playpause'
    };
    return map[code] || '';
  }

  function handleAction(name, e) {
    if (e) e.preventDefault();
    resumeAudioGraph();
    if (!radioArt.hidden) ensureAnalyser();
    if (state.autoHidden) {
      if (name === 'ok') {
        restoreWindowsAndFocus();
        return;
      }
      wakeUi();
      if (name === 'back') return;
    } else {
      scheduleAutoHide();
    }
    switch (name) {
      case 'up':
        if (!isSidebarHidden() && state.filterFocus >= 0) break;
        if (!isSidebarHidden() && isTopGridRow()) { enterFilterFocus(); break; }
        moveSelection(0, -1);
        break;
      case 'down':
        if (!isSidebarHidden() && state.filterFocus >= 0) {
          clearFilterFocus();
          markSelection(true);
          try { list.focus({ preventScroll: true }); }
          catch (e) { try { list.focus(); } catch (e2) { /* ignore */ } }
          break;
        }
        moveSelection(0, 1);
        break;
      case 'ok':
        if (state.error) retryCurrent();
        else if (state.helpOpen) closeHelp();
        else if (!isSidebarHidden() && state.filterFocus >= 0) activateFilterFocus();
        else if (!isSidebarHidden()) playSelected();
        else if (!controls.hidden) {
          if (state.toolbarFocus >= 0) activateToolbarFocus();
          else setToolbarFocus(0);
        } else playSelected();
        break;
      case 'playpause': ensurePlaying(); break;
      case 'chup': zap(1); break;
      case 'chdown': zap(-1); break;
      case 'left':
        if (!isSidebarHidden() && state.filterFocus >= 0) { moveFilterFocus(-1); break; }
        if (!isSidebarHidden()) { moveSelection(-1, 0); break; }
        if (!controls.hidden) moveToolbarFocus(-1);
        break;
      case 'right':
        if (!isSidebarHidden() && state.filterFocus >= 0) { moveFilterFocus(1); break; }
        if (!isSidebarHidden()) { moveSelection(1, 0); break; }
        if (!controls.hidden) moveToolbarFocus(1);
        break;
      case 'back':
        if (!backAction()) setSidebar(true);
        break;
      case 'mute': toggleMute(); break;
      case 'full': toggleFullscreen(); break;
      case 'sidebar': toggleSidebar(); break;
      case 'search': focusSearch(); break;
      case 'help': openHelp(); break;
      default: break;
    }
  }

  function backAction() {
    if (state.autoHidden) { wakeUi(); return true; }
    if (state.helpOpen) { closeHelp(); return true; }
    if (state.picker) { closePicker(); return true; }
    if (document.fullscreenElement) {
      if (document.exitFullscreen) document.exitFullscreen().catch(function () {});
      return true;
    }
    if (state.toolbarFocus >= 0) { clearToolbarFocus(); return true; }
    if (state.filterFocus >= 0) { clearFilterFocus(); return true; }
    if (!isSidebarHidden()) { setSidebar(false); return true; }
    return false;
  }

  function onKey(e) {
    if (e.defaultPrevented) return;
    if (e.ctrlKey || e.altKey || e.metaKey) return;

    if (state.autoHidden) {
      var wakeAction = keyToAction(e);
      if (wakeAction === 'ok') {
        e.preventDefault();
        restoreWindowsAndFocus();
        return;
      }
      wakeUi();
      if (wakeAction === 'back') {
        e.preventDefault();
        return;
      }
    } else {
      scheduleAutoHide();
    }

    if (state.helpOpen) {
      if (e.key === 'Escape' || e.key === 'Enter' || e.key === ' ' || e.key === 'Backspace') {
        e.preventDefault();
        closeHelp();
      }
      return;
    }
    if (state.picker) { handlePickerKey(e); return; }
    if (!isSidebarHidden() && (e.key === 'PageDown' || e.key === 'PageUp')) {
      e.preventDefault();
      changePage(e.key === 'PageUp' ? -1 : 1);
      return;
    }

    // While the guide filter bar has custom focus, handle the remote/keyboard
    // action here. Otherwise a focused <button> or a leftover input focus can
    // swallow OK/Enter before activateFilterFocus() is reached.
    if (!isSidebarHidden() && state.filterFocus >= 0) {
      var filterAction = keyToAction(e);
      if (filterAction) {
        e.preventDefault();
        handleAction(filterAction, e);
        return;
      }
    }

    var t = e.target;
    if (t && (t.tagName === 'INPUT' || t.tagName === 'TEXTAREA' || t.tagName === 'SELECT' || t.isContentEditable)) {
      // If the guide is already closed, this is a hidden search/filter field
      // left over from earlier — do not let it swallow the remote keys.
      if (!isSidebarHidden()) return;
      try { t.blur(); } catch (err) { /* ignore */ }
    }
    if (t && t.tagName === 'BUTTON' && (e.key === 'Enter' || e.key === ' ')) {
      return;
    }

    var action = keyToAction(e);
    if (!action) return;
    handleAction(action, e);
  }

  function handleRemoteKey(key) {
    var name = String(key || '').trim().toLowerCase();
    var map = {
      arrowup: 'up', up: 'up', dpad_up: 'up',
      arrowdown: 'down', down: 'down', dpad_down: 'down',
      arrowleft: 'left', left: 'left', dpad_left: 'left',
      arrowright: 'right', right: 'right', dpad_right: 'right',
      enter: 'ok', ok: 'ok', select: 'ok', space: 'ok', ' ': 'ok', dpad_center: 'ok', center: 'ok',
      back: 'back', goback: 'back', browserback: 'back', escape: 'back', backspace: 'back',
      channelup: 'chup', chup: 'chup', pageup: 'chup',
      channeldown: 'chdown', chdown: 'chdown', pagedown: 'chdown',
      mediaplaypause: 'playpause', playpause: 'playpause', play: 'playpause', pause: 'playpause',
      mediaplay: 'playpause', mediapause: 'playpause', mute: 'mute'
    };
    if (name === 'back') return backAction();
    if (map[name]) { handleAction(map[name], null); return true; }
    return true;
  }

  /* ---------- wiring ---------- */
  if (prevPage) prevPage.addEventListener('click', function () { changePage(-1); });
  if (nextPage) nextPage.addEventListener('click', function () { changePage(1); });

  list.addEventListener('click', function (e) {
    var row = e.target.closest ? e.target.closest('.ch') : null;
    if (!row) return;
    var c = byId.get(row.dataset.id);
    if (!c) return;
    selectChannel(c, false);
    playChannel(c);
  });

  function notifyNativeInput(on) {
    try {
      if (window.PowerTVNative && PowerTVNative.setInputFocused) {
        PowerTVNative.setInputFocused(!!on);
      }
    } catch (e) { /* ignore */ }
  }
  function notifyNativeKeyboard() {
    try {
      if (window.PowerTVNative && PowerTVNative.showKeyboard) PowerTVNative.showKeyboard();
    } catch (e) { /* ignore */ }
  }
  function notifyNativePlaying(playing) {
    try {
      if (window.PowerTVNative && PowerTVNative.setPlaying) {
        PowerTVNative.setPlaying(!!playing);
      }
    } catch (e) { /* ignore */ }
  }
  search.addEventListener('focus', function () {
    notifyNativeInput(true);
    // Keep the guide visible while the user is typing a search.
    clearTimeout(state.idleTimer);
    state.idleTimer = 0;
  });
  search.addEventListener('blur', function () {
    notifyNativeInput(false);
    scheduleAutoHide();
  });

  search.addEventListener('input', function () {
    state.filtersTouched = true;
    state.query = search.value;
    clearSearch.hidden = !state.query;
    clearTimeout(state.searchTimer);
    state.searchTimer = setTimeout(function () { applyFilters(true); }, 130);
  });
  search.addEventListener('keydown', function (e) {
    if (e.key === 'Escape') {
      e.preventDefault();
      search.value = '';
      state.query = '';
      clearSearch.hidden = true;
      applyFilters(true);
      search.blur();
      return;
    }
    if (e.key === 'ArrowDown') {
      e.preventDefault();
      search.blur();
      if (state.filtered.length) {
        if (state.selectedId === null) state.selectedId = state.filtered[0].id;
        markSelection(true);
        try { list.focus({ preventScroll: true }); }
        catch (err) { try { list.focus(); } catch (err2) { /* ignore */ } }
      }
      return;
    }
    if (e.key === 'ArrowUp') {
      e.preventDefault();
      search.blur();
      if (state.filtered.length) {
        selectChannel(state.filtered[state.filtered.length - 1], true);
      }
      return;
    }
    if (e.key === 'Enter') {
      e.preventDefault();
      search.blur();
      playSelected();
    }
  });
  clearSearch.addEventListener('click', function () {
    search.value = '';
    state.query = '';
    clearSearch.hidden = true;
    applyFilters(true);
    search.focus();
  });

  catBtn.addEventListener('click', function () { openPicker('cat', catBtn); });
  countryBtn.addEventListener('click', function () { openPicker('country', countryBtn); });
  typeSwitch.addEventListener('click', function (e) {
    var b = e.target.closest ? e.target.closest('.tsw') : null;
    if (!b) return;
    setKind(b.dataset.kind);
  });
  favBtn.addEventListener('click', toggleFavFilter);
  favNowBtn.addEventListener('click', toggleFavoriteCurrent);
  $('pickerClose').addEventListener('click', closePicker);
  pickerSearch.addEventListener('input', function () { state.picker.active = 0; renderPicker(); });
  pickerList.addEventListener('click', function (e) {
    var b = e.target.closest ? e.target.closest('.pop-opt') : null;
    if (!b) return;
    choosePicker(Number(b.dataset.i));
  });

  function resetFilters() {
    state.filtersTouched = true;
    state.query = '';
    state.cat = 'all';
    state.country = 'all';
    state.kind = 'all';
    state.favOnly = false;
    search.value = '';
    clearSearch.hidden = true;
    applyFilters(true);
  }
  resetBtn.addEventListener('click', resetFilters);

  splashPlay.addEventListener('click', function (e) {
    e.stopPropagation();
    if (state.error) retryCurrent();
    else playSelected();
  });
  splash.addEventListener('click', function () {
    if (!splash.hidden) {
      if (state.error) retryCurrent();
      else playSelected();
    }
  });

  muteBtn.addEventListener('click', toggleMute);
  fullBtn.addEventListener('click', toggleFullscreen);
  sideBtn.addEventListener('click', function () { setSidebar(true); });
  openSb.addEventListener('click', function () { setSidebar(true); });
  closeSb.addEventListener('click', function () { setSidebar(false); });
  $('helpBtn').addEventListener('click', openHelp);
  $('helpClose').addEventListener('click', closeHelp);
  help.addEventListener('click', function (e) {
    if (e.target === help) closeHelp();
  });
  stageError.addEventListener('click', function () { retryCurrent(); });

  document.addEventListener('click', function (e) {
    clearToolbarFocus();
    if (state.picker && !e.target.closest('#picker') && !e.target.closest('.fbtn')) {
      closePicker();
    }
    var b = e.target.closest ? e.target.closest('button') : null;
    if (b && e.detail > 0) {
      setTimeout(function () { b.blur(); }, 0);
    }
  });

  document.addEventListener('keydown', onKey);

  function noteActivity() {
    resumeAudioGraph();
    if (!radioArt.hidden) ensureAnalyser();
    if (state.autoHidden) wakeUi();
    else scheduleAutoHide();
  }
  document.addEventListener('mousemove', noteActivity, { passive: true });
  document.addEventListener('pointermove', noteActivity, { passive: true });
  document.addEventListener('pointerdown', noteActivity, { passive: true });
  document.addEventListener('touchstart', noteActivity, { passive: true });
  document.addEventListener('touchmove', noteActivity, { passive: true });
  document.addEventListener('wheel', noteActivity, { passive: true });
  document.addEventListener('scroll', noteActivity, true);

  video.addEventListener('playing', function () {
    setLoading(false);
    hideError();
    markChannelReady();
    updateFavNow();
    notifyNativePlaying(true);
    state.intentPlaying = true;
    resumeAudioGraph();
    if (!radioArt.hidden) ensureAnalyser();
    if (!state.idleTimer && !state.autoHidden) scheduleAutoHide();
    saveSession();
  });
  video.addEventListener('play', function () {
    state.intentPlaying = true;
    if (!state.idleTimer && !state.autoHidden) scheduleAutoHide();
  });
  video.addEventListener('pause', function () {
    notifyNativePlaying(false);
    updateFavNow();
    clearTimeout(state.idleTimer);
    state.idleTimer = 0;
    if (state.autoHidden) wakeUi();
    else scheduleAutoHide();
    saveSession();
  });
  video.addEventListener('ended', function () {
    notifyNativePlaying(false);
    updateFavNow();
  });
  video.addEventListener('waiting', function () {
    if (state.playingId !== null) setLoading(true);
  });
  video.addEventListener('canplay', function () { markChannelReady(); });
  video.addEventListener('volumechange', function () {
    updateMuteIcon();
    saveSession();
  });
  video.addEventListener('error', function () {
    if (state.hls) return;
    if (!video.getAttribute('src')) return;
    if (state.playingId === null) return;
    var current = currentPlayingChannel();
    var isRadio = current && isRadioChannel(current);
    if (isRadio) {
      // Some devices report a decoder warning for audio-only streams while
      // playback continues; only treat it as fatal when the clock stops.
      var errId = state.playingId;
      setTimeout(function () {
        if (String(state.playingId) !== String(errId)) return;
        if (!video.paused && video.readyState >= 2 && video.currentTime > 0.2) return;
        showError('The channel may be offline, geo-blocked, or refusing this connection.');
      }, 1500);
      return;
    }
    showError('The channel may be offline, geo-blocked, or refusing this connection.');
  });

  window.addEventListener('pagehide', function () {
    notifyNativePlaying(false);
    saveSession();
  });
  window.addEventListener('beforeunload', saveSession);
  document.addEventListener('visibilitychange', function () {
    if (document.visibilityState === 'hidden') {
      saveSession();
      clearTimeout(state.idleTimer);
      state.idleTimer = 0;
    } else {
      resumeAudioGraph();
      if (!radioArt.hidden) {
        ensureAnalyser();
        startWave();
      }
      if (state.intentPlaying && video.paused && !state.error) ensurePlaying();
      scheduleAutoHide();
    }
  });

  function updateFullIcon() {
    var on = !!document.fullscreenElement;
    fullBtn.innerHTML = icon(on ? 'compress' : 'expand');
    fullBtn.title = on ? 'Exit fullscreen (F)' : 'Fullscreen (F)';
  }
  document.addEventListener('fullscreenchange', updateFullIcon);

  window.addEventListener('resize', function () {
    if (state.picker) positionPicker();
    if (!radioArt.hidden) resizeWave();
  });
  if (mq) {
    var onChange = function () {
      setSidebar(!mq.matches);
    };
    if (mq.addEventListener) mq.addEventListener('change', onChange);
    else if (mq.addListener) mq.addListener(onChange);
  }

  window.powerplayxHandleRemoteKey = handleRemoteKey;
  window.powerplayerHandleRemoteKey = handleRemoteKey;
  window.webplayerRemoteKey = handleRemoteKey;
  window.powerplayxHandleBack = function () { return backAction(); };

  /* ---------- boot ---------- */
  (function boot() {
    if (PW.error) toast(PW.error, 5000);
    updateMuteIcon();
    if (!channels.length) {
      brandSub.textContent = 'No channels loaded';
      listCount.textContent = '0 channels';
      if (bootMeta) bootMeta.textContent = 'No channel data received.';
      renderList();
      updateSplash();
      setSidebar(!(mq && mq.matches));
      hideBoot();
      return;
    }

    state.failed = readFailed();
    var saved = readSession();
    if (saved) {
      if (typeof saved.query === 'string') {
        state.query = saved.query;
        search.value = saved.query;
        clearSearch.hidden = !saved.query;
      }
      if (saved.cat && (saved.cat === 'all' || CATS.has(saved.cat))) state.cat = saved.cat;
      if (saved.country && (saved.country === 'all' || COUNTRIES.has(saved.country))) state.country = saved.country;
      if (saved.muted) video.muted = true;
      if (saved.favOnly) state.favOnly = true;
    }
    // The PHP page always starts with the type filter showing All (TV + Radio).
    // Do not restore a previous TV/Radio-only session.
    state.kind = 'all';

    var stored = (saved && saved.url) ? saved.url : lastUrl();
    var initial = null;
    for (var i = 0; i < channels.length; i++) {
      if (channels[i].url === stored) { initial = channels[i]; break; }
    }
    if (!initial) initial = channels[0];
    state.selectedId = initial.id;

    setSidebar(!(mq && mq.matches));
    applyFilters(false);
    updateSplash();
    updateMuteIcon();
    state.ready = true;

    if (saved && saved.playing && saved.url) {
      var resume = null;
      for (var r = 0; r < channels.length; r++) {
        if (channels[r].url === saved.url) { resume = channels[r]; break; }
      }
      if (resume) playChannel(resume, true);
    } else if (!saved) {
      autoDetectCountry();
    }

    var sel = list.querySelector('.ch.selected');
    if (sel) sel.scrollIntoView({ block: 'nearest' });
    hideBoot();
  })();
})();
</script>
</body>
</html>
