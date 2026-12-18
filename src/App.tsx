import { useEffect, useMemo, useState } from 'react';
import {
  Bell,
  Bookmark,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  Clock,
  Crown,
  ExternalLink,
  Film,
  Flame,
  FolderDown,
  Gift,
  Loader2,
  MessageSquare,
  Play,
  QrCode,
  RefreshCw,
  Search,
  Settings,
  Sparkles,
  Star,
  Trash2,
  Tv,
  X,
} from 'lucide-react';
import { BrandMark } from './components/BrandMark';
import { DetailView } from './components/DetailView';
import {
  fetchCategoryItems,
  fetchHomeFeed,
  fetchLiveSports,
  HomeFeedResponse,
  LiveSportsMatch,
  MediaItem,
  searchLiveCatalog,
} from './data/api';

type MainTab = 'home' | 'premium' | 'downloads' | 'me';
type HomeCategory =
  | 'Football'
  | 'Trending'
  | 'Anime'
  | 'Cricket'
  | 'Movie'
  | 'TV'
  | 'ShortTV'
  | 'TV Channel'
  | 'Music'
  | 'Kids'
  | 'Gaming'
  | 'Sports'
  | 'Podcasts'
  | 'Lifestyle';

interface SavedDownload {
  item: MediaItem;
  quality: string;
  streamUrl?: string;
  savedAt: number;
}

const HOME_CATEGORIES: HomeCategory[] = [
  'Football',
  'Trending',
  'Movie',
  'TV',
  'TV Channel',
  'Anime',
  'ShortTV',
  'Music',
  'Cricket',
];

const OTT_STYLE_MAP: Record<string, { label: string; bg: string; accent: string }> = {
  Netflix: { label: 'NETFLIX', bg: 'from-[#3B0A0E] to-[#1A0D10]', accent: '#E50914' },
  PrimeVideo: { label: 'prime video', bg: 'from-[#0B2B45] to-[#0D1622]', accent: '#00A8E1' },
  Disney: { label: 'Disney+', bg: 'from-[#0D214F] to-[#0E1324]', accent: '#3B82F6' },
  AppleTV: { label: 'Apple TV+', bg: 'from-[#282B34] to-[#16181E]', accent: '#F3F4F6' },
  Zee5: { label: 'ZEE5', bg: 'from-[#2E133D] to-[#17121E]', accent: '#C084FC' },
  Hoichoi: { label: 'hoichoi', bg: 'from-[#420C14] to-[#1C1115]', accent: '#FF3B5C' },
  Hulu: { label: 'hulu', bg: 'from-[#0E3323] to-[#111917]', accent: '#1CE783' },
  Viu: { label: 'viu', bg: 'from-[#3B2E0D] to-[#1B1912]', accent: '#FACC15' },
  Showmax: { label: 'Showmax', bg: 'from-[#0D2F3B] to-[#121920]', accent: '#38BDF8' },
};

const SERIES_SUB_FILTERS = [
  { id: 'popular', label: 'Popular', category: 'TV', sort: 'Hottest' as const },
  { id: 'top100', label: 'TOP100', category: 'TV', sort: 'HighestRating' as const },
  { id: 'anime', label: 'Anime', category: 'Anime', genre: 'Anime', sort: 'Hottest' as const },
  { id: 'kdrama', label: 'K-Drama', category: 'TV', country: 'Korea', sort: 'Hottest' as const },
  { id: 'drama', label: 'Black Drama', category: 'TV', genre: 'Drama', sort: 'Latest' as const },
];

const MOVIE_SUB_FILTERS = [
  { id: 'popular', label: 'Popular', category: 'Movie', sort: 'Hottest' as const },
  { id: 'nollywood', label: 'Nollywood', category: 'Movie', country: 'Nigeria', sort: 'Hottest' as const },
  { id: 'action', label: 'Action', category: 'Movie', genre: 'Action', sort: 'Hottest' as const },
  { id: 'crime', label: 'Crime', category: 'Movie', genre: 'Crime', sort: 'Hottest' as const },
  { id: 'horror', label: 'Horror', category: 'Movie', genre: 'Horror', sort: 'Hottest' as const },
  { id: 'bollywood', label: 'Bollywood', category: 'Movie', country: 'India', sort: 'Hottest' as const },
];

const ANIME_SUB_FILTERS = [
  { id: 'trending', label: 'Trending', category: 'Anime', sort: 'Hottest' as const },
  { id: 'top100', label: 'TOP100', category: 'Anime', sort: 'HighestRating' as const },
  { id: 'superpower', label: 'Super Power', category: 'Anime', genre: 'Action', sort: 'Hottest' as const },
  { id: 'reincarnation', label: 'Reincarnation', category: 'Anime', genre: 'Fantasy', sort: 'Latest' as const },
];

interface VisualCategory {
  label: string;
  category: string;
  country?: string;
  genre?: string;
  activeEmerald?: boolean;
}

const VISUAL_CATEGORIES: VisualCategory[] = [
  { label: 'All', category: 'Movie', activeEmerald: true },
  { label: 'Hollywood', category: 'Movie', country: 'United States' },
  { label: 'Bollywood', category: 'Movie', country: 'India' },
  { label: 'Western', category: 'TV', country: 'United States' },
  { label: 'K-Drama', category: 'TV', country: 'Korea' },
  { label: 'C-Drama', category: 'TV', country: 'China' },
  { label: 'Bengali', category: 'Movie', country: 'Bangladesh' },
];

const INTEREST_TOPICS = [
  'Superhero Series',
  'Teen Romance',
  'Epic Fantasy',
  'K-Drama',
  'Anime',
  'Action Movies',
  'Sitcom',
  'Sci-Fi',
  'Horror',
  'Bangla Cinema',
  'Bollywood',
  'Crime Thriller',
];

const FOOTBALL_LEAGUES = [
  { name: 'UEFA', abbr: 'UCL', bg: 'from-[#182B54] to-[#0E1830]' },
  { name: 'Premier', abbr: 'EPL', bg: 'from-[#3B145C] to-[#1D0A2E]' },
  { name: 'LaLiga', abbr: 'LL', bg: 'from-[#6B1D1D] to-[#2B0C0C]' },
  { name: 'Serie A', abbr: 'SA', bg: 'from-[#13466A] to-[#0B2336]' },
  { name: 'Bundesliga', abbr: 'BL', bg: 'from-[#691A25] to-[#2B0A0F]' },
  { name: 'Copa', abbr: 'CDR', bg: 'from-[#154A39] to-[#0B261E]' },
];

interface TvCountry {
  code: string;
  flag: string;
  name: string;
  lang: string;
  topPicks: { name: string; abbr: string; accent: string }[];
  channels: { name: string; lang: string }[];
}

const TV_COUNTRIES: TvCountry[] = [
  {
    code: 'BD',
    flag: '🇧🇩',
    name: 'Bangladesh',
    lang: 'BEN',
    topPicks: [
      { name: 'NTV', abbr: 'ntv', accent: '#1E5BFF' },
      { name: 'ATN Bangla', abbr: 'ATN', accent: '#008C45' },
      { name: 'Maasranga', abbr: 'MTV', accent: '#E53935' },
      { name: 'Bangla Vision', abbr: 'BV', accent: '#0E7A56' },
      { name: 'Somoy TV', abbr: 'SOMOY', accent: '#C62828' },
    ],
    channels: [
      { name: 'Boishakhi TV', lang: 'BEN' },
      { name: 'Ekushey TV', lang: 'BEN' },
      { name: 'Madani Channel Bangla', lang: 'BEN' },
      { name: 'Peace TV Bangla', lang: 'BEN' },
      { name: 'Channel i', lang: 'BEN' },
      { name: 'Independent TV', lang: 'BEN' },
      { name: 'Jamuna TV', lang: 'BEN' },
      { name: 'Channel 24', lang: 'BEN' },
    ],
  },
  {
    code: 'IN',
    flag: '🇮🇳',
    name: 'India',
    lang: 'HIN',
    topPicks: [
      { name: 'Star Plus', abbr: 'STAR', accent: '#D81B60' },
      { name: 'Sony TV', abbr: 'SONY', accent: '#1565C0' },
      { name: 'Zee TV', abbr: 'ZEE', accent: '#6A1B9A' },
      { name: 'Colors HD', abbr: 'CLR', accent: '#EF6C00' },
    ],
    channels: [
      { name: 'Aaj Tak Live', lang: 'HIN' },
      { name: 'DD National', lang: 'HIN' },
      { name: 'Star Jalsha', lang: 'BEN' },
      { name: 'Zee Bangla', lang: 'BEN' },
      { name: 'Sony Max', lang: 'HIN' },
    ],
  },
  {
    code: 'PK',
    flag: '🇵🇰',
    name: 'Pakistan',
    lang: 'URD',
    topPicks: [
      { name: 'ARY Digital', abbr: 'ARY', accent: '#B71C1C' },
      { name: 'Geo TV', abbr: 'GEO', accent: '#F57F17' },
      { name: 'HUM TV', abbr: 'HUM', accent: '#8E24AA' },
      { name: 'PTV Sports', abbr: 'PTV', accent: '#2E7D32' },
    ],
    channels: [
      { name: 'ARY News', lang: 'URD' },
      { name: 'Geo Super', lang: 'URD' },
      { name: 'Express Entertainment', lang: 'URD' },
    ],
  },
  {
    code: 'US',
    flag: '🇺🇸',
    name: 'United States',
    lang: 'ENG',
    topPicks: [
      { name: 'CNN', abbr: 'CNN', accent: '#CC0000' },
      { name: 'ESPN', abbr: 'ESPN', accent: '#D50000' },
      { name: 'HBO', abbr: 'HBO', accent: '#111111' },
      { name: 'CBS News', abbr: 'CBS', accent: '#1E40AF' },
    ],
    channels: [
      { name: 'ABC News Live', lang: 'ENG' },
      { name: 'NBC News NOW', lang: 'ENG' },
      { name: 'Bloomberg TV', lang: 'ENG' },
    ],
  },
  {
    code: 'GB',
    flag: '🇬🇧',
    name: 'United Kingdom',
    lang: 'ENG',
    topPicks: [
      { name: 'BBC One', abbr: 'BBC', accent: '#B91C1C' },
      { name: 'Sky Sports', abbr: 'SKY', accent: '#1D4ED8' },
      { name: 'ITV 1', abbr: 'ITV', accent: '#047857' },
      { name: 'Channel 4', abbr: 'CH4', accent: '#111827' },
    ],
    channels: [
      { name: 'BBC World News', lang: 'ENG' },
      { name: 'Sky News Live', lang: 'ENG' },
    ],
  },
  {
    code: 'AE',
    flag: '🇦🇪',
    name: 'United Arab Emirates',
    lang: 'ARA',
    topPicks: [
      { name: 'MBC 1', abbr: 'MBC', accent: '#0F766E' },
      { name: 'Dubai TV', abbr: 'DUBAI', accent: '#0369A1' },
      { name: 'Al Arabiya', abbr: 'ARB', accent: '#991B1B' },
    ],
    channels: [
      { name: 'Abu Dhabi Sports', lang: 'ARA' },
      { name: 'Dubai One', lang: 'ENG' },
    ],
  },
  {
    code: 'AU',
    flag: '🇦🇺',
    name: 'Australia',
    lang: 'ENG',
    topPicks: [
      { name: 'ABC TV', abbr: 'ABC', accent: '#1E293B' },
      { name: 'SBS', abbr: 'SBS', accent: '#0284C7' },
      { name: '9News', abbr: '9N', accent: '#1D4ED8' },
    ],
    channels: [
      { name: 'ABC News Australia', lang: 'ENG' },
      { name: '7News Live', lang: 'ENG' },
    ],
  },
  {
    code: 'CA',
    flag: '🇨🇦',
    name: 'Canada',
    lang: 'ENG',
    topPicks: [
      { name: 'CBC', abbr: 'CBC', accent: '#DC2626' },
      { name: 'CTV', abbr: 'CTV', accent: '#2563EB' },
      { name: 'Global', abbr: 'GLB', accent: '#B91C1C' },
    ],
    channels: [
      { name: 'CBC News Network', lang: 'ENG' },
      { name: 'CP24 Live', lang: 'ENG' },
    ],
  },
];

export default function App() {
  const [showSplash, setShowSplash] = useState(true);
  const [activeTab, setActiveTab] = useState<MainTab>('home');
  const [homeCategory, setHomeCategory] = useState<HomeCategory>('Trending');
  const [selectedItem, setSelectedItem] = useState<MediaItem | null>(null);

  // Live API Data State
  const [homeFeed, setHomeFeed] = useState<HomeFeedResponse | null>(null);
  const [loadingHome, setLoadingHome] = useState(true);
  const [homeError, setHomeError] = useState('');

  // Sub-filter states on Trending Home (exact video match)
  const [movieSubFilter, setMovieSubFilter] = useState('popular');
  const [movieSubItems, setMovieSubItems] = useState<Record<string, MediaItem[]>>({});
  const [loadingMovieSub, setLoadingMovieSub] = useState(false);

  const [seriesSubFilter, setSeriesSubFilter] = useState('popular');
  const [seriesSubItems, setSeriesSubItems] = useState<Record<string, MediaItem[]>>({});
  const [loadingSeriesSub, setLoadingSeriesSub] = useState(false);

  const [animeSubFilter, setAnimeSubFilter] = useState('trending');
  const [animeSubItems, setAnimeSubItems] = useState<Record<string, MediaItem[]>>({});
  const [loadingAnimeSub, setLoadingAnimeSub] = useState(false);

  const [searchRankTab, setSearchRankTab] = useState<'movies' | 'series' | 'shorttv' | 'anime'>('movies');
  const [remindedUpcomingIds, setRemindedUpcomingIds] = useState<string[]>([]);
  const [interestsSheetOpen, setInterestsSheetOpen] = useState(false);
  const [selectedInterests, setSelectedInterests] = useState<string[]>(() => {
    try {
      return JSON.parse(localStorage.getItem('mb_interests') || '[]');
    } catch {
      return [];
    }
  });
  const [scrolledHeader, setScrolledHeader] = useState(false);

  const [categoryCache, setCategoryCache] = useState<Record<string, MediaItem[]>>({});
  const [loadingCategory, setLoadingCategory] = useState(false);
  const [customFilterTitle, setCustomFilterTitle] = useState<string | null>(null);
  const [customFilterItems, setCustomFilterItems] = useState<MediaItem[]>([]);

  const [sportsMatches, setSportsMatches] = useState<LiveSportsMatch[]>([]);
  const [loadingSports, setLoadingSports] = useState(false);
  const [remindedMatchIds, setRemindedMatchIds] = useState<string[]>([]);

  const [shortsItems, setShortsItems] = useState<MediaItem[]>([]);
  const [loadingShorts, setLoadingShorts] = useState(false);
  const [shortFilter, setShortFilter] = useState<'Latest' | 'Hottest' | 'All'>('Hottest');
  const [shortHeroIdx, setShortHeroIdx] = useState(0);

  // TV Channel country state
  const [selectedCountryCode, setSelectedCountryCode] = useState('BD');
  const [countryModalOpen, setCountryModalOpen] = useState(false);
  const [countrySearch, setCountrySearch] = useState('');

  // Search State
  const [searchOpen, setSearchOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [searchResults, setSearchResults] = useState<MediaItem[]>([]);
  const [hotKeywords, setHotKeywords] = useState<string[]>([]);
  const [searching, setSearching] = useState(false);

  // User Local Persistence
  const [watchlist, setWatchlist] = useState<MediaItem[]>(() => {
    try {
      return JSON.parse(localStorage.getItem('mb_watchlist') || '[]');
    } catch {
      return [];
    }
  });
  const [history, setHistory] = useState<MediaItem[]>(() => {
    try {
      return JSON.parse(localStorage.getItem('mb_history') || '[]');
    } catch {
      return [];
    }
  });
  const [downloads, setDownloads] = useState<SavedDownload[]>(() => {
    try {
      return JSON.parse(localStorage.getItem('mb_downloads') || '[]');
    } catch {
      return [];
    }
  });

  const [downloadFilter, setDownloadFilter] = useState<'All' | 'Ready' | 'Active'>('All');
  const [heroIndex, setHeroIndex] = useState(0);
  const [hintIdx, setHintIdx] = useState(0);
  const [toast, setToast] = useState<string | null>(null);

  const showToast = (msg: string) => setToast(msg);

  useEffect(() => {
    try {
      localStorage.setItem('mb_watchlist', JSON.stringify(watchlist.slice(0, 60)));
    } catch {
      // ignore storage quota errors
    }
  }, [watchlist]);

  useEffect(() => {
    try {
      localStorage.setItem('mb_history', JSON.stringify(history.slice(0, 30)));
    } catch {
      // ignore
    }
  }, [history]);

  useEffect(() => {
    try {
      localStorage.setItem('mb_downloads', JSON.stringify(downloads.slice(0, 40)));
    } catch {
      // ignore
    }
  }, [downloads]);

  useEffect(() => {
    const t = window.setTimeout(() => setShowSplash(false), 900);
    return () => window.clearTimeout(t);
  }, []);

  useEffect(() => {
    if (!toast) return;
    const t = window.setTimeout(() => setToast(null), 2400);
    return () => window.clearTimeout(t);
  }, [toast]);

  // Load real live Home Feed + Hot keywords on mount
  const loadHome = () => {
    setLoadingHome(true);
    setHomeError('');
    fetchHomeFeed()
      .then((data) => {
        setHomeFeed(data);
        setHeroIndex(0);
        if (data.liveMatches?.length) {
          setSportsMatches(data.liveMatches);
        }
      })
      .catch(() => {
        setHomeError('Could not reach live MovieBox servers. Tap Retry.');
      })
      .finally(() => setLoadingHome(false));
  };

  useEffect(() => {
    loadHome();
    searchLiveCatalog('')
      .then((r) => {
        if (r.hotKeywords?.length) setHotKeywords(r.hotKeywords);
      })
      .catch(() => {});
  }, []);

  // Rolling search placeholder from live trending titles
  const hintPool = useMemo(() => {
    if (hotKeywords.length > 0) return hotKeywords;
    if (homeFeed?.trending?.length) return homeFeed.trending.slice(0, 6).map((x) => x.title);
    return ['Scene [Hindi]', 'Search movies, series, anime…'];
  }, [hotKeywords, homeFeed]);

  useEffect(() => {
    const t = window.setInterval(() => {
      setHintIdx((i) => (i + 1) % Math.max(1, hintPool.length));
    }, 3200);
    return () => window.clearInterval(t);
  }, [hintPool.length]);

  // Load sub-filter items for Movie Rankings
  useEffect(() => {
    if (movieSubFilter === 'popular' || movieSubItems[movieSubFilter]) return;
    const cfg = MOVIE_SUB_FILTERS.find((f) => f.id === movieSubFilter);
    if (!cfg) return;
    setLoadingMovieSub(true);
    fetchCategoryItems(cfg.category, 1, { genre: cfg.genre, country: cfg.country, sort: cfg.sort })
      .then((items) => setMovieSubItems((prev) => ({ ...prev, [movieSubFilter]: items })))
      .catch(() => {})
      .finally(() => setLoadingMovieSub(false));
  }, [movieSubFilter, movieSubItems]);

  // Load sub-filter items for Series Rankings
  useEffect(() => {
    if (seriesSubItems[seriesSubFilter]) return;
    const cfg = SERIES_SUB_FILTERS.find((f) => f.id === seriesSubFilter);
    if (!cfg) return;
    setLoadingSeriesSub(true);
    fetchCategoryItems(cfg.category, 1, { genre: cfg.genre, country: cfg.country, sort: cfg.sort })
      .then((items) => setSeriesSubItems((prev) => ({ ...prev, [seriesSubFilter]: items })))
      .catch(() => {})
      .finally(() => setLoadingSeriesSub(false));
  }, [seriesSubFilter, seriesSubItems]);

  // Load sub-filter items for Anime Rankings
  useEffect(() => {
    if (animeSubItems[animeSubFilter]) return;
    const cfg = ANIME_SUB_FILTERS.find((f) => f.id === animeSubFilter);
    if (!cfg) return;
    setLoadingAnimeSub(true);
    fetchCategoryItems(cfg.category, 1, { genre: cfg.genre, sort: cfg.sort })
      .then((items) => setAnimeSubItems((prev) => ({ ...prev, [animeSubFilter]: items })))
      .catch(() => {})
      .finally(() => setLoadingAnimeSub(false));
  }, [animeSubFilter, animeSubItems]);

  // Auto-advance Hero Banner smoothly like MovieBox APK
  useEffect(() => {
    const count = homeFeed?.banners?.length ?? 0;
    if (count <= 1 || activeTab !== 'home') return;
    const timer = window.setInterval(() => {
      setHeroIndex((prev) => (prev + 1) % count);
    }, 5200);
    return () => window.clearInterval(timer);
  }, [homeFeed?.banners?.length, activeTab]);

  // Track scroll position for floating header over Hero Banner
  useEffect(() => {
    const onScroll = () => setScrolledHeader(window.scrollY > 36);
    onScroll();
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  // Load Category data when user switches Home tabs
  useEffect(() => {
    if (homeCategory === 'Trending' || homeCategory === 'TV Channel' || homeCategory === 'Cricket') return;
    if (homeCategory === 'Football') {
      if (sportsMatches.length > 0) return;
      setLoadingSports(true);
      fetchLiveSports()
        .then(setSportsMatches)
        .finally(() => setLoadingSports(false));
      return;
    }
    if (homeCategory === 'ShortTV') {
      if (shortsItems.length > 0) return;
      setLoadingShorts(true);
      fetchCategoryItems('ShortTV', 1, { sort: shortFilter === 'Latest' ? 'Latest' : 'Hottest' })
        .then((items) => {
          setShortsItems(items.length > 0 ? items : homeFeed?.trending ?? []);
        })
        .catch(() => setShortsItems(homeFeed?.trending ?? []))
        .finally(() => setLoadingShorts(false));
      return;
    }
    if (categoryCache[homeCategory]) return;
    setLoadingCategory(true);
    fetchCategoryItems(homeCategory, 1)
      .then((items) => {
        setCategoryCache((prev) => ({ ...prev, [homeCategory]: items }));
      })
      .catch(() => showToast(`Unable to load ${homeCategory} right now`))
      .finally(() => setLoadingCategory(false));
  }, [homeCategory, categoryCache, sportsMatches.length, shortsItems.length, homeFeed, shortFilter]);

  // Refresh ShortTV when user taps Latest / Hottest / All
  const selectShortFilter = (next: 'Latest' | 'Hottest' | 'All') => {
    setShortFilter(next);
    setLoadingShorts(true);
    fetchCategoryItems('ShortTV', 1, { sort: next === 'Latest' ? 'Latest' : 'Hottest' })
      .then((items) => {
        if (items.length > 0) setShortsItems(items);
      })
      .catch(() => {})
      .finally(() => setLoadingShorts(false));
  };

  // Load ShortTV when bottom Premium/ShortTV tab opens
  useEffect(() => {
    if (activeTab !== 'premium' || shortsItems.length > 0) return;
    setLoadingShorts(true);
    fetchCategoryItems('ShortTV', 1, { sort: 'Hottest' })
      .then((items) => setShortsItems(items.length > 0 ? items : homeFeed?.trending ?? []))
      .catch(() => setShortsItems(homeFeed?.trending ?? []))
      .finally(() => setLoadingShorts(false));
  }, [activeTab, shortsItems.length, homeFeed]);

  // Live Debounced Search
  useEffect(() => {
    if (!searchOpen) return;
    const trimmed = searchQuery.trim();
    if (!trimmed) {
      setSearchResults([]);
      setSearching(false);
      return;
    }
    const timer = window.setTimeout(() => {
      setSearching(true);
      searchLiveCatalog(trimmed, 1)
        .then((res) => setSearchResults(res.items || []))
        .catch(() => showToast('Search failed, please try again'))
        .finally(() => setSearching(false));
    }, 350);
    return () => window.clearTimeout(timer);
  }, [searchOpen, searchQuery]);

  const openItem = (item: MediaItem) => {
    setSelectedItem(item);
    setHistory((prev) => [item, ...prev.filter((x) => x.id !== item.id)].slice(0, 20));
  };

  const toggleWatchlist = (item: MediaItem) => {
    setWatchlist((prev) => {
      const exists = prev.some((x) => x.id === item.id);
      showToast(exists ? 'Removed from My List' : 'Added to My List');
      return exists ? prev.filter((x) => x.id !== item.id) : [item, ...prev];
    });
  };

  const saveDownload = (item: MediaItem, quality: string, streamUrl?: string) => {
    setDownloads((prev) => {
      const filtered = prev.filter((d) => d.item.id !== item.id);
      return [{ item, quality, streamUrl, savedAt: Date.now() }, ...filtered];
    });
    showToast(`Downloading "${item.title}" (${quality})…`);
  };

  const toggleMatchReminder = (matchId: string, label: string) => {
    setRemindedMatchIds((prev) => {
      const exists = prev.includes(matchId);
      showToast(exists ? `Reminder removed for ${label}` : `Reminder set for ${label}`);
      return exists ? prev.filter((id) => id !== matchId) : [...prev, matchId];
    });
  };

  const openVisualCategory = (vc: (typeof VISUAL_CATEGORIES)[number]) => {
    setCustomFilterTitle(vc.label);
    setCustomFilterItems([]);
    setLoadingCategory(true);
    fetchCategoryItems(vc.category, 1, { genre: vc.genre, country: vc.country })
      .then((items) => setCustomFilterItems(items))
      .catch(() => showToast(`Could not load ${vc.label}`))
      .finally(() => setLoadingCategory(false));
  };

  const openOttPlatform = (platformName: string) => {
    const label = OTT_STYLE_MAP[platformName]?.label || platformName;
    setCustomFilterTitle(`${label} Originals & Hits`);
    setCustomFilterItems([]);
    setLoadingCategory(true);
    Promise.all([
      fetchCategoryItems('Movie', 1, { platform: platformName }).catch(() => []),
      fetchCategoryItems('TV', 1, { platform: platformName }).catch(() => []),
    ])
      .then(([movies, tv]) => {
        const seen = new Set<string>();
        const merged: MediaItem[] = [];
        const max = Math.max(movies.length, tv.length);
        for (let i = 0; i < max; i++) {
          if (movies[i] && !seen.has(movies[i].id)) {
            seen.add(movies[i].id);
            merged.push(movies[i]);
          }
          if (tv[i] && !seen.has(tv[i].id)) {
            seen.add(tv[i].id);
            merged.push(tv[i]);
          }
        }
        setCustomFilterItems(merged);
      })
      .catch(() => showToast(`Could not load ${platformName}`))
      .finally(() => setLoadingCategory(false));
  };

  const heroItems = homeFeed?.banners ?? [];
  const activeHero = heroItems[heroIndex % Math.max(1, heroItems.length)];

  const trendingMoviesList =
    movieSubFilter === 'popular'
      ? homeFeed?.trending?.filter((x) => x.category === 'Movie').slice(0, 12).length
        ? homeFeed!.trending.filter((x) => x.category === 'Movie').slice(0, 12)
        : homeFeed?.trending?.slice(0, 12) ?? []
      : movieSubItems[movieSubFilter] ?? homeFeed?.trending?.slice(0, 12) ?? [];

  const trendingSeriesList =
    seriesSubItems[seriesSubFilter] ??
    homeFeed?.sections?.find((s) => /series|drama|tv|anime/i.test(s.title))?.items ??
    homeFeed?.trending?.slice(6, 18) ??
    [];

  const animeRankingsList =
    animeSubItems[animeSubFilter] ??
    homeFeed?.sections?.find((s) => /anime/i.test(s.title))?.items ??
    homeFeed?.trending?.slice(4, 16) ??
    [];

  const searchHotList = useMemo(() => {
    if (searchRankTab === 'series') return trendingSeriesList.slice(0, 12);
    if (searchRankTab === 'anime') return animeRankingsList.slice(0, 12);
    if (searchRankTab === 'shorttv') return (shortsItems.length ? shortsItems : homeFeed?.trending ?? []).slice(0, 12);
    return (homeFeed?.rankings?.length ? homeFeed.rankings : trendingMoviesList).slice(0, 12);
  }, [searchRankTab, homeFeed, trendingMoviesList, trendingSeriesList, animeRankingsList, shortsItems]);

  const activeCountry = TV_COUNTRIES.find((c) => c.code === selectedCountryCode) ?? TV_COUNTRIES[0];
  const filteredCountries = TV_COUNTRIES.filter((c) =>
    c.name.toLowerCase().includes(countrySearch.trim().toLowerCase())
  );

  // Local time display for TV Channel bar
  const localTimeStr = useMemo(() => {
    try {
      return new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    } catch {
      return '18:06';
    }
  }, []);

  // 1. SPLASH SCREEN (video 00:00–00:01)
  if (showSplash) {
    return (
      <div
        onClick={() => setShowSplash(false)}
        className="flex min-h-screen cursor-pointer flex-col items-center justify-between bg-[#0D0E12] px-6 py-12"
      >
        <div />
        <BrandMark size={104} className="drop-shadow-[0_12px_36px_rgba(30,230,123,0.22)]" />
        <div className="text-center">
          <p className="font-display text-[28px] font-bold tracking-tight text-[#8C8F99]">MovieBox</p>
          <p className="mt-1 text-xs tracking-wide text-[#666973]">Box of Movies and TV shows</p>
        </div>
      </div>
    );
  }

  // 2. DETAIL & LIVE VIDEO PLAYER SCREEN
  if (selectedItem) {
    return (
      <>
        <DetailView
          item={selectedItem}
          inWatchlist={watchlist.some((x) => x.id === selectedItem.id)}
          isDownloaded={downloads.some((d) => d.item.id === selectedItem.id)}
          onBack={() => setSelectedItem(null)}
          onToggleWatchlist={toggleWatchlist}
          onSaveDownload={saveDownload}
          onSelectItem={openItem}
          onToast={showToast}
        />
        {toast && <ToastBanner message={toast} />}
      </>
    );
  }

  // 3. CUSTOM VISUAL CATEGORY VIEW (from Categories thumbnail row)
  if (customFilterTitle) {
    return (
      <div className="min-h-screen bg-[#111216] pb-12 text-white">
        <div className="sticky top-0 z-30 flex items-center gap-3 border-b border-white/[0.06] bg-[#111216]/95 px-4 py-3 backdrop-blur-md">
          <button
            onClick={() => setCustomFilterTitle(null)}
            className="flex h-9 w-9 items-center justify-center rounded-full text-white/90 hover:bg-white/10"
            aria-label="Back"
          >
            <X className="h-5 w-5" />
          </button>
          <h1 className="font-display text-lg font-bold text-white">{customFilterTitle}</h1>
        </div>
        <div className="mx-auto max-w-6xl px-3.5 pt-4">
          {loadingCategory ? (
            <SkeletonGrid />
          ) : (
            <div className="grid grid-cols-3 gap-2.5 sm:grid-cols-4 md:grid-cols-5 lg:grid-cols-6">
              {customFilterItems.map((item) => (
                <PosterCard key={item.id} item={item} onClick={() => openItem(item)} />
              ))}
            </div>
          )}
        </div>
        {toast && <ToastBanner message={toast} />}
      </div>
    );
  }

  // 4. LIVE SEARCH OVERLAY (100% Video 00:25–00:26 Match: 🔥 Everyone is searching + Hot Movies/Series/ShortTV/Anime ranked list)
  if (searchOpen) {
    const fallbackKeywords =
      hotKeywords.length > 0
        ? hotKeywords
        : ['The Vampire Diaries', 'Ginny & Georgia', 'Youngins', 'XO, Kitty', 'Beauty in Black'];
    return (
      <div className="min-h-screen bg-[#111216] pb-12 text-white">
        <div className="sticky top-0 z-30 bg-[#111216]/96 px-3 py-2.5 backdrop-blur-md">
          <div className="mx-auto flex max-w-6xl items-center gap-2">
            <button
              onClick={() => setSearchOpen(false)}
              className="flex h-9 w-8 shrink-0 items-center justify-center rounded-full text-white/90 hover:bg-white/10"
              aria-label="Back"
            >
              <ChevronLeft className="h-6 w-6" />
            </button>
            <div className="flex h-[40px] flex-1 items-center gap-2 rounded-lg bg-[#22252E] px-3">
              <Search className="h-4 w-4 shrink-0 text-[#8C909A]" />
              <input
                type="text"
                autoFocus
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder={hintPool[hintIdx % Math.max(1, hintPool.length)]}
                className="w-full bg-transparent text-[14px] text-white placeholder-[#9A9FA8] focus:outline-none"
              />
              {searchQuery && (
                <button
                  onClick={() => setSearchQuery('')}
                  className="text-[#8C909A] hover:text-white"
                  aria-label="Clear query"
                >
                  <X className="h-4 w-4" />
                </button>
              )}
              <button
                onClick={() => {
                  if (!searchQuery.trim() && hintPool.length > 0) {
                    setSearchQuery(hintPool[hintIdx % hintPool.length]);
                  }
                }}
                className="shrink-0 pl-1 text-[14px] font-semibold text-[#1ED760]"
              >
                Search
              </button>
            </div>
          </div>
        </div>

        <div className="mx-auto max-w-6xl px-3.5 pt-3">
          {!searchQuery.trim() ? (
            <>
              {/* 🔥 Everyone is searching */}
              <div className="mb-5">
                <h2 className="flex items-center gap-1.5 font-display text-[15px] font-bold text-white">
                  <span aria-hidden="true">🔥</span>
                  <span>Everyone is searching</span>
                </h2>
                <div className="mt-2.5 flex flex-wrap gap-2">
                  {fallbackKeywords.slice(0, 8).map((kw) => (
                    <button
                      key={kw}
                      onClick={() => setSearchQuery(kw)}
                      className="rounded-lg bg-[#22252E] px-3 py-1.5 text-[12.5px] font-medium text-[#D6DAE4] transition hover:bg-[#2A2E39] hover:text-white active:scale-95"
                    >
                      {kw}
                    </button>
                  ))}
                </div>
              </div>

              {/* Ranked Chart Tabs: 🔥 Hot Movies | Hot Series | Hot Short TV | Hot Anime */}
              <div className="no-scrollbar flex items-center gap-5 overflow-x-auto border-b border-white/[0.06] pb-2">
                {(
                  [
                    { id: 'movies', label: 'Hot Movies', fire: true },
                    { id: 'series', label: 'Hot Series', fire: false },
                    { id: 'shorttv', label: 'Hot Short TV', fire: false },
                    { id: 'anime', label: 'Hot Anime', fire: false },
                  ] as const
                ).map((t) => {
                  const active = searchRankTab === t.id;
                  return (
                    <button
                      key={t.id}
                      onClick={() => setSearchRankTab(t.id)}
                      className={`relative shrink-0 pb-1.5 text-[14.5px] transition ${
                        active ? 'font-bold text-white' : 'font-medium text-[#8C909A] hover:text-white/85'
                      }`}
                    >
                      <span className="inline-flex items-center gap-1">
                        {t.fire && <Flame className="h-3.5 w-3.5 fill-[#FF4571] text-[#FF4571]" />}
                        {t.label}
                      </span>
                      {active && (
                        <span className="absolute right-0 bottom-0 left-0 h-[2.5px] rounded-full bg-white" />
                      )}
                    </button>
                  );
                })}
              </div>

              {/* MovieBox Numbered Vertical Ranked List (video 00:25–00:26) */}
              <div className="mt-3 space-y-3">
                {searchHotList.map((item, idx) => {
                  const rank = idx + 1;
                  const rankBg =
                    rank === 1
                      ? 'bg-[#F43F5E]'
                      : rank === 2
                        ? 'bg-[#FB923C]'
                        : rank === 3
                          ? 'bg-[#F59E0B]'
                          : 'bg-[#374151]';
                  const metaParts = [
                    item.year,
                    item.country || 'International',
                    item.genres?.[0] || item.category,
                  ].filter(Boolean);
                  return (
                    <button
                      key={`rank-${searchRankTab}-${item.id}`}
                      onClick={() => {
                        setSearchOpen(false);
                        openItem(item);
                      }}
                      className="flex w-full items-center gap-3.5 rounded-xl p-1 text-left transition hover:bg-white/[0.03] active:scale-[0.99]"
                    >
                      <div className="relative h-[86px] w-[62px] shrink-0 overflow-hidden rounded-lg bg-[#1C1E24]">
                        <img
                          src={item.poster}
                          alt={item.title}
                          loading="lazy"
                          referrerPolicy="no-referrer"
                          className="h-full w-full object-cover"
                        />
                        {rank === 2 ? (
                          <span className="absolute top-0 left-0 rounded-br-md bg-[#16C666] px-1.5 py-0.5 text-[9.5px] font-bold text-white">
                            Free
                          </span>
                        ) : (
                          <span
                            className={`absolute top-0 left-0 flex h-[20px] min-w-[20px] items-center justify-center rounded-br-md px-1 text-[11px] font-extrabold text-white ${rankBg}`}
                          >
                            {rank}
                          </span>
                        )}
                      </div>
                      <div className="min-w-0 flex-1">
                        <p className="line-clamp-1 font-display text-[15px] font-bold text-white">
                          {item.title}
                        </p>
                        <div className="mt-1.5 flex items-center gap-1.5 text-[12px] text-[#9A9FA8]">
                          <span className="inline-flex items-center gap-0.5 font-bold text-[#F5A623]">
                            <Star className="h-3 w-3 fill-[#F5A623] text-[#F5A623]" />
                            {item.rating || (7.8 - idx * 0.2).toFixed(1)}
                          </span>
                          <span className="truncate">· {metaParts.join(' · ')}</span>
                        </div>
                      </div>
                    </button>
                  );
                })}
              </div>
            </>
          ) : searching ? (
            <div className="flex flex-col items-center justify-center py-20">
              <Loader2 className="h-7 w-7 animate-spin text-[#1ED760]" />
              <p className="mt-2.5 text-xs text-[#8C909A]">Searching MovieBox catalog…</p>
            </div>
          ) : searchResults.length === 0 ? (
            <div className="py-20 text-center">
              <p className="text-sm font-semibold text-white">No titles found for “{searchQuery}”</p>
              <p className="mt-1 text-xs text-[#8C909A]">Try another movie, actor, or series name.</p>
            </div>
          ) : (
            <>
              <h2 className="mb-3 font-display text-[15px] font-bold text-white">
                Search Results ({searchResults.length})
              </h2>
              <div className="grid grid-cols-3 gap-2.5 sm:grid-cols-4 md:grid-cols-5 lg:grid-cols-6">
                {searchResults.map((item) => (
                  <PosterCard
                    key={item.id}
                    item={item}
                    onClick={() => {
                      setSearchOpen(false);
                      openItem(item);
                    }}
                  />
                ))}
              </div>
            </>
          )}
        </div>
        {toast && <ToastBanner message={toast} />}
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-[#111216] pb-20 text-white">
      {/* HOME TAB */}
      {activeTab === 'home' && (
        <div>
          {/* MovieBox Compact Top Search Bar + Category Strip with Active White Underline (video 00:01–00:39) */}
          <header
            className={`sticky top-0 z-30 transition-colors duration-200 ${
              scrolledHeader ? 'bg-[#111216]/96 backdrop-blur-md' : 'bg-[#111216]/88 backdrop-blur-md'
            }`}
          >
            <div className="mx-auto max-w-6xl px-3.5 pt-2.5 pb-1">
              <div className="flex items-center gap-2.5">
                <button
                  onClick={() => setHomeCategory('Trending')}
                  className="shrink-0 transition active:scale-95"
                  aria-label="MovieBox Home"
                >
                  <BrandMark size={32} />
                </button>
                <button
                  onClick={() => setSearchOpen(true)}
                  className="flex h-[38px] flex-1 items-center justify-between rounded-lg bg-[#23262F] px-3 text-left ring-1 ring-white/[0.06] transition hover:bg-[#2A2E39]"
                >
                  <span className="flex min-w-0 items-center gap-2 truncate text-[13.5px] text-[#A2A6B2]">
                    <Search className="h-4 w-4 shrink-0 text-[#9A9FA8]" />
                    <span
                      key={hintIdx}
                      className="truncate text-[#D6DAE4] transition-opacity duration-300"
                    >
                      {hintPool[hintIdx % Math.max(1, hintPool.length)]}
                    </span>
                  </span>
                  <span className="shrink-0 pl-2 text-[13.5px] font-semibold text-[#1ED760]">Search</span>
                </button>
              </div>

              <nav className="no-scrollbar mt-2 flex items-end gap-5 overflow-x-auto">
                {HOME_CATEGORIES.map((cat) => {
                  const active = cat === homeCategory;
                  return (
                    <button
                      key={cat}
                      onClick={() => setHomeCategory(cat)}
                      className={`relative shrink-0 whitespace-nowrap pb-2 transition ${
                        active
                          ? 'text-[17.5px] font-extrabold tracking-tight text-white'
                          : 'text-[14.5px] font-medium text-[#9A9FA8] hover:text-white/85'
                      }`}
                    >
                      {cat}
                      {active && (
                        <span className="absolute right-0 bottom-0 left-0 mx-auto h-[3px] w-7 rounded-full bg-white" />
                      )}
                    </button>
                  );
                })}
              </nav>
            </div>
          </header>

          {/* FOOTBALL TAB */}
          {homeCategory === 'Football' ? (
            <main className="mx-auto max-w-6xl px-3.5 pt-3">
              {/* Circular Leagues Strip */}
              <div className="no-scrollbar flex gap-3.5 overflow-x-auto pb-2">
                {FOOTBALL_LEAGUES.map((lg) => (
                  <button
                    key={lg.name}
                    onClick={() => showToast(`Showing ${lg.name} fixtures`)}
                    className="flex shrink-0 flex-col items-center gap-1.5"
                  >
                    <div
                      className={`flex h-12 w-12 items-center justify-center rounded-full border border-white/10 bg-gradient-to-br ${lg.bg} text-[11px] font-extrabold text-white`}
                    >
                      {lg.abbr}
                    </div>
                    <span className="text-[11px] font-medium text-[#B8BCC6]">{lg.name}</span>
                  </button>
                ))}
              </div>

              <h2 className="mt-4 font-display text-[17px] font-bold text-white">Live & Upcoming</h2>
              {loadingSports ? (
                <div className="flex items-center justify-center py-12">
                  <Loader2 className="h-6 w-6 animate-spin text-[#1EE67B]" />
                </div>
              ) : sportsMatches.length === 0 ? (
                <p className="py-12 text-center text-xs text-[#8C909A]">No live matches scheduled right now.</p>
              ) : (
                <div className="mt-3 grid gap-3 sm:grid-cols-2">
                  {sportsMatches.map((m) => (
                    <MatchCard
                      key={m.id}
                      match={m}
                      reminded={remindedMatchIds.includes(m.id)}
                      onNotify={() => toggleMatchReminder(m.id, `${m.home} vs ${m.away}`)}
                    />
                  ))}
                </div>
              )}
            </main>
          ) : homeCategory === 'Cricket' ? (
            <main className="mx-auto max-w-6xl px-3.5 pt-4">
              <div className="rounded-xl bg-gradient-to-b from-[#0E2F23] via-[#151D1B] to-[#111216] p-4">
                <div className="flex items-center justify-between">
                  <h2 className="font-display text-[17px] font-bold text-white">Live Cricket Center</h2>
                  <span className="rounded bg-[#142F25] px-2 py-0.5 text-[10px] font-bold text-[#1EE67B]">
                    UPDATES
                  </span>
                </div>
                <p className="mt-2 text-xs text-[#9B9FA8]">
                  Live international, BPL, IPL & ICC cricket fixtures stream automatically when matches go live.
                </p>
                {sportsMatches.length > 0 && (
                  <div className="mt-4 grid gap-3 sm:grid-cols-2">
                    {sportsMatches.slice(0, 4).map((m) => (
                      <MatchCard
                        key={m.id}
                        match={m}
                        reminded={remindedMatchIds.includes(m.id)}
                        onNotify={() => toggleMatchReminder(m.id, `${m.home} vs ${m.away}`)}
                      />
                    ))}
                  </div>
                )}
              </div>
            </main>
          ) : homeCategory === 'ShortTV' ? (
            /* SHORTTV TAB (exact video 00:23–00:24: centered peekable vertical carousel + Latest/Hottest/All + Trending Now 🔥) */
            <ShortTvSection
              items={shortsItems}
              loading={loadingShorts}
              filter={shortFilter}
              heroIdx={shortHeroIdx}
              onSelectHeroIdx={setShortHeroIdx}
              onChangeFilter={selectShortFilter}
              onOpenItem={openItem}
            />
          ) : homeCategory === 'TV Channel' ? (
            /* TV CHANNEL TAB (exact video 00:26–00:27, 00:43–00:44 + attached Select a Country screenshot) */
            <main className="mx-auto max-w-6xl px-3.5 pt-2.5">
              <div className="flex items-center justify-between">
                <button
                  onClick={() => setCountryModalOpen(true)}
                  className="flex items-center gap-2 rounded-lg bg-[#1C1E24] px-3 py-2 text-sm font-semibold text-white transition active:scale-95"
                >
                  <span className="text-base leading-none">{activeCountry.flag}</span>
                  <span>{activeCountry.name}</span>
                  <ChevronDown className="h-4 w-4 text-[#8C909A]" />
                </button>
                <span className="text-[11px] text-[#8C909A]">Local time: {localTimeStr}</span>
              </div>

              <h2 className="mt-5 font-display text-[16px] font-bold text-white">Top Picks</h2>
              <div className="no-scrollbar mt-2.5 flex gap-3 overflow-x-auto pb-1">
                {activeCountry.topPicks.map((ch) => (
                  <button
                    key={ch.name}
                    onClick={() => {
                      setSearchQuery(ch.name);
                      setSearchOpen(true);
                    }}
                    className="flex w-[76px] shrink-0 flex-col items-center gap-1.5"
                  >
                    <div className="flex h-[68px] w-[68px] items-center justify-center rounded-xl bg-white shadow-sm">
                      <span
                        className="font-display text-sm font-black tracking-tight"
                        style={{ color: ch.accent }}
                      >
                        {ch.abbr}
                      </span>
                    </div>
                    <span className="w-full truncate text-center text-[11px] font-medium text-[#D5D8E0]">
                      {ch.name}
                    </span>
                  </button>
                ))}
              </div>

              <h2 className="mt-6 font-display text-[16px] font-bold text-white">All Channels</h2>
              <div className="mt-2 divide-y divide-white/[0.06]">
                {activeCountry.channels.map((ch) => (
                  <button
                    key={ch.name}
                    onClick={() => {
                      setSearchQuery(ch.name);
                      setSearchOpen(true);
                    }}
                    className="flex w-full items-center justify-between py-3.5 text-left transition hover:bg-white/[0.02]"
                  >
                    <div className="flex min-w-0 items-center gap-3">
                      <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-md bg-[#1C1E24] text-base">
                        {activeCountry.flag}
                      </span>
                      <span className="truncate text-[14px] font-medium text-white">{ch.name}</span>
                    </div>
                    <div className="flex shrink-0 items-center gap-2.5">
                      <span className="text-[11px] font-semibold tracking-wider text-[#8C909A]">{ch.lang}</span>
                      <span className="flex h-8 w-8 items-center justify-center rounded-full bg-[#262830] text-[#1EE67B]">
                        <EqualizerBars />
                      </span>
                    </div>
                  </button>
                ))}
              </div>

              <p className="py-7 text-center text-xs text-[#666973]">— No more content —</p>
            </main>
          ) : homeCategory !== 'Trending' ? (
            /* LIVE FILTERED CATEGORY VIEW — Movie & TV tabs get Hero + Categories strip just like video 00:36 & 00:38! */
            <main className="mx-auto max-w-6xl">
              {loadingCategory && !categoryCache[homeCategory] ? (
                <MovieBoxTabSkeleton />
              ) : (
                <>
                  {(homeCategory === 'Movie' || homeCategory === 'TV') &&
                    (categoryCache[homeCategory]?.length ?? 0) > 0 && (
                      <>
                        <HeroCarouselBlock
                          items={(categoryCache[homeCategory] ?? []).slice(0, 5)}
                          activeIdx={heroIndex % Math.max(1, Math.min(5, categoryCache[homeCategory]?.length ?? 1))}
                          onSelectIdx={setHeroIndex}
                          onOpenItem={openItem}
                        />
                        <section className="mt-4 px-3.5">
                          <h2 className="font-display text-[16.5px] font-bold text-white">Categories</h2>
                          <div className="no-scrollbar mt-2.5 flex gap-2.5 overflow-x-auto pb-1">
                            {(homeCategory === 'TV'
                              ? [
                                  { label: 'All', category: 'TV', activeEmerald: true },
                                  { label: 'Western', category: 'TV', country: 'United States' },
                                  { label: 'K-Drama', category: 'TV', country: 'Korea' },
                                  { label: 'C-Drama', category: 'TV', country: 'China' },
                                  { label: 'Anime', category: 'Anime', genre: 'Anime' },
                                ]
                              : VISUAL_CATEGORIES
                            ).map((vc, idx) => {
                              const list = categoryCache[homeCategory] ?? [];
                              const thumb = list[idx % Math.max(1, list.length)]?.backdrop || list[idx % Math.max(1, list.length)]?.poster || '';
                              return (
                                <button
                                  key={`tab-vc-${vc.label}`}
                                  onClick={() => openVisualCategory(vc as (typeof VISUAL_CATEGORIES)[number])}
                                  className={`relative h-[46px] min-w-[96px] shrink-0 overflow-hidden rounded-[10px] transition active:scale-95 ${
                                    vc.activeEmerald
                                      ? 'bg-[#0F2C22] ring-1 ring-[#1ED760]/60'
                                      : 'bg-[#1C1E24] ring-1 ring-white/10'
                                  }`}
                                >
                                  {!vc.activeEmerald && thumb && (
                                    <img
                                      src={thumb}
                                      alt=""
                                      referrerPolicy="no-referrer"
                                      className="h-full w-full object-cover opacity-45"
                                    />
                                  )}
                                  {!vc.activeEmerald && (
                                    <div className="absolute inset-0 bg-gradient-to-r from-black/70 via-black/45 to-black/70" />
                                  )}
                                  <span
                                    className={`absolute inset-0 flex items-center justify-center px-3 text-[13px] font-bold ${
                                      vc.activeEmerald ? 'text-[#1ED760]' : 'text-white drop-shadow'
                                    }`}
                                  >
                                    {vc.label}
                                  </span>
                                </button>
                              );
                            })}
                          </div>
                        </section>
                      </>
                    )}
                  <section className="mt-4 px-3.5">
                    <div className="flex items-center justify-between">
                      <h2 className="font-display text-[17px] font-bold text-white">
                        {homeCategory === 'TV'
                          ? 'Trending TV'
                          : homeCategory === 'Movie'
                            ? 'Trending Movie'
                            : `Top ${homeCategory}`}
                      </h2>
                      <span className="text-xs font-medium text-[#8C909A]">All &gt;</span>
                    </div>
                    <div className="mt-3 grid grid-cols-3 gap-2.5 sm:grid-cols-4 md:grid-cols-5 lg:grid-cols-6">
                      {(categoryCache[homeCategory] ?? []).map((item, idx) => (
                        <PosterCard
                          key={item.id}
                          item={item}
                          showFree={idx % 5 === 1}
                          onClick={() => openItem(item)}
                        />
                      ))}
                    </div>
                  </section>
                </>
              )}
            </main>
          ) : loadingHome ? (
            /* LOADING SKELETON FOR TRENDING HOME (exact MovieBox centered emerald spinner) */
            <main className="mx-auto max-w-6xl">
              <MovieBoxTabSkeleton />
            </main>
          ) : homeError || !homeFeed ? (
            <main className="mx-auto flex max-w-md flex-col items-center justify-center px-4 py-24 text-center">
              <p className="text-sm font-semibold text-white">{homeError || 'Feed unavailable'}</p>
              <button
                onClick={loadHome}
                className="mt-4 inline-flex items-center gap-2 rounded-full bg-[#1EE67B] px-5 py-2.5 text-xs font-extrabold text-[#0A1410]"
              >
                <RefreshCw className="h-4 w-4" />
                Retry
              </button>
            </main>
          ) : (
            /* REAL LIVE TRENDING HOME FEED (100% Video 00:01–00:24 Exact Section Sequence!) */
            <main className="mx-auto max-w-6xl">
              {/* 1. Full-Bleed Hero Banner with Smooth Auto-Crossfade & Overlapping Peekable Mini-Cards */}
              {activeHero && (
                <HeroCarouselBlock
                  items={heroItems}
                  activeIdx={heroIndex % Math.max(1, heroItems.length)}
                  onSelectIdx={setHeroIndex}
                  onOpenItem={openItem}
                />
              )}

              {/* 2. FOOTBALL LIVE ROW RIGHT UNDER HERO (video 00:02–00:03) */}
              {sportsMatches.length > 0 && (
                <section className="mt-4 px-3.5">
                  <div className="flex items-center justify-between">
                    <h2 className="font-display text-[16.5px] font-bold text-white">Football Live</h2>
                    <button
                      onClick={() => setHomeCategory('Football')}
                      className="flex items-center gap-0.5 text-xs font-medium text-[#9A9FA8] hover:text-white"
                    >
                      All <ChevronRight className="h-3.5 w-3.5" />
                    </button>
                  </div>
                  <div className="no-scrollbar mt-2.5 flex gap-3 overflow-x-auto pb-1">
                    {sportsMatches.slice(0, 6).map((m) => (
                      <div key={m.id} className="w-[264px] shrink-0">
                        <MatchCard
                          match={m}
                          reminded={remindedMatchIds.includes(m.id)}
                          onNotify={() => toggleMatchReminder(m.id, `${m.home} vs ${m.away}`)}
                        />
                      </div>
                    ))}
                  </div>
                </section>
              )}

              {/* 3. SERIES RANKINGS + Popular/TOP100/Anime/K-Drama/Black Drama + Huge Rank Digits (video 00:02–00:03) */}
              <section className="mt-5 px-3.5">
                <div className="flex items-center justify-between">
                  <h2 className="font-display text-[16.5px] font-bold text-white">Series Rankings</h2>
                  <button
                    onClick={() => setHomeCategory('TV')}
                    className="flex items-center gap-0.5 text-xs font-medium text-[#9A9FA8] hover:text-white"
                  >
                    All <ChevronRight className="h-3.5 w-3.5" />
                  </button>
                </div>

                <div className="no-scrollbar mt-2 flex gap-2 overflow-x-auto pb-1">
                  {SERIES_SUB_FILTERS.map((f) => {
                    const active = f.id === seriesSubFilter;
                    return (
                      <button
                        key={f.id}
                        onClick={() => setSeriesSubFilter(f.id)}
                        className={`shrink-0 rounded-lg px-3.5 py-1.5 text-[12.5px] transition ${
                          active
                            ? 'bg-[#2B2E36] font-bold text-white'
                            : 'bg-[#181A20] font-medium text-[#9A9FA8] hover:text-white/85'
                        }`}
                      >
                        {f.label}
                      </button>
                    );
                  })}
                </div>

                {loadingSeriesSub ? (
                  <SkeletonRow />
                ) : (
                  <div className="no-scrollbar mt-2.5 flex gap-2.5 overflow-x-auto pb-1">
                    {trendingSeriesList.slice(0, 12).map((item, idx) => (
                      <div key={item.id} className="w-[114px] shrink-0 sm:w-[138px]">
                        <PosterCard
                          item={item}
                          rank={idx + 1}
                          highlightFirst={idx === 0}
                          onClick={() => openItem(item)}
                        />
                      </div>
                    ))}
                  </div>
                )}
              </section>

              {/* 4. MOVIE RANKINGS + Popular/Nollywood/Action/Crime/Horror + Huge Rank Digits (video 00:03) */}
              {homeFeed.trending.length > 0 && (
                <section className="mt-5 px-3.5">
                  <div className="flex items-center justify-between">
                    <h2 className="font-display text-[16.5px] font-bold text-white">Movie Rankings</h2>
                    <button
                      onClick={() => setHomeCategory('Movie')}
                      className="flex items-center gap-0.5 text-xs font-medium text-[#9A9FA8] hover:text-white"
                    >
                      All <ChevronRight className="h-3.5 w-3.5" />
                    </button>
                  </div>

                  <div className="no-scrollbar mt-2 flex gap-2 overflow-x-auto pb-1">
                    {MOVIE_SUB_FILTERS.map((f) => {
                      const active = f.id === movieSubFilter;
                      return (
                        <button
                          key={f.id}
                          onClick={() => setMovieSubFilter(f.id)}
                          className={`shrink-0 rounded-lg px-3.5 py-1.5 text-[12.5px] transition ${
                            active
                              ? 'bg-[#2B2E36] font-bold text-white'
                              : 'bg-[#181A20] font-medium text-[#9A9FA8] hover:text-white/85'
                          }`}
                        >
                          {f.label}
                        </button>
                      );
                    })}
                  </div>

                  {loadingMovieSub ? (
                    <SkeletonRow />
                  ) : (
                    <div className="no-scrollbar mt-2.5 flex gap-2.5 overflow-x-auto pb-1">
                      {trendingMoviesList.map((item, idx) => (
                        <div key={item.id} className="w-[114px] shrink-0 sm:w-[138px]">
                          <PosterCard
                            item={item}
                            rank={idx + 1}
                            showFree={idx === 1}
                            onClick={() => openItem(item)}
                          />
                        </div>
                      ))}
                    </div>
                  )}
                </section>
              )}

              {/* 5. CATEGORIES VISUAL THUMBNAIL STRIP (video 00:04–00:13: All emerald-active + Hollywood/Bollywood/Western...) */}
              <section className="mt-5 px-3.5">
                <div className="flex items-center justify-between">
                  <h2 className="font-display text-[16.5px] font-bold text-white">Categories</h2>
                  <button
                    onClick={() => setInterestsSheetOpen(true)}
                    className="text-[11.5px] font-semibold text-[#1ED760] hover:underline"
                  >
                    Pick Interests
                  </button>
                </div>
                <div className="no-scrollbar mt-2.5 flex gap-2.5 overflow-x-auto pb-1">
                  {VISUAL_CATEGORIES.map((vc, idx) => {
                    const thumb =
                      homeFeed.trending[idx % Math.max(1, homeFeed.trending.length)]?.backdrop ||
                      homeFeed.banners[idx % Math.max(1, homeFeed.banners.length)]?.poster ||
                      '';
                    return (
                      <button
                        key={vc.label}
                        onClick={() => openVisualCategory(vc)}
                        className={`relative h-[46px] min-w-[96px] shrink-0 overflow-hidden rounded-[10px] transition active:scale-95 ${
                          vc.activeEmerald
                            ? 'bg-[#0F2C22] ring-1 ring-[#1ED760]/55'
                            : 'bg-[#1C1E24] ring-1 ring-white/10'
                        }`}
                      >
                        {!vc.activeEmerald && thumb && (
                          <img
                            src={thumb}
                            alt=""
                            referrerPolicy="no-referrer"
                            className="h-full w-full object-cover opacity-45"
                          />
                        )}
                        {!vc.activeEmerald && (
                          <div className="absolute inset-0 bg-gradient-to-r from-black/70 via-black/45 to-black/70" />
                        )}
                        <span
                          className={`absolute inset-0 flex items-center justify-center px-3 text-center text-[13px] font-bold ${
                            vc.activeEmerald ? 'text-[#1ED760]' : 'text-white drop-shadow'
                          }`}
                        >
                          {vc.label}
                        </span>
                      </button>
                    );
                  })}
                </div>
              </section>

              {/* 6. ANIME RANKINGS + Trending/TOP100/Super Power/Reincarnation (video 00:06–00:14) */}
              {animeRankingsList.length > 0 && (
                <section className="mt-5 px-3.5">
                  <div className="flex items-center justify-between">
                    <h2 className="font-display text-[16.5px] font-bold text-white">Anime Rankings</h2>
                    <button
                      onClick={() => setHomeCategory('Anime')}
                      className="flex items-center gap-0.5 text-xs font-medium text-[#9A9FA8] hover:text-white"
                    >
                      All <ChevronRight className="h-3.5 w-3.5" />
                    </button>
                  </div>

                  <div className="no-scrollbar mt-2 flex gap-2 overflow-x-auto pb-1">
                    {ANIME_SUB_FILTERS.map((f) => {
                      const active = f.id === animeSubFilter;
                      return (
                        <button
                          key={f.id}
                          onClick={() => setAnimeSubFilter(f.id)}
                          className={`shrink-0 rounded-lg px-3.5 py-1.5 text-[12.5px] transition ${
                            active
                              ? 'bg-[#2B2E36] font-bold text-white'
                              : 'bg-[#181A20] font-medium text-[#9A9FA8] hover:text-white/85'
                          }`}
                        >
                          {f.label}
                        </button>
                      );
                    })}
                  </div>

                  {loadingAnimeSub ? (
                    <SkeletonRow />
                  ) : (
                    <div className="no-scrollbar mt-2.5 flex gap-2.5 overflow-x-auto pb-1">
                      {animeRankingsList.slice(0, 12).map((item, idx) => (
                        <div key={`anime-${item.id}`} className="w-[114px] shrink-0 sm:w-[138px]">
                          <PosterCard
                            item={item}
                            rank={idx + 1}
                            showFree={idx === 1}
                            onClick={() => openItem(item)}
                          />
                        </div>
                      ))}
                    </div>
                  )}
                </section>
              )}

              {/* 7. COMING SOON WITH CALENDAR DATE + REMINDER BELL + 🔥 BOOKED COUNT (video 00:18–00:19) */}
              {homeFeed.upcoming && homeFeed.upcoming.length > 0 && (
                <section className="mt-6 px-3.5">
                  <div className="flex items-center justify-between">
                    <h2 className="font-display text-[16.5px] font-bold text-white">Coming Soon</h2>
                    <button
                      onClick={() => setSearchOpen(true)}
                      className="flex items-center gap-0.5 text-xs font-medium text-[#9A9FA8] hover:text-white"
                    >
                      All <ChevronRight className="h-3.5 w-3.5" />
                    </button>
                  </div>
                  <div className="no-scrollbar mt-2.5 flex gap-2.5 overflow-x-auto pb-1">
                    {homeFeed.upcoming.map((item) => (
                      <div key={item.id} className="w-[114px] shrink-0 sm:w-[138px]">
                        <ComingSoonCard
                          item={item}
                          reminded={remindedUpcomingIds.includes(item.id)}
                          onToggleRemind={() => {
                            setRemindedUpcomingIds((prev) => {
                              const has = prev.includes(item.id);
                              showToast(has ? `Removed reminder for ${item.title}` : `Booked reminder for ${item.title}`);
                              return has ? prev.filter((x) => x !== item.id) : [...prev, item.id];
                            });
                          }}
                          onClick={() => openItem(item)}
                        />
                      </div>
                    ))}
                  </div>
                </section>
              )}

              {/* 8. OTT PLATFORMS HUB STRIP */}
              {homeFeed.platforms && homeFeed.platforms.length > 0 && (
                <section className="mt-6 px-3.5">
                  <div className="flex items-center justify-between">
                    <h2 className="font-display text-[16.5px] font-bold text-white">Platforms</h2>
                    <span className="text-[11px] font-medium text-[#8C909A]">OTT Originals</span>
                  </div>
                  <div className="no-scrollbar mt-2.5 flex gap-2.5 overflow-x-auto pb-1">
                    {homeFeed.platforms.map((p) => {
                      const st = OTT_STYLE_MAP[p.name] ?? {
                        label: p.name,
                        bg: 'from-[#222530] to-[#171920]',
                        accent: '#1ED760',
                      };
                      return (
                        <button
                          key={p.name}
                          onClick={() => openOttPlatform(p.name)}
                          className={`flex h-[46px] min-w-[104px] shrink-0 items-center justify-center rounded-lg border border-white/10 bg-gradient-to-br ${st.bg} px-3.5 transition active:scale-95`}
                        >
                          <span
                            className="font-display text-[13px] font-extrabold tracking-tight"
                            style={{ color: st.accent }}
                          >
                            {st.label}
                          </span>
                        </button>
                      );
                    })}
                  </div>
                </section>
              )}

              {/* 9. REAL CURATED UPSTREAM SECTIONS (Watch Next, K-Drama, C-Drama, Action, Horror, etc.) */}
              {homeFeed.sections.map((sec) => (
                <section key={sec.id} className="mt-6 px-3.5">
                  <div className="flex items-center justify-between">
                    <h2 className="font-display text-[16.5px] font-bold text-white">{sec.title}</h2>
                    <button
                      onClick={() => setSearchOpen(true)}
                      className="flex items-center gap-0.5 text-xs font-medium text-[#9A9FA8] hover:text-white"
                    >
                      All <ChevronRight className="h-3.5 w-3.5" />
                    </button>
                  </div>
                  <div className="no-scrollbar mt-2.5 flex gap-2.5 overflow-x-auto pb-1">
                    {sec.items.map((item) => (
                      <div key={`${sec.id}-${item.id}`} className="w-[114px] shrink-0 sm:w-[138px]">
                        <PosterCard item={item} onClick={() => openItem(item)} />
                      </div>
                    ))}
                  </div>
                </section>
              ))}
            </main>
          )}
        </div>
      )}

      {/* PREMIUM / SHORTTV BOTTOM TAB */}
      {activeTab === 'premium' && (
        <div className="mx-auto max-w-6xl pt-3">
          <div className="flex items-center justify-between px-3.5">
            <h1 className="font-display text-xl font-bold text-white">ShortTV</h1>
            <button
              onClick={() => setSearchOpen(true)}
              className="flex h-9 w-9 items-center justify-center rounded-full bg-[#1C1E24] text-white"
              aria-label="Search ShortTV"
            >
              <Search className="h-4 w-4" />
            </button>
          </div>
          <ShortTvSection
            items={shortsItems}
            loading={loadingShorts}
            filter={shortFilter}
            heroIdx={shortHeroIdx}
            onSelectHeroIdx={setShortHeroIdx}
            onChangeFilter={selectShortFilter}
            onOpenItem={openItem}
          />
        </div>
      )}

      {/* DOWNLOADS TAB */}
      {activeTab === 'downloads' && (
        <main className="mx-auto max-w-6xl px-3.5 pt-4">
          <div className="flex items-center justify-between">
            <h1 className="font-display text-[24px] font-bold text-white">Downloads</h1>
            {downloads.length > 0 ? (
              <button
                onClick={() => {
                  setDownloads([]);
                  showToast('Cleared downloads list');
                }}
                className="flex items-center gap-1.5 rounded-full bg-[#1F222A] px-3 py-1.5 text-xs font-semibold text-[#FF5C5C]"
              >
                <Trash2 className="h-3.5 w-3.5" />
                Clear All
              </button>
            ) : (
              <button
                onClick={() => setSearchOpen(true)}
                className="rounded-full bg-[#1F222A] px-3.5 py-1.5 text-xs font-semibold text-[#1EE67B]"
              >
                Browse
              </button>
            )}
          </div>

          <div className="mt-2.5 flex items-center justify-between text-xs text-[#8C909A]">
            <span>Downloaded ({downloads.length})</span>
            <span>Direct HD MP4</span>
          </div>

          <div className="mt-3.5 flex gap-2">
            {(['All', 'Ready', 'Active'] as const).map((f) => {
              const active = downloadFilter === f;
              const count = f === 'Active' ? 0 : downloads.length;
              return (
                <button
                  key={f}
                  onClick={() => setDownloadFilter(f)}
                  className={`rounded-full px-4 py-1.5 text-xs font-bold transition ${
                    active ? 'bg-white text-black' : 'bg-[#1C1E24] text-[#9B9FA8] hover:text-white'
                  }`}
                >
                  {f} ({count})
                </button>
              );
            })}
          </div>

          {downloads.length === 0 || downloadFilter === 'Active' ? (
            <div className="mt-16 flex flex-col items-center justify-center text-center">
              <div className="flex h-16 w-16 items-center justify-center rounded-2xl bg-[#1C1E24] text-[#6E727D]">
                <FolderDown className="h-8 w-8" />
              </div>
              <p className="mt-4 text-sm font-semibold text-white">Your downloads will show up here</p>
              <p className="mt-1 max-w-xs text-xs text-[#8C909A]">
                Tap any movie or episode and hit Download to save MP4 files directly.
              </p>
              <button
                onClick={() => {
                  setActiveTab('home');
                  setHomeCategory('Trending');
                }}
                className="mt-5 rounded-full bg-[#22242C] px-5 py-2 text-xs font-semibold text-white transition hover:bg-[#2B2E38]"
              >
                Find more free sources
              </button>
            </div>
          ) : (
            <div className="mt-4 grid gap-3 md:grid-cols-2">
              {downloads.map((d) => (
                <div
                  key={d.item.id}
                  onClick={() => openItem(d.item)}
                  className="flex cursor-pointer items-center gap-3 rounded-xl bg-[#1C1E24] p-3"
                >
                  <img
                    src={d.item.poster}
                    alt={d.item.title}
                    referrerPolicy="no-referrer"
                    className="h-20 w-14 shrink-0 rounded-lg object-cover"
                  />
                  <div className="min-w-0 flex-1">
                    <p className="truncate text-sm font-bold text-white">{d.item.title}</p>
                    <p className="mt-1 text-xs text-[#8C909A]">{d.quality} · Saved MP4</p>
                    <div className="mt-2 h-1.5 w-full overflow-hidden rounded-full bg-white/10">
                      <div className="h-full w-full rounded-full bg-[#1EE67B]" />
                    </div>
                  </div>
                  <button
                    onClick={(e) => {
                      e.stopPropagation();
                      setDownloads((prev) => prev.filter((x) => x.item.id !== d.item.id));
                    }}
                    className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full text-[#8C909A] hover:bg-white/10 hover:text-white"
                    aria-label="Delete"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              ))}
            </div>
          )}
        </main>
      )}

      {/* ME / PROFILE TAB (100% Video 00:29–00:31 Match) */}
      {activeTab === 'me' && (
        <main className="mx-auto max-w-4xl px-3.5 pt-3">
          <div className="flex justify-end">
            <button
              onClick={() => showToast('QR Scanner ready')}
              className="flex h-9 w-9 items-center justify-center rounded-full text-white/90 hover:bg-white/10"
              aria-label="QR"
            >
              <QrCode className="h-5 w-5" />
            </button>
          </div>

          {/* Account Header Row */}
          <div className="mt-1 flex items-center justify-between gap-3">
            <div className="flex items-center gap-3">
              <BrandMark size={42} />
              <div>
                <h1 className="font-display text-[20px] font-bold tracking-tight text-white">
                  Log in to your account
                </h1>
                <p className="mt-0.5 text-[12px] text-[#8B929E]">ID: 997060743</p>
              </div>
            </div>
            <button
              onClick={() => showToast('Signed in locally • Free HD Sync Active')}
              className="rounded-lg bg-[#1ED760] px-4 py-2 text-[13px] font-bold text-[#08130D] transition active:scale-95"
            >
              Log in
            </button>
          </div>

          {/* Emerald Promo Strip */}
          <button
            onClick={() => setActiveTab('downloads')}
            className="mt-3.5 flex w-full items-center justify-between rounded-xl bg-[#0F2B22] px-3.5 py-2.5 text-left text-[12.5px] font-medium text-[#1ED760]"
          >
            <span className="flex items-center gap-2">
              <Gift className="h-4 w-4 shrink-0" />
              <span>Gift Friends Premium, Earn Free Premium!</span>
            </span>
            <ChevronRight className="h-4 w-4 shrink-0" />
          </button>

          {/* Warm Cream-Gold Premium TV Pro Card (video 00:29–00:31) */}
          <button
            onClick={() => showToast('Premium TV Pro is 100% Free & Unlocked!')}
            className="mt-3 flex w-full items-center justify-between rounded-2xl bg-gradient-to-r from-[#F9E3AE] via-[#ECC87C] to-[#C89C52] px-4 py-3.5 text-left shadow-md"
          >
            <div className="flex items-center gap-3">
              <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-[#3B2608]/15">
                <Crown className="h-6 w-6 text-[#3B2608]" />
              </div>
              <div>
                <p className="font-display text-[17px] font-extrabold text-[#3B2608]">Premium TV Pro</p>
                <p className="text-[11.5px] font-medium text-[#5A3E15]">
                  Unlimited Free HD · Until 01-01-2050
                </p>
              </div>
            </div>
            <span className="shrink-0 rounded-full bg-[#3B2608] px-4 py-1.5 text-[12.5px] font-bold text-[#FDE6B0]">
              Renew
            </span>
          </button>

          {/* Rewards Center Dark-Amber Banner (video 00:29–00:30) */}
          <button
            onClick={() => setInterestsSheetOpen(true)}
            className="mt-3 flex w-full items-center justify-between rounded-xl border border-[#C89C52]/20 bg-gradient-to-r from-[#2A2217] via-[#1E1C1A] to-[#1A1C22] px-4 py-3 text-left"
          >
            <div className="flex items-center gap-3">
              <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-[#C89C52]/20 text-[#F5C563]">
                <Star className="h-5 w-5 fill-[#F5C563]" />
              </div>
              <div>
                <p className="text-[14px] font-bold text-[#F5D080]">Rewards Center</p>
                <p className="text-[11.5px] text-[#B8A582]">Win big Prizes &amp; Personalize Feed!</p>
              </div>
            </div>
            <ChevronRight className="h-4 w-4 text-[#B8A582]" />
          </button>

          {/* Watch History + Clean Native Menu List */}
          <div className="mt-4 divide-y divide-white/[0.06]">
            <div className="py-3">
              <div className="flex items-center justify-between">
                <span className="flex items-center gap-3 text-[15px] font-medium text-white">
                  <Clock className="h-5 w-5 text-white/85" />
                  Watch History
                </span>
                <ChevronRight className="h-4 w-4 text-[#8C909A]" />
              </div>

              {history.length > 0 && (
                <div className="no-scrollbar mt-3 flex gap-2.5 overflow-x-auto pb-1">
                  {history.slice(0, 8).map((m) => (
                    <button key={m.id} onClick={() => openItem(m)} className="w-32 shrink-0 text-left">
                      <div className="relative aspect-video overflow-hidden rounded-lg">
                        <img
                          src={m.backdrop || m.poster}
                          alt={m.title}
                          referrerPolicy="no-referrer"
                          className="h-full w-full object-cover"
                        />
                      </div>
                      <p className="mt-1.5 truncate text-xs text-[#C2C6D0]">{m.title}</p>
                    </button>
                  ))}
                </div>
              )}
            </div>

            <MeRow
              icon={<Bookmark className="h-5 w-5" />}
              label="My List"
              trailing={<span className="text-xs text-[#8C909A]">{watchlist.length}</span>}
              onClick={() => {
                if (watchlist[0]) openItem(watchlist[0]);
                else showToast('Add movies to your list from any detail page');
              }}
            />
            <MeRow
              icon={<Bell className="h-5 w-5" />}
              label="Messages"
              trailing={
                <span className="flex h-5 min-w-5 items-center justify-center rounded-full bg-[#E53935] px-1.5 text-[11px] font-bold text-white">
                  2
                </span>
              }
              onClick={() => showToast('Live MovieBox catalog connected')}
            />
            <MeRow
              icon={<Tv className="h-5 w-5" />}
              label="TV Download & Web Link"
              trailing={
                <span className="rounded bg-[#E53935] px-1.5 py-0.5 text-[10px] font-extrabold text-white">
                  NEW
                </span>
              }
              onClick={() => showToast('MovieBox Mobile link copied')}
            />
            <MeRow
              icon={<MessageSquare className="h-5 w-5" />}
              label="My Activity"
              trailing={<span className="text-xs text-[#8C909A]">{history.length}</span>}
              onClick={() => showToast(`${history.length} titles watched`)}
            />
            <MeRow
              icon={<Settings className="h-5 w-5" />}
              label="Settings"
              trailing={<span className="h-2 w-2 rounded-full bg-[#E53935]" />}
              onClick={() => showToast('Auto HD streaming active')}
            />
            <MeRow
              icon={<ExternalLink className="h-5 w-5" />}
              label="Feedback"
              onClick={() => showToast('Thanks for your feedback!')}
            />
          </div>

          <div className="mt-6 flex items-center justify-center gap-2 pb-4 text-xs text-[#8C909A]">
            <span>Official website: movie-box.co</span>
            <button
              onClick={() => showToast('Link copied to clipboard')}
              className="font-semibold text-[#1ED760]"
            >
              Copy link
            </button>
          </div>
        </main>
      )}

      {/* SELECT A COUNTRY MODAL SHEET (exact match to attached screenshot!) */}
      {countryModalOpen && (
        <div
          onClick={() => setCountryModalOpen(false)}
          className="fixed inset-0 z-50 flex items-end justify-center bg-black/65 backdrop-blur-[2px]"
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="flex max-h-[82vh] w-full max-w-xl flex-col rounded-t-2xl bg-[#1C1E24] px-4 pt-4 pb-6"
          >
            <div className="flex items-center justify-between">
              <h2 className="font-display text-lg font-bold text-white">Select a Country</h2>
              <button
                onClick={() => setCountryModalOpen(false)}
                className="flex h-8 w-8 items-center justify-center rounded-full text-[#9B9FA8] hover:text-white"
                aria-label="Close country selector"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="mt-3 flex h-10 items-center gap-2 rounded-lg bg-[#2A2D36] px-3">
              <Search className="h-4 w-4 text-[#8C909A]" />
              <input
                type="text"
                value={countrySearch}
                onChange={(e) => setCountrySearch(e.target.value)}
                placeholder="Search countries"
                className="w-full bg-transparent text-sm text-white placeholder-[#8C909A] focus:outline-none"
              />
            </div>

            <div className="mt-3 divide-y divide-white/[0.06] overflow-y-auto">
              {filteredCountries.map((c) => {
                const selected = c.code === selectedCountryCode;
                return (
                  <button
                    key={c.code}
                    onClick={() => {
                      setSelectedCountryCode(c.code);
                      setCountryModalOpen(false);
                      setCountrySearch('');
                    }}
                    className="flex w-full items-center justify-between py-3.5 text-left transition hover:bg-white/[0.03]"
                  >
                    <span className="flex items-center gap-3 text-sm font-medium text-white">
                      <span className="text-xl leading-none">{c.flag}</span>
                      <span>{c.name}</span>
                    </span>
                    {selected && <span className="h-2 w-2 rounded-full bg-[#1EE67B]" />}
                  </button>
                );
              })}
            </div>
          </div>
        </div>
      )}

      {/* PICK YOUR INTERESTS BOTTOM SHEET (video 00:16–00:17) */}
      {interestsSheetOpen && (
        <div
          onClick={() => setInterestsSheetOpen(false)}
          className="fixed inset-0 z-50 flex items-end justify-center bg-black/65 backdrop-blur-[2px]"
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-xl rounded-t-2xl border-t border-white/10 bg-[#1B1D24] px-5 pt-5 pb-7"
          >
            <div className="flex items-start justify-between">
              <div>
                <h2 className="font-display text-[18px] font-bold text-white">Pick Your Interests</h2>
                <p className="mt-1 text-[12.5px] text-[#9A9FA8]">
                  Pick up to 6 interests to personalize your feed
                </p>
              </div>
              <button
                onClick={() => setInterestsSheetOpen(false)}
                className="flex h-8 w-8 items-center justify-center rounded-full text-[#9A9FA8] hover:bg-white/10 hover:text-white"
                aria-label="Close interests"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="mt-4 flex flex-wrap gap-2">
              {INTEREST_TOPICS.map((topic) => {
                const picked = selectedInterests.includes(topic);
                return (
                  <button
                    key={topic}
                    onClick={() => {
                      setSelectedInterests((prev) => {
                        if (prev.includes(topic)) return prev.filter((x) => x !== topic);
                        if (prev.length >= 6) {
                          showToast('You can select up to 6 interests');
                          return prev;
                        }
                        return [...prev, topic];
                      });
                    }}
                    className={`rounded-lg px-3.5 py-2 text-[12.5px] font-medium transition active:scale-95 ${
                      picked
                        ? 'bg-[#0F2C22] text-[#1ED760] ring-1 ring-[#1ED760]'
                        : 'bg-[#262933] text-[#D4D8E2] hover:bg-[#2E323E]'
                    }`}
                  >
                    {topic}
                  </button>
                );
              })}
            </div>

            <button
              onClick={() => {
                try {
                  localStorage.setItem('mb_interests', JSON.stringify(selectedInterests));
                } catch {
                  // ignore
                }
                setInterestsSheetOpen(false);
                showToast('Feed personalized to your interests!');
              }}
              className="mt-5 h-11 w-full rounded-xl bg-[#1ED760] text-[14.5px] font-bold text-[#08130D] transition active:scale-[0.98]"
            >
              Confirm
            </button>
          </div>
        </div>
      )}

      {/* DOCKED 4-TAB MOVIEBOX BOTTOM NAVIGATION BAR (exact icons + active emerald label) */}
      <nav className="fixed inset-x-0 bottom-0 z-40 border-t border-white/[0.06] bg-[#111216]/96 backdrop-blur-md">
        <div
          className="pointer-events-none absolute inset-x-0 bottom-0 h-full opacity-25"
          style={{
            background: 'radial-gradient(55% 110% at 22% 100%, rgba(30, 215, 96, 0.35), transparent 72%)',
          }}
        />
        <div className="relative mx-auto grid h-[60px] max-w-xl grid-cols-4 items-center">
          <NavButton
            active={activeTab === 'home'}
            label="Home"
            icon={<HomeTabIcon active={activeTab === 'home'} />}
            onClick={() => setActiveTab('home')}
          />
          <NavButton
            active={activeTab === 'premium'}
            label="Premium"
            icon={<Crown className="h-[21px] w-[21px]" strokeWidth={activeTab === 'premium' ? 2.2 : 1.75} />}
            onClick={() => setActiveTab('premium')}
          />
          <NavButton
            active={activeTab === 'downloads'}
            label="Downloads"
            icon={<DownloadTabIcon active={activeTab === 'downloads'} />}
            onClick={() => setActiveTab('downloads')}
          />
          <NavButton
            active={activeTab === 'me'}
            label="Me"
            badge
            icon={<MeTabIcon active={activeTab === 'me'} />}
            onClick={() => setActiveTab('me')}
          />
        </div>
      </nav>

      {toast && <ToastBanner message={toast} />}
    </div>
  );
}

/* ---------------- MovieBox Pixel-Exact Subcomponents ---------------- */

/** Reusable MovieBox Full-Bleed Hero Banner + Overlapping Peekable Mini-Card Strip (video 00:02, 00:33–00:38) */
function HeroCarouselBlock({
  items,
  activeIdx,
  onSelectIdx,
  onOpenItem,
}: {
  items: MediaItem[];
  activeIdx: number;
  onSelectIdx: (i: number) => void;
  onOpenItem: (item: MediaItem) => void;
}) {
  const activeHero = items[activeIdx % Math.max(1, items.length)];
  if (!activeHero) return null;
  return (
    <section className="relative overflow-hidden sm:mx-3.5 sm:mt-2 sm:rounded-2xl">
      <div className="relative h-[252px] w-full sm:h-[328px]">
        <img
          key={activeHero.id}
          src={activeHero.backdrop || activeHero.poster}
          alt={activeHero.title}
          referrerPolicy="no-referrer"
          className="h-full w-full object-cover transition-opacity duration-500"
        />
        <div className="absolute inset-0 bg-gradient-to-t from-[#111216] via-[#111216]/25 to-black/30" />

        {/* Overlapping Peekable Hero Mini-Cards */}
        <div className="no-scrollbar absolute inset-x-0 bottom-2 flex gap-2.5 overflow-x-auto px-3.5 pt-4">
          {items.map((h, idx) => {
            const isCurrent = idx === activeIdx;
            return (
              <div
                key={h.id}
                onClick={() => {
                  if (isCurrent) onOpenItem(h);
                  else onSelectIdx(idx);
                }}
                className={`relative flex w-[274px] shrink-0 cursor-pointer items-center gap-2.5 rounded-xl px-2.5 py-2 backdrop-blur-md transition sm:w-[310px] ${
                  isCurrent
                    ? 'bg-[#1E212A]/92 ring-1 ring-white/14'
                    : 'bg-[#181A22]/82 opacity-80 hover:opacity-100'
                }`}
              >
                <img
                  src={h.poster}
                  alt={h.title}
                  referrerPolicy="no-referrer"
                  className="-mt-4 h-[62px] w-[44px] shrink-0 rounded-md object-cover shadow-md ring-1 ring-white/15"
                />
                <div className="min-w-0 flex-1">
                  <p className="truncate font-display text-[13.5px] font-bold text-white">{h.title}</p>
                  <p className="mt-0.5 flex items-center gap-1 truncate text-[11px] text-[#A2A6B2]">
                    <Film className="h-3 w-3 shrink-0" />
                    <span className="truncate">
                      {[h.year, ...h.genres.slice(0, 1)].filter(Boolean).join(' · ') || h.category}
                    </span>
                  </p>
                </div>
                <button
                  onClick={(e) => {
                    e.stopPropagation();
                    onOpenItem(h);
                  }}
                  className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-[#1ED760] text-white shadow-md transition active:scale-90"
                  aria-label={`Play ${h.title}`}
                >
                  <Play className="h-4 w-4 translate-x-0.5 fill-white text-white" />
                </button>
              </div>
            );
          })}
        </div>
      </div>
    </section>
  );
}

/** MovieBox Tab-Switch Skeleton with Centered Emerald Rotating Arc Spinner (video 00:37, 00:39) */
function MovieBoxTabSkeleton() {
  return (
    <div className="relative px-3.5 pt-3">
      <div className="h-[220px] w-full animate-pulse rounded-xl bg-[#1A1D24]" />
      <div className="mt-4 flex gap-2.5">
        {Array.from({ length: 4 }).map((_, i) => (
          <div key={i} className="h-[44px] w-[92px] animate-pulse rounded-lg bg-[#1A1D24]" />
        ))}
      </div>
      <div className="mt-5 grid grid-cols-3 gap-2.5">
        {Array.from({ length: 6 }).map((_, i) => (
          <div key={i}>
            <div className="aspect-[2/3] w-full animate-pulse rounded-lg bg-[#1A1D24]" />
            <div className="mt-1.5 h-3 w-3/4 animate-pulse rounded bg-[#1A1D24]" />
          </div>
        ))}
      </div>
      <div className="pointer-events-none fixed inset-0 z-20 flex items-center justify-center">
        <Loader2 className="h-8 w-8 animate-spin text-[#1ED760]" />
      </div>
    </div>
  );
}

/** Borderless MovieBox Poster Card: rounded artwork + optional green Free badge + dark English tag + huge rank digit */
function PosterCard({
  item,
  rank,
  showFree,
  highlightFirst,
  onClick,
}: {
  item: MediaItem;
  rank?: number;
  showFree?: boolean;
  highlightFirst?: boolean;
  onClick: () => void;
}) {
  return (
    <button
      onClick={onClick}
      className="group flex w-full flex-col text-left transition active:scale-[0.98]"
    >
      <div className="relative aspect-[2/3] w-full overflow-hidden rounded-lg bg-[#1A1C22]">
        <img
          src={item.poster}
          alt={item.title}
          loading="lazy"
          referrerPolicy="no-referrer"
          className="h-full w-full object-cover transition duration-300 group-hover:scale-105"
        />
        {showFree && (
          <span className="absolute top-1.5 left-1.5 rounded bg-[#16C666] px-1.5 py-0.5 text-[9.5px] font-bold text-white shadow">
            Free
          </span>
        )}
        {item.languageTag && (
          <span className="absolute top-1.5 right-1.5 rounded bg-black/68 px-1.5 py-0.5 text-[9.5px] font-medium text-white backdrop-blur-sm">
            {item.languageTag}
          </span>
        )}
        {rank !== undefined && (
          <span
            className="pointer-events-none absolute right-1 bottom-0 font-display text-[46px] font-black leading-none text-[#161820]/70 select-none drop-shadow"
            style={{ WebkitTextStroke: '1.6px rgba(255,255,255,0.72)' }}
          >
            {rank}
          </span>
        )}
      </div>
      <p
        className={`mt-1.5 truncate text-[12px] font-medium ${
          highlightFirst ? 'text-[#1ED760]' : 'text-[#E8EAEF]'
        }`}
      >
        {item.title}
      </p>
    </button>
  );
}

/** Coming Soon Card: stacked top-left date (Dec 22) + top-right Reminder Bell + bottom 🔥 booked count (video 00:18–00:19) */
function ComingSoonCard({
  item,
  reminded,
  onToggleRemind,
  onClick,
}: {
  item: MediaItem;
  reminded: boolean;
  onToggleRemind: () => void;
  onClick: () => void;
}) {
  const { month, day } = useMemo(() => {
    const raw = item.releaseDate || item.year || 'Soon';
    const d = new Date(raw);
    if (!Number.isNaN(d.getTime()) && raw.includes('-')) {
      return {
        month: d.toLocaleDateString('en-US', { month: 'short' }),
        day: String(d.getDate()),
      };
    }
    return { month: 'Soon', day: raw.slice(-2) || '26' };
  }, [item.releaseDate, item.year]);

  return (
    <div className="group flex w-full flex-col text-left">
      <div className="mb-1 flex items-center justify-between px-0.5">
        <div className="leading-none">
          <span className="block text-[10px] font-medium text-[#9A9FA8]">{month}</span>
          <span className="font-display text-[15px] font-extrabold text-white">{day}</span>
        </div>
        <button
          onClick={(e) => {
            e.stopPropagation();
            onToggleRemind();
          }}
          className={`flex h-7 w-7 items-center justify-center rounded-full transition active:scale-90 ${
            reminded ? 'bg-[#1ED760]/20 text-[#1ED760]' : 'bg-white/[0.06] text-white/85 hover:bg-white/12'
          }`}
          aria-label="Remind me"
        >
          <Bell className={`h-3.5 w-3.5 ${reminded ? 'fill-[#1ED760]' : ''}`} />
        </button>
      </div>
      <button onClick={onClick} className="w-full text-left transition active:scale-[0.98]">
        <div className="relative aspect-[2/3] w-full overflow-hidden rounded-lg bg-[#1A1C22]">
          <img
            src={item.poster}
            alt={item.title}
            loading="lazy"
            referrerPolicy="no-referrer"
            className="h-full w-full object-cover transition duration-300 group-hover:scale-105"
          />
          <div className="absolute inset-x-0 bottom-0 bg-gradient-to-t from-black/88 via-black/45 to-transparent px-1.5 pt-5 pb-1.5">
            <span className="inline-flex items-center gap-1 text-[10px] font-semibold text-white/95">
              <Flame className="h-3 w-3 fill-[#FF5B5B] text-[#FF5B5B]" />
              {item.bookedCount ? `${item.bookedCount.toLocaleString()} booked` : '2,619 booked'}
            </span>
          </div>
        </div>
        <p className="mt-1.5 truncate text-[12px] font-medium text-[#E8EAEF]">{item.title}</p>
      </button>
    </div>
  );
}

/** Exact MovieBox Football Live Match Card: dark navy-crimson gradient + pulsing red live dot + bold score + Details bar (video 00:02–00:03) */
function MatchCard({
  match,
  reminded,
  onNotify,
}: {
  match: LiveSportsMatch;
  reminded: boolean;
  onNotify: () => void;
}) {
  return (
    <div className="rounded-xl bg-gradient-to-br from-[#1A2133] via-[#1B1B26] to-[#281620] p-3 ring-1 ring-white/[0.07]">
      <div className="flex items-center gap-1.5">
        <span
          className={`h-2 w-2 shrink-0 rounded-full ${
            match.isLive ? 'animate-pulse bg-[#FF4545]' : 'bg-[#1ED760]'
          }`}
        />
        <span className="truncate text-[11.5px] font-medium text-[#B8BDC8]">{match.league}</span>
      </div>

      <div className="mt-3 flex items-center justify-between gap-2">
        <TeamBadge name={match.home} logo={match.homeLogo} />

        <div className="shrink-0 text-center">
          <p className="font-display text-[20px] font-extrabold tabular-nums tracking-tight text-white">
            {match.isLive ? `${match.homeScore} - ${match.awayScore}` : match.startTime || '0 - 0'}
          </p>
        </div>

        <TeamBadge name={match.away} logo={match.awayLogo} />
      </div>

      <button
        onClick={onNotify}
        className={`mt-3 flex h-8 w-full items-center justify-center gap-1.5 rounded-lg text-[12px] font-semibold transition active:scale-[0.98] ${
          reminded
            ? 'bg-[#1ED760] text-[#08130D]'
            : 'bg-white/[0.09] text-white/95 hover:bg-white/[0.14]'
        }`}
      >
        <span>{reminded ? 'Reminded' : 'Details'}</span>
      </button>
    </div>
  );
}

function TeamBadge({ name, logo }: { name: string; logo: string }) {
  return (
    <div className="flex w-[86px] flex-col items-center gap-1.5">
      <div className="flex h-9 w-9 items-center justify-center overflow-hidden rounded-full bg-[#262933] ring-1 ring-white/10">
        {logo ? (
          <img src={logo} alt={name} referrerPolicy="no-referrer" className="h-full w-full object-cover" />
        ) : (
          <span className="text-[11px] font-bold text-white">{name.slice(0, 2).toUpperCase()}</span>
        )}
      </div>
      <span className="w-full truncate text-center text-[11px] font-medium text-[#E4E6EC]">{name}</span>
    </div>
  );
}

/** Exact MovieBox ShortTV Layout: Large Centered Peekable Carousel + Latest/Hottest/All + Trending Now 🔥 3-col Grid (video 00:23–00:24) */
function ShortTvSection({
  items,
  loading,
  filter,
  heroIdx,
  onSelectHeroIdx,
  onChangeFilter,
  onOpenItem,
}: {
  items: MediaItem[];
  loading: boolean;
  filter: 'Latest' | 'Hottest' | 'All';
  heroIdx: number;
  onSelectHeroIdx: (i: number) => void;
  onChangeFilter: (f: 'Latest' | 'Hottest' | 'All') => void;
  onOpenItem: (item: MediaItem) => void;
}) {
  const carouselItems = items.slice(0, 8);
  const safeIdx = heroIdx % Math.max(1, carouselItems.length);
  const prevItem = carouselItems.length > 1 ? carouselItems[(safeIdx - 1 + carouselItems.length) % carouselItems.length] : null;
  const currentItem = carouselItems[safeIdx] ?? null;
  const nextItem = carouselItems.length > 1 ? carouselItems[(safeIdx + 1) % carouselItems.length] : null;

  return (
    <main className="mx-auto max-w-6xl px-3.5 pt-3">
      {loading && items.length === 0 ? (
        <div className="flex justify-center py-20">
          <Loader2 className="h-7 w-7 animate-spin text-[#1EE67B]" />
        </div>
      ) : (
        <>
          {/* Large Centered Peekable Vertical Poster Carousel */}
          {currentItem && (
            <div className="relative flex items-center justify-center gap-3 overflow-hidden py-1">
              {prevItem && (
                <button
                  onClick={() => onSelectHeroIdx((safeIdx - 1 + carouselItems.length) % carouselItems.length)}
                  className="hidden aspect-[2/3] w-[18%] max-w-[140px] shrink-0 overflow-hidden rounded-xl opacity-45 transition hover:opacity-75 sm:block"
                >
                  <img
                    src={prevItem.poster}
                    alt={prevItem.title}
                    referrerPolicy="no-referrer"
                    className="h-full w-full object-cover"
                  />
                </button>
              )}

              <div
                onClick={() => onOpenItem(currentItem)}
                className="relative aspect-[3/4] w-[66%] max-w-[270px] shrink-0 cursor-pointer overflow-hidden rounded-2xl bg-[#1A1C22] shadow-2xl ring-1 ring-white/12"
              >
                <img
                  src={currentItem.poster}
                  alt={currentItem.title}
                  referrerPolicy="no-referrer"
                  className="h-full w-full object-cover"
                />
                <div className="absolute inset-x-0 bottom-0 bg-gradient-to-t from-black/85 via-black/35 to-transparent p-3.5">
                  <p className="line-clamp-2 pr-10 font-display text-[15px] font-bold leading-snug text-white">
                    {currentItem.title}
                  </p>
                  <p className="mt-0.5 text-[11px] text-white/75">
                    {currentItem.genres.slice(0, 2).join(' · ') || 'Short Drama'}
                  </p>
                </div>
                <button
                  onClick={(e) => {
                    e.stopPropagation();
                    onOpenItem(currentItem);
                  }}
                  className="absolute right-3 bottom-3 flex h-10 w-10 items-center justify-center rounded-full bg-[#1EE67B] text-white shadow-lg transition active:scale-90"
                  aria-label={`Play ${currentItem.title}`}
                >
                  <Play className="h-4 w-4 translate-x-0.5 fill-white text-white" />
                </button>
              </div>

              {nextItem && (
                <button
                  onClick={() => onSelectHeroIdx((safeIdx + 1) % carouselItems.length)}
                  className="aspect-[2/3] w-[18%] max-w-[140px] shrink-0 overflow-hidden rounded-xl opacity-45 transition hover:opacity-75"
                >
                  <img
                    src={nextItem.poster}
                    alt={nextItem.title}
                    referrerPolicy="no-referrer"
                    className="h-full w-full object-cover"
                  />
                </button>
              )}
            </div>
          )}

          {/* 3 Dark Rounded-lg Filter Buttons: [Sparkles] Latest, [emerald Flame] Hottest, All */}
          <div className="mt-4 grid grid-cols-3 gap-2.5">
            {(['Latest', 'Hottest', 'All'] as const).map((f) => {
              const active = filter === f;
              return (
                <button
                  key={f}
                  onClick={() => onChangeFilter(f)}
                  className={`flex h-11 items-center justify-center gap-1.5 rounded-lg text-xs font-bold transition ${
                    active
                      ? 'bg-[#262933] text-white ring-1 ring-[#1EE67B]/45'
                      : 'bg-[#1C1E24] text-[#A2A6B0] hover:text-white'
                  }`}
                >
                  {f === 'Latest' && <Sparkles className="h-3.5 w-3.5 text-[#38BDF8]" />}
                  {f === 'Hottest' && <Flame className="h-3.5 w-3.5 text-[#1EE67B]" />}
                  <span>{f}</span>
                </button>
              );
            })}
          </div>

          {/* Trending Now 🔥 3-Column Borderless Poster Grid */}
          <h2 className="mt-5 font-display text-[17px] font-bold text-white">Trending Now 🔥</h2>
          <div className="mt-2.5 grid grid-cols-3 gap-2.5 sm:grid-cols-4 md:grid-cols-5 lg:grid-cols-6">
            {items.slice(0, 18).map((item) => (
              <PosterCard key={item.id} item={item} onClick={() => onOpenItem(item)} />
            ))}
          </div>
        </>
      )}
    </main>
  );
}

function EqualizerBars() {
  return (
    <svg width="14" height="14" viewBox="0 0 14 14" fill="none" aria-hidden="true">
      <rect x="2" y="6" width="2" height="6" rx="1" fill="currentColor" />
      <rect x="6" y="2.5" width="2" height="9.5" rx="1" fill="currentColor" />
      <rect x="10" y="4.5" width="2" height="7.5" rx="1" fill="currentColor" />
    </svg>
  );
}

/** Exact MovieBox Bottom Nav Icons */
function HomeTabIcon({ active }: { active: boolean }) {
  return active ? (
    <svg width="22" height="22" viewBox="0 0 24 24" fill="none" aria-hidden="true">
      <path
        d="M12 3.2L3.6 9.8C3.2 10.1 3 10.6 3 11.1V19.2C3 20.2 3.8 21 4.8 21H19.2C20.2 21 21 20.2 21 19.2V11.1C21 10.6 20.8 10.1 20.4 9.8L12 3.2Z"
        fill="#1EE67B"
      />
      <rect x="10.2" y="13" width="3.6" height="5.5" rx="1.8" fill="#111216" />
    </svg>
  ) : (
    <svg width="22" height="22" viewBox="0 0 24 24" fill="none" aria-hidden="true">
      <path
        d="M4 10.6L12 4.2L20 10.6V19.2C20 19.8 19.5 20.2 19 20.2H5C4.5 20.2 4 19.8 4 19.2V10.6Z"
        stroke="currentColor"
        strokeWidth="1.75"
        strokeLinejoin="round"
      />
      <path d="M10.5 20V14.5H13.5V20" stroke="currentColor" strokeWidth="1.75" strokeLinecap="round" />
    </svg>
  );
}

function DownloadTabIcon({ active }: { active: boolean }) {
  return (
    <svg width="21" height="21" viewBox="0 0 24 24" fill="none" aria-hidden="true">
      <rect
        x="3.5"
        y="3.5"
        width="17"
        height="17"
        rx="4.5"
        stroke="currentColor"
        strokeWidth={active ? '2.1' : '1.75'}
      />
      <path
        d="M12 7.5V15.2M12 15.2L8.8 12M12 15.2L15.2 12"
        stroke="currentColor"
        strokeWidth={active ? '2.1' : '1.75'}
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

function MeTabIcon({ active }: { active: boolean }) {
  return (
    <svg width="21" height="21" viewBox="0 0 24 24" fill="none" aria-hidden="true">
      <circle cx="12" cy="8.2" r="3.6" stroke="currentColor" strokeWidth={active ? '2.1' : '1.75'} />
      <path
        d="M5 19.5C5.6 16.2 8.4 14.2 12 14.2C15.6 14.2 18.4 16.2 19 19.5"
        stroke="currentColor"
        strokeWidth={active ? '2.1' : '1.75'}
        strokeLinecap="round"
      />
    </svg>
  );
}

function SkeletonRow() {
  return (
    <div className="no-scrollbar mt-2.5 flex gap-2.5 overflow-x-auto pb-1">
      {Array.from({ length: 6 }).map((_, i) => (
        <div key={i} className="w-[114px] shrink-0">
          <div className="aspect-[2/3] w-full animate-pulse rounded-lg bg-[#1C1E24]" />
          <div className="mt-1.5 h-3 w-3/4 animate-pulse rounded bg-[#1C1E24]" />
        </div>
      ))}
    </div>
  );
}

function SkeletonGrid() {
  return (
    <div className="mt-3 grid grid-cols-3 gap-2.5 sm:grid-cols-4 md:grid-cols-5 lg:grid-cols-6">
      {Array.from({ length: 12 }).map((_, i) => (
        <div key={i}>
          <div className="aspect-[2/3] w-full animate-pulse rounded-lg bg-[#1C1E24]" />
          <div className="mt-1.5 h-3 w-3/4 animate-pulse rounded bg-[#1C1E24]" />
        </div>
      ))}
    </div>
  );
}

function MeRow({
  icon,
  label,
  trailing,
  onClick,
}: {
  icon: React.ReactNode;
  label: string;
  trailing?: React.ReactNode;
  onClick: () => void;
}) {
  return (
    <button onClick={onClick} className="flex h-12 w-full items-center justify-between text-left">
      <span className="flex items-center gap-3 text-sm font-medium text-white">
        <span className="text-white/85">{icon}</span>
        {label}
      </span>
      <span className="flex items-center gap-2">
        {trailing}
        <ChevronRight className="h-4 w-4 text-[#8C909A]" />
      </span>
    </button>
  );
}

function NavButton({
  active,
  label,
  icon,
  badge,
  onClick,
}: {
  active: boolean;
  label: string;
  icon: React.ReactNode;
  badge?: boolean;
  onClick: () => void;
}) {
  return (
    <button
      onClick={onClick}
      className={`flex flex-col items-center justify-center gap-1 transition active:scale-95 ${
        active ? 'text-[#1ED760]' : 'text-[#8E94A0] hover:text-white/85'
      }`}
    >
      <span className="relative">
        {icon}
        {badge && (
          <span className="absolute -top-0.5 -right-1 h-2 w-2 rounded-full bg-[#FF453A] ring-2 ring-[#111216]" />
        )}
      </span>
      <span className={`text-[10.5px] leading-none ${active ? 'font-semibold text-[#1ED760]' : 'font-medium'}`}>
        {label}
      </span>
    </button>
  );
}

function ToastBanner({ message }: { message: string }) {
  return (
    <div className="pointer-events-none fixed inset-x-0 bottom-20 z-50 flex justify-center px-4">
      <div className="rounded-full border border-white/10 bg-[#1F222A]/95 px-4 py-2 text-xs font-semibold text-white shadow-xl backdrop-blur-md">
        {message}
      </div>
    </div>
  );
}
