import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { Readable } from 'node:stream';
import { fileURLToPath } from 'node:url';
import express, { Request, Response } from 'express';
import { createServer as createViteServer } from 'vite';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const PRIMARY_HOSTS = [
  'https://h5-api.aoneroom.com',
  'https://movie-box.co',
  'https://themoviebox.xyz',
  'https://moviebox01.com',
  'https://moviebox.ph',
];

const SPORTS_HOST = 'https://h5-sport-api.aoneroom.com';
const CHROME_UA =
  'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36';
const DEFAULT_REFERER = 'https://movie-box.co/';

// Strict host suffix allowlist for proxying remote video/caption streams safely
const ALLOWED_MEDIA_HOST_SUFFIXES = [
  '.hakunaymatata.com',
  '.aoneroom.com',
  '.movie-box.co',
  '.themoviebox.xyz',
  '.moviebox01.com',
  '.moviebox.ph',
  '.123movienow.cc',
  '.cdngslb.com',
  '.akamaized.net',
  '.cloudfront.net',
];

let sessionBearerToken = '';
let preferredHostIdx = 0;

interface CacheEntry<T> {
  value: T;
  expiresAt: number;
}

const apiCache = new Map<string, CacheEntry<unknown>>();
const CACHE_TTL_MS = 120_000;

function getCached<T>(key: string): T | null {
  const entry = apiCache.get(key);
  if (!entry) return null;
  if (Date.now() < entry.expiresAt) return entry.value as T;
  apiCache.delete(key);
  return null;
}

function setCached<T>(key: string, value: T, ttlMs = CACHE_TTL_MS): void {
  if (apiCache.size > 200) {
    const firstKey = apiCache.keys().next().value;
    if (firstKey) apiCache.delete(firstKey);
  }
  apiCache.set(key, { value, expiresAt: Date.now() + ttlMs });
}

function generateClientToken(): string {
  const ts = Math.floor(Date.now() / 1000);
  const reversed = String(ts).split('').reverse().join('');
  const digest = crypto.createHash('md5').update(reversed, 'utf8').digest('hex');
  return `${ts},${digest}`;
}

function buildHeaders(referer = DEFAULT_REFERER, includeBearer = true): Record<string, string> {
  const headers: Record<string, string> = {
    'User-Agent': CHROME_UA,
    Accept: 'application/json',
    Referer: referer,
    Origin: 'https://movie-box.co',
    'X-Client-Info': JSON.stringify({ timezone: 'Asia/Dhaka' }),
    'X-Vip-Restrict': '0',
    'X-No-High-Risk-Restrict': '1',
    'X-Request-Lang': 'en',
    'X-Forwarded-For': '103.106.238.10',
    'X-Real-IP': '103.106.238.10',
  };
  if (includeBearer && sessionBearerToken) {
    headers.Authorization = `Bearer ${sessionBearerToken}`;
  } else {
    headers['X-Client-Token'] = generateClientToken();
  }
  return headers;
}

function captureSessionToken(res: globalThis.Response): void {
  const xUser = res.headers.get('x-user');
  if (xUser) {
    try {
      const parsed = JSON.parse(xUser);
      if (typeof parsed?.token === 'string' && parsed.token.trim()) {
        sessionBearerToken = parsed.token.trim();
        return;
      }
    } catch {
      // ignore malformed x-user
    }
  }
  const setCookie = res.headers.get('set-cookie') || '';
  const match = setCookie.match(/(?:^|;\s*)token=([^;]+)/);
  if (match?.[1]) {
    sessionBearerToken = match[1].trim();
  }
}

async function bootstrapSession(): Promise<void> {
  if (sessionBearerToken) return;
  for (let i = 0; i < 3; i++) {
    const host = PRIMARY_HOSTS[(preferredHostIdx + i) % PRIMARY_HOSTS.length];
    try {
      const res = await fetch(`${host}/wefeed-h5api-bff/subject/everyone-search`, {
        headers: buildHeaders(DEFAULT_REFERER, false),
        signal: AbortSignal.timeout(4000),
      });
      captureSessionToken(res);
      if (sessionBearerToken) {
        preferredHostIdx = (preferredHostIdx + i) % PRIMARY_HOSTS.length;
        return;
      }
    } catch {
      // try next mirror
    }
  }
}

async function mbFetchJson(
  endpointPath: string,
  options: {
    method?: 'GET' | 'POST';
    query?: Record<string, string>;
    body?: Record<string, unknown>;
    referer?: string;
    sports?: boolean;
    requireBearer?: boolean;
  } = {}
): Promise<any> {
  const { method = 'GET', query = {}, body, referer = DEFAULT_REFERER, sports = false, requireBearer = false } = options;

  if (requireBearer && !sports && !sessionBearerToken) {
    await bootstrapSession();
  }

  const hosts = sports
    ? [SPORTS_HOST]
    : PRIMARY_HOSTS.map((_, offset) => PRIMARY_HOSTS[(preferredHostIdx + offset) % PRIMARY_HOSTS.length]);

  let lastErr: Error | null = null;
  for (let idx = 0; idx < hosts.length; idx++) {
    const host = hosts[idx];
    const url = new URL(endpointPath, host);
    for (const [k, v] of Object.entries(query)) {
      if (v) url.searchParams.set(k, v);
    }

    try {
      const headers = buildHeaders(referer, !sports);
      if (method === 'POST') {
        headers['Content-Type'] = 'application/json; charset=utf-8';
      }

      const res = await fetch(url.toString(), {
        method,
        headers,
        body: method === 'POST' ? JSON.stringify(body ?? {}) : undefined,
        signal: AbortSignal.timeout(7000),
      });

      captureSessionToken(res);
      const text = await res.text();
      if (!res.ok || !text) {
        if (!sports && (res.status === 400 || res.status === 401) && text.toLowerCase().includes('token')) {
          sessionBearerToken = '';
          await bootstrapSession();
        }
        lastErr = new Error(`Upstream ${host} returned HTTP ${res.status}`);
        continue;
      }
      const json = JSON.parse(text);
      if (json && (json.code === 0 || json.data)) {
        if (!sports) {
          const foundIdx = PRIMARY_HOSTS.indexOf(host);
          if (foundIdx >= 0) preferredHostIdx = foundIdx;
        }
        return json;
      }
      lastErr = new Error(`Unexpected response from ${host}`);
    } catch (err) {
      lastErr = err instanceof Error ? err : new Error(String(err));
    }
  }

  throw lastErr ?? new Error('Upstream MovieBox servers unreachable');
}

function isAllowedMediaUrl(rawUrl: string): URL | null {
  try {
    const parsed = new URL(rawUrl);
    if (parsed.protocol !== 'https:') return null;
    const host = parsed.hostname.toLowerCase();
    // Block IP literals, localhost, and private/link-local addresses
    if (
      host === 'localhost' ||
      host.endsWith('.local') ||
      /^[\d.]+$/.test(host) ||
      host.includes(':')
    ) {
      return null;
    }
    const allowed = ALLOWED_MEDIA_HOST_SUFFIXES.some(
      (suffix) => host === suffix.slice(1) || host.endsWith(suffix)
    );
    return allowed ? parsed : null;
  } catch {
    return null;
  }
}

export interface LiveMediaItem {
  id: string;
  title: string;
  detailPath: string;
  category: 'Movie' | 'TV' | 'Anime' | 'ShortTV';
  subjectType: number;
  year: string;
  releaseDate?: string;
  bookedCount?: number;
  country: string;
  rating: string;
  languageTag: string;
  genres: string[];
  poster: string;
  backdrop: string;
  synopsis: string;
  duration: string;
  trailerUrl?: string;
  maxSeason?: number;
  maxEpisode?: number;
}

const MATURE_WORDS = ['adult18plus', '18+', 'hentai', 'porn', 'xxx', 'nsfw', 'erotic'];

function isSafeTitle(text: string): boolean {
  const lower = text.toLowerCase();
  return !MATURE_WORDS.some((w) => lower.includes(w));
}

function normalizeSubject(raw: any): LiveMediaItem | null {
  if (!raw || typeof raw !== 'object') return null;
  const sub = raw.subject && typeof raw.subject === 'object' ? raw.subject : raw;
  const title = String(sub.title || sub.name || raw.title || '').trim();
  const id = String(sub.subjectId || sub.id || raw.subjectId || '').trim();
  if (!title || !id || !isSafeTitle(title)) return null;

  const coverUrl =
    (typeof sub.cover === 'string' ? sub.cover : sub.cover?.url) ||
    (typeof raw.image === 'string' ? raw.image : raw.image?.url) ||
    sub.poster ||
    '';
  const backdropUrl =
    (typeof raw.image === 'string' ? raw.image : raw.image?.url) ||
    (typeof sub.stills === 'string' ? sub.stills : sub.stills?.url) ||
    coverUrl;

  if (!coverUrl) return null;

  const genreRaw = sub.genre || sub.genres || '';
  const genres: string[] = Array.isArray(genreRaw)
    ? genreRaw.map((g: any) => String(typeof g === 'string' ? g : g?.name || '').trim()).filter(Boolean)
    : String(genreRaw)
        .split(/[,/|]/)
        .map((s) => s.trim())
        .filter(Boolean);

  if (!isSafeTitle(genres.join(' '))) return null;

  const subjectType = Number(sub.subjectType || raw.subjectType || 1);
  const hasAnime = genres.some((g) => g.toLowerCase() === 'anime');
  let category: LiveMediaItem['category'] = 'Movie';
  if (subjectType === 6 || subjectType === 7) category = 'ShortTV';
  else if (hasAnime) category = 'Anime';
  else if (subjectType === 2) category = 'TV';

  const releaseDate = String(sub.releaseDate || '').trim();
  const year = releaseDate.slice(0, 4).match(/^\d{4}$/) ? releaseDate.slice(0, 4) : '';
  const ratingRaw = String(sub.imdbRatingValue || sub.rating || '').trim();
  const rating = ratingRaw && ratingRaw !== '0' && ratingRaw !== '0.0' ? ratingRaw.slice(0, 4) : '';

  const bracketMatch = title.match(/\[(Hindi|Bengali|Bangla|English|Dual Audio|Tamil|Telugu|Sub|Dub)\]/i);
  const languageTag = String(sub.corner || bracketMatch?.[1] || (category === 'Anime' ? 'Sub' : 'HD')).slice(0, 18);

  const durSec = Number(sub.duration || 0);
  const duration =
    durSec > 60
      ? durSec >= 3600
        ? `${Math.floor(durSec / 3600)}h ${Math.floor((durSec % 3600) / 60)}m`
        : `${Math.floor(durSec / 60)}m`
      : category === 'TV' || category === 'Anime'
        ? 'Series'
        : 'HD';

  const rawTrailerUrl = String(sub.trailer?.videoAddress?.url || '').trim();
  const trailerUrl = rawTrailerUrl && isAllowedMediaUrl(rawTrailerUrl) ? rawTrailerUrl : undefined;

  return {
    id,
    title,
    detailPath: String(sub.detailPath || raw.detailPath || 'movie').replace(/^\/+/, ''),
    category,
    subjectType,
    year,
    releaseDate: releaseDate || undefined,
    bookedCount: Number(sub.appointmentCnt || raw.appointmentCnt || sub.bookedCount || 0) || undefined,
    country: String(sub.countryName || sub.country || '').trim(),
    rating,
    languageTag,
    genres: genres.slice(0, 4),
    poster: String(coverUrl).trim(),
    backdrop: String(backdropUrl || coverUrl).trim(),
    synopsis: String(sub.description || sub.overview || '').trim(),
    duration,
    trailerUrl,
    maxSeason: Number(sub.updateInfo?.maxSe || sub.season || 0) || undefined,
    maxEpisode: Number(sub.updateInfo?.maxEp || 0) || undefined,
  };
}

function dedupeItems(items: LiveMediaItem[]): LiveMediaItem[] {
  const seen = new Set<string>();
  const out: LiveMediaItem[] = [];
  for (const item of items) {
    if (!seen.has(item.id)) {
      seen.add(item.id);
      out.push(item);
    }
  }
  return out;
}

function sanitizeId(raw: unknown): string {
  const str = String(raw || '').trim();
  return /^[a-zA-Z0-9_-]{1,64}$/.test(str) ? str : '';
}

function sanitizePath(raw: unknown): string {
  const str = String(raw || '').trim().replace(/^\/+/, '');
  return /^[a-zA-Z0-9/_-]{1,180}$/.test(str) ? str : 'movie';
}

function clampInt(raw: unknown, min: number, max: number, fallback: number): number {
  const n = Number.parseInt(String(raw ?? ''), 10);
  if (Number.isNaN(n)) return fallback;
  return Math.max(min, Math.min(max, n));
}

async function startServer() {
  const app = express();
  app.disable('x-powered-by');
  app.use(express.json({ limit: '64kb' }));

  // 1. Live MovieBox Home Feed (Real Banners, Real Sections, Real Trending, Real Ranking, Upcoming, Live Matches)
  app.get('/api/home', async (_req: Request, res: Response) => {
    const cached = getCached<any>('home');
    if (cached) return res.json(cached);

    try {
      const [homeJson, trendingJson, rankingJson, upcomingJson, sportsJson] = await Promise.all([
        mbFetchJson('/wefeed-h5api-bff/home', { query: { host: 'movie-box.co' } }),
        mbFetchJson('/wefeed-h5api-bff/subject/trending', { query: { page: '1', perPage: '24' } }).catch(() => null),
        mbFetchJson('/wefeed-h5api-bff/ranking-list/content', {
          query: { id: '872031290915189720', page: '1', perPage: '18' },
        }).catch(() => null),
        mbFetchJson('/wefeed-h5api-bff/upcoming-subject-list', { query: { page: '1', perPage: '12' } }).catch(() => null),
        mbFetchJson('/wefeed-h5api-bff/live/match-list-v5', { sports: true }).catch(() => null),
      ]);

      const operatingList: any[] = Array.isArray(homeJson?.data?.operatingList) ? homeJson.data.operatingList : [];
      const banners: LiveMediaItem[] = [];
      const appointmentItems: LiveMediaItem[] = [];
      const sections: { id: string; title: string; items: LiveMediaItem[] }[] = [];
      const seenTitles = new Set<string>();

      const rawPlatforms: any[] = Array.isArray(homeJson?.data?.platformList) ? homeJson.data.platformList : [];
      const platforms = rawPlatforms
        .map((p: any) => ({
          name: String(p?.name || '').trim(),
          uploadBy: String(p?.uploadBy || '').trim(),
        }))
        .filter((p) => p.name && !/vivamax|18\+|adult/i.test(p.name));

      for (let i = 0; i < operatingList.length; i++) {
        const op = operatingList[i];
        const opType = String(op?.type || '').toUpperCase();
        if (opType === 'BANNER' && Array.isArray(op?.banner?.items)) {
          for (const bItem of op.banner.items) {
            const norm = normalizeSubject(bItem);
            if (norm) banners.push(norm);
          }
          continue;
        }
        if (opType === 'APPOINTMENT_LIST' && Array.isArray(op?.subjects)) {
          const parsedAppt = dedupeItems(op.subjects.map(normalizeSubject).filter(Boolean) as LiveMediaItem[]);
          appointmentItems.push(...parsedAppt);
          continue;
        }

        const rawItems =
          Array.isArray(op?.subjects) && op.subjects.length > 0
            ? op.subjects
            : Array.isArray(op?.customData?.items) && op.customData.items.length > 0
              ? op.customData.items
              : [];

        if (rawItems.length > 0) {
          const cleanTitle = String(op.title || 'Featured').replace(/^[^\w\s🔥★🎄🔔💓]+/g, '').trim() || 'Featured';
          const titleKey = cleanTitle.toLowerCase();
          if (seenTitles.has(titleKey) || !isSafeTitle(cleanTitle)) continue;
          const parsed = dedupeItems(rawItems.map(normalizeSubject).filter(Boolean) as LiveMediaItem[]);
          if (parsed.length >= 3) {
            seenTitles.add(titleKey);
            sections.push({
              id: `sec-${i}`,
              title: cleanTitle,
              items: parsed.slice(0, 18),
            });
          }
        }
      }

      const rawTrending = trendingJson?.data?.subjectList || trendingJson?.data?.items || [];
      const trending = dedupeItems((Array.isArray(rawTrending) ? rawTrending : []).map(normalizeSubject).filter(Boolean) as LiveMediaItem[]);

      const rawRanking = rankingJson?.data?.subjectList || rankingJson?.data?.items || [];
      const rankings = dedupeItems((Array.isArray(rawRanking) ? rawRanking : []).map(normalizeSubject).filter(Boolean) as LiveMediaItem[]);

      const rawUpcoming = upcomingJson?.data?.subjectList || upcomingJson?.data?.items || [];
      let upcoming = dedupeItems([
        ...appointmentItems,
        ...((Array.isArray(rawUpcoming) ? rawUpcoming : []).map(normalizeSubject).filter(Boolean) as LiveMediaItem[]),
      ]);
      if (upcoming.length === 0) {
        const releaseSec = sections.find((s) => /new release|returning|coming|2026/i.test(s.title));
        if (releaseSec) upcoming = releaseSec.items.slice(0, 12);
      }

      const rawMatches = Array.isArray(sportsJson?.data?.list) ? sportsJson.data.list : [];
      const liveMatches = rawMatches.slice(0, 10).map((m: any, idx: number) => ({
        id: String(m?.id || m?.matchId || `sp-${idx}`),
        league: String(m?.league || m?.tournamentName || m?.competitionName || 'Football').trim(),
        home: String(m?.team1?.name || m?.homeTeamName || 'Home').trim(),
        away: String(m?.team2?.name || m?.awayTeamName || 'Away').trim(),
        homeLogo: String(m?.team1?.avatar || m?.homeTeamLogo || '').trim(),
        awayLogo: String(m?.team2?.avatar || m?.awayTeamLogo || '').trim(),
        homeScore: String(m?.team1?.score ?? m?.homeScore ?? '0'),
        awayScore: String(m?.team2?.score ?? m?.awayScore ?? '0'),
        startTime: String(m?.startTime || m?.matchTime || '').trim(),
        status: String(m?.statusText || m?.matchStatus || (m?.status === 1 ? 'LIVE' : 'Scheduled')).trim(),
        isLive: Number(m?.status) === 1 || String(m?.statusText || '').toLowerCase().includes('live'),
      }));

      const payload = {
        banners: dedupeItems(banners.length > 0 ? banners : trending).slice(0, 8),
        trending: trending.slice(0, 18),
        rankings: (rankings.length > 0 ? rankings : trending).slice(0, 12),
        upcoming: upcoming.slice(0, 12),
        platforms,
        liveMatches,
        sections: sections.slice(0, 16),
      };

      setCached('home', payload, 120_000);
      res.json(payload);
    } catch {
      res.status(502).json({ error: 'Unable to load live MovieBox catalog right now.' });
    }
  });

  // 2. Live Category / Genre / Country / OTT Platform / Sort Filter (All 10 MovieBox Channels)
  app.get('/api/filter', async (req: Request, res: Response) => {
    const category = String(req.query.category || 'Movie').trim().slice(0, 32);
    const reqGenre = String(req.query.genre || '').trim().replace(/[^a-zA-Z0-9 -]/g, '').slice(0, 32);
    const reqCountry = String(req.query.country || '').trim().replace(/[^a-zA-Z0-9 -]/g, '').slice(0, 32);
    const reqPlatform = String(req.query.platform || '').trim().replace(/[^a-zA-Z0-9+ -]/g, '').slice(0, 32);
    const reqSort = String(req.query.sort || 'Hottest').trim();
    const sort = ['Hottest', 'Latest', 'HighestRating'].includes(reqSort) ? reqSort : 'Hottest';
    const page = clampInt(req.query.page, 1, 20, 1);

    const cacheKey = `filter:${category}:${reqGenre}:${reqCountry}:${reqPlatform}:${sort}:${page}`;
    const cached = getCached<any>(cacheKey);
    if (cached) return res.json(cached);

    try {
      const catLower = category.toLowerCase();
      let channelId = 1;
      let genre = reqGenre;
      if (catLower === 'tv' || catLower === 'series' || catLower === 'dramas') {
        channelId = 2;
      } else if (catLower === 'anime') {
        channelId = 2;
        if (!genre) genre = 'Anime';
      } else if (catLower === 'podcasts' || catLower === 'podcast') {
        channelId = 4;
      } else if (catLower === 'kids' || catLower === 'education') {
        channelId = 5;
      } else if (catLower === 'music') {
        channelId = 6;
      } else if (catLower === 'shorttv' || catLower === 'shorts') {
        channelId = 7;
      } else if (catLower === 'gaming' || catLower === 'clips') {
        channelId = 8;
      } else if (catLower === 'sports' || catLower === 'wrestling') {
        channelId = 9;
      } else if (catLower === 'lifestyle' || catLower === 'food') {
        channelId = 10;
      } else if (catLower === 'all') {
        channelId = 1;
      }

      const body: Record<string, unknown> = {
        channelId,
        page,
        perPage: 24,
        sort,
      };
      if (genre) body.genre = genre;
      if (reqCountry) body.country = reqCountry;
      if (reqPlatform) body.classify = reqPlatform;

      const json = await mbFetchJson('/wefeed-h5api-bff/subject/filter', {
        method: 'POST',
        body,
      });

      const rawList = json?.data?.items || json?.data?.subjectList || [];
      const items = dedupeItems((Array.isArray(rawList) ? rawList : []).map(normalizeSubject).filter(Boolean) as LiveMediaItem[]);
      const payload = { items };
      setCached(cacheKey, payload, 120_000);
      res.json(payload);
    } catch {
      res.status(502).json({ error: 'Unable to load category items.' });
    }
  });

  // 3. Live Search
  app.get('/api/search', async (req: Request, res: Response) => {
    const q = String(req.query.q || '').trim().slice(0, 120);
    const page = clampInt(req.query.page, 1, 10, 1);

    if (!q) {
      try {
        const hotJson = await mbFetchJson('/wefeed-h5api-bff/subject/everyone-search');
        const hotList: string[] = (hotJson?.data?.everyoneSearch || hotJson?.data?.items || [])
          .map((x: any) => String(typeof x === 'string' ? x : x?.title || x?.word || '').trim())
          .filter((s: string) => s && isSafeTitle(s))
          .slice(0, 12);
        return res.json({ items: [], hotKeywords: hotList });
      } catch {
        return res.json({ items: [], hotKeywords: [] });
      }
    }

    const cacheKey = `search:${q.toLowerCase()}:${page}`;
    const cached = getCached<any>(cacheKey);
    if (cached) return res.json(cached);

    try {
      const json = await mbFetchJson('/wefeed-h5api-bff/subject/search', {
        method: 'POST',
        body: { keyword: q, page, perPage: 24, subjectType: 0 },
        requireBearer: true,
      });

      const rawList = json?.data?.items || json?.data?.subjectList || [];
      const items = dedupeItems((Array.isArray(rawList) ? rawList : []).map(normalizeSubject).filter(Boolean) as LiveMediaItem[]);
      const payload = { items };
      setCached(cacheKey, payload, 90_000);
      res.json(payload);
    } catch {
      res.status(502).json({ error: 'Search temporarily unavailable.' });
    }
  });

  // 4. Live Detail + Seasons + Related + Comments
  app.get('/api/detail', async (req: Request, res: Response) => {
    const subjectId = sanitizeId(req.query.subjectId);
    const detailPath = sanitizePath(req.query.detailPath);
    if (!subjectId) return res.status(400).json({ error: 'Invalid subjectId' });

    const cacheKey = `detail:${subjectId}:${detailPath}`;
    const cached = getCached<any>(cacheKey);
    if (cached) return res.json(cached);

    const referer = `https://movie-box.co/movies/${detailPath}?id=${subjectId}`;
    try {
      const [detailJson, recJson, commentsJson] = await Promise.all([
        mbFetchJson('/wefeed-h5api-bff/detail', {
          query: { subjectId, detailPath },
          referer,
        }).catch(() => null),
        mbFetchJson('/wefeed-h5api-bff/subject/detail-rec', {
          query: { subjectId, page: '1', perPage: '12' },
          referer,
        }).catch(() => null),
        mbFetchJson('/wefeed-h5api-bff/post/list/subject', {
          query: { id: subjectId, subjectId, page: '0', perPage: '15' },
          referer,
        }).catch(() => null),
      ]);

      const d = detailJson?.data || {};
      const subjectObj = d.subject || {};
      const resourceSeasons: { se: number; maxEp: number }[] = Array.isArray(d.resource?.seasons)
        ? d.resource.seasons
            .map((s: any) => ({ se: Number(s?.se || 1), maxEp: Number(s?.maxEp || 1) }))
            .filter((s: { se: number; maxEp: number }) => s.se > 0 && s.maxEp > 0)
        : [];

      const rawRec = recJson?.data?.items || recJson?.data?.subjectList || [];
      const related = dedupeItems((Array.isArray(rawRec) ? rawRec : []).map(normalizeSubject).filter(Boolean) as LiveMediaItem[]).slice(0, 12);

      const rawComments = commentsJson?.data?.list || commentsJson?.data?.items || [];
      const comments = (Array.isArray(rawComments) ? rawComments : [])
        .map((c: any) => ({
          author: String(c?.user?.nickname || c?.nickname || 'MovieBox User').trim(),
          text: String(c?.content || c?.title || '').trim(),
          likes: Number(c?.likeCount || 0),
        }))
        .filter((c: { text: string }) => c.text.length > 0)
        .slice(0, 12);

      const payload = {
        synopsis: String(subjectObj.description || '').trim(),
        uploader: String(d.resource?.uploadBy || 'MovieBox HD Vault').trim(),
        seasons: resourceSeasons,
        related,
        comments,
      };
      setCached(cacheKey, payload, 120_000);
      res.json(payload);
    } catch {
      res.status(502).json({ error: 'Unable to fetch details.' });
    }
  });

  // 5. Live Playable MP4 Streams & Captions
  app.get('/api/streams', async (req: Request, res: Response) => {
    const subjectId = sanitizeId(req.query.subjectId);
    const detailPath = sanitizePath(req.query.detailPath);
    const se = clampInt(req.query.se, 0, 50, 0);
    const ep = clampInt(req.query.ep, 0, 1500, 0);
    if (!subjectId) return res.status(400).json({ error: 'Invalid subjectId' });

    const referer = `https://movie-box.co/movies/${detailPath}?id=${subjectId}`;
    const query = {
      subjectId,
      se: String(se),
      ep: String(ep),
      detailPath,
      streamSignType: '1',
    };

    try {
      const [playJson, dlJson] = await Promise.all([
        mbFetchJson('/wefeed-h5api-bff/subject/play', { query, referer }).catch(() => null),
        mbFetchJson('/wefeed-h5api-bff/subject/download', { query, referer }).catch(() => null),
      ]);

      const rawStreams = [
        ...(Array.isArray(playJson?.data?.streams) ? playJson.data.streams : []),
        ...(Array.isArray(dlJson?.data?.downloads) ? dlJson.data.downloads : []),
      ];

      const seenUrls = new Set<string>();
      const streams = rawStreams
        .map((s: any) => {
          const url = String(s?.url || '').trim();
          const resLabel = String(s?.resolutions || s?.resolution || '720').replace(/p$/i, '') + 'P';
          const sizeBytes = Number(s?.size || 0);
          const sizeLabel =
            sizeBytes > 1024 * 1024 * 1024
              ? `${(sizeBytes / (1024 * 1024 * 1024)).toFixed(2)} GB`
              : sizeBytes > 1024 * 1024
                ? `${Math.round(sizeBytes / (1024 * 1024))} MB`
                : 'HD';
          return {
            id: String(s?.id || ''),
            quality: resLabel,
            format: String(s?.format || 'MP4'),
            size: sizeLabel,
            url,
          };
        })
        .filter((s) => {
          if (!s.url || seenUrls.has(s.url) || !isAllowedMediaUrl(s.url)) return false;
          seenUrls.add(s.url);
          return true;
        })
        .sort((a, b) => Number.parseInt(b.quality, 10) - Number.parseInt(a.quality, 10));

      const rawCaptions = Array.isArray(dlJson?.data?.captions) ? dlJson.data.captions : [];
      const captions = rawCaptions
        .map((c: any) => ({
          id: String(c?.id || ''),
          lang: String(c?.lanName || c?.lan || 'Sub'),
          url: String(c?.url || '').trim(),
        }))
        .filter((c: { url: string }) => c.url && isAllowedMediaUrl(c.url));

      res.json({ streams, captions });
    } catch {
      res.status(502).json({ error: 'Unable to fetch playable streams.' });
    }
  });

  // 6. Live Sports Matches
  app.get('/api/sports', async (_req: Request, res: Response) => {
    const cached = getCached<any>('sports');
    if (cached) return res.json(cached);

    try {
      const json = await mbFetchJson('/wefeed-h5api-bff/live/match-list-v5', { sports: true });
      const rawList = Array.isArray(json?.data?.list) ? json.data.list : [];
      const matches = rawList.slice(0, 24).map((m: any, idx: number) => ({
        id: String(m?.id || m?.matchId || `sp-${idx}`),
        league: String(m?.league || m?.tournamentName || m?.competitionName || 'Football').trim(),
        home: String(m?.team1?.name || m?.homeTeamName || 'Home').trim(),
        away: String(m?.team2?.name || m?.awayTeamName || 'Away').trim(),
        homeLogo: String(m?.team1?.avatar || m?.homeTeamLogo || '').trim(),
        awayLogo: String(m?.team2?.avatar || m?.awayTeamLogo || '').trim(),
        homeScore: String(m?.team1?.score ?? m?.homeScore ?? '0'),
        awayScore: String(m?.team2?.score ?? m?.awayScore ?? '0'),
        status: String(m?.statusText || m?.matchStatus || (m?.status === 1 ? 'LIVE' : 'Scheduled')).trim(),
        isLive: Number(m?.status) === 1 || String(m?.statusText || '').toLowerCase().includes('live'),
      }));
      const payload = { matches };
      setCached('sports', payload, 60_000);
      res.json(payload);
    } catch {
      res.json({ matches: [] });
    }
  });

  // 7. Secure Video & Subtitle Stream Proxy (with HTTP Range 206 support + strict CDN allowlist)
  app.get('/api/stream-proxy', async (req: Request, res: Response) => {
    const rawUrl = String(req.query.url || '').trim();
    const validatedUrl = isAllowedMediaUrl(rawUrl);
    if (!validatedUrl) {
      return res.status(400).json({ error: 'Unsupported media host.' });
    }

    const forceDownload = req.query.download === '1';
    const rawFilename = String(req.query.filename || 'MovieBox-Video.mp4')
      .replace(/[^a-zA-Z0-9._ -]/g, '')
      .slice(0, 80) || 'MovieBox-Video.mp4';

    try {
      const upstreamHeaders: Record<string, string> = {
        'User-Agent': CHROME_UA,
        Referer: DEFAULT_REFERER,
        Accept: '*/*',
        'Accept-Language': 'en-US,en;q=0.9',
      };
      if (req.headers.range) {
        upstreamHeaders.Range = req.headers.range;
      }

      const upstream = await fetch(validatedUrl.toString(), {
        headers: upstreamHeaders,
        redirect: 'manual',
        signal: AbortSignal.timeout(20_000),
      });

      if (upstream.status >= 300 && upstream.status < 400) {
        const loc = upstream.headers.get('location');
        const nextUrl = loc ? isAllowedMediaUrl(loc) : null;
        if (!nextUrl) {
          return res.status(403).json({ error: 'Redirect blocked.' });
        }
        const redirected = await fetch(nextUrl.toString(), {
          headers: upstreamHeaders,
          redirect: 'manual',
          signal: AbortSignal.timeout(20_000),
        });
        return pipeUpstreamResponse(redirected, res, forceDownload, rawFilename);
      }

      return pipeUpstreamResponse(upstream, res, forceDownload, rawFilename);
    } catch {
      if (!res.headersSent) {
        res.status(502).json({ error: 'Video stream proxy failed.' });
      }
    }
  });

  const isProd = process.env.NODE_ENV === 'production' && fs.existsSync(path.join(__dirname, 'dist', 'index.html'));
  if (isProd) {
    app.use(express.static(path.join(__dirname, 'dist')));
    app.get('*', (_req, res) => {
      res.sendFile(path.join(__dirname, 'dist', 'index.html'));
    });
  } else {
    const vite = await createViteServer({
      server: { middlewareMode: true, hmr: false },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  }

  const PORT = Number(process.env.PORT || 3000);
  app.listen(PORT, '0.0.0.0', () => {
    console.log(`MovieBox live server running at http://0.0.0.0:${PORT}`);
  });
}

function pipeUpstreamResponse(
  upstream: globalThis.Response,
  res: Response,
  forceDownload: boolean,
  filename: string
): void {
  res.status(upstream.status);
  const copyHeaders = ['content-type', 'content-length', 'content-range', 'accept-ranges'];
  for (const h of copyHeaders) {
    const val = upstream.headers.get(h);
    if (val) res.setHeader(h, val);
  }
  if (forceDownload) {
    res.setHeader('Content-Disposition', `attachment; filename="${filename}"`);
  }
  if (!upstream.body) {
    res.end();
    return;
  }
  const nodeStream = Readable.fromWeb(upstream.body as any);
  nodeStream.on('error', () => {
    if (!res.headersSent) res.status(502).end();
    else res.end();
  });
  nodeStream.pipe(res);
}

startServer().catch((err) => {
  console.error('Failed to start MovieBox server:', err);
  process.exit(1);
});
