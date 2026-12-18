export interface MediaItem {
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

export interface OttPlatform {
  name: string;
  uploadBy: string;
}

export interface HomeSection {
  id: string;
  title: string;
  items: MediaItem[];
}

export interface LiveSportsMatch {
  id: string;
  league: string;
  home: string;
  away: string;
  homeLogo: string;
  awayLogo: string;
  homeScore: string;
  awayScore: string;
  startTime?: string;
  status: string;
  isLive: boolean;
}

export interface HomeFeedResponse {
  banners: MediaItem[];
  trending: MediaItem[];
  rankings: MediaItem[];
  upcoming?: MediaItem[];
  platforms?: OttPlatform[];
  liveMatches?: LiveSportsMatch[];
  sections: HomeSection[];
}

export interface StreamOption {
  id: string;
  quality: string;
  format: string;
  size: string;
  url: string;
}

export interface CaptionOption {
  id: string;
  lang: string;
  url: string;
}

export interface DetailResponse {
  synopsis: string;
  uploader: string;
  seasons: { se: number; maxEp: number }[];
  related: MediaItem[];
  comments: { author: string; text: string; likes: number }[];
}

export async function fetchHomeFeed(): Promise<HomeFeedResponse> {
  const res = await fetch('/api/home');
  if (!res.ok) throw new Error('Failed to load home feed');
  return res.json();
}

export async function fetchCategoryItems(
  category: string,
  page = 1,
  opts?: { genre?: string; country?: string; platform?: string; sort?: 'Hottest' | 'Latest' | 'HighestRating' }
): Promise<MediaItem[]> {
  const params = new URLSearchParams({
    category,
    page: String(page),
  });
  if (opts?.genre) params.set('genre', opts.genre);
  if (opts?.country) params.set('country', opts.country);
  if (opts?.platform) params.set('platform', opts.platform);
  if (opts?.sort) params.set('sort', opts.sort);

  const res = await fetch(`/api/filter?${params.toString()}`);
  if (!res.ok) throw new Error('Failed to load category');
  const data = await res.json();
  return Array.isArray(data.items) ? data.items : [];
}

export async function searchLiveCatalog(query: string, page = 1): Promise<{ items: MediaItem[]; hotKeywords?: string[] }> {
  const res = await fetch(`/api/search?q=${encodeURIComponent(query)}&page=${page}`);
  if (!res.ok) throw new Error('Search failed');
  return res.json();
}

export async function fetchMediaDetail(subjectId: string, detailPath: string): Promise<DetailResponse> {
  const res = await fetch(
    `/api/detail?subjectId=${encodeURIComponent(subjectId)}&detailPath=${encodeURIComponent(detailPath)}`
  );
  if (!res.ok) throw new Error('Failed to load details');
  return res.json();
}

export async function fetchMediaStreams(
  subjectId: string,
  detailPath: string,
  se: number,
  ep: number
): Promise<{ streams: StreamOption[]; captions: CaptionOption[] }> {
  const res = await fetch(
    `/api/streams?subjectId=${encodeURIComponent(subjectId)}&detailPath=${encodeURIComponent(detailPath)}&se=${se}&ep=${ep}`
  );
  if (!res.ok) throw new Error('Failed to load streams');
  return res.json();
}

export async function fetchLiveSports(): Promise<LiveSportsMatch[]> {
  const res = await fetch('/api/sports');
  if (!res.ok) return [];
  const data = await res.json();
  return Array.isArray(data.matches) ? data.matches : [];
}

export function buildStreamProxyUrl(url: string, download = false, filename = 'MovieBox.mp4'): string {
  const base = `/api/stream-proxy?url=${encodeURIComponent(url)}`;
  if (!download) return base;
  return `${base}&download=1&filename=${encodeURIComponent(filename)}`;
}
