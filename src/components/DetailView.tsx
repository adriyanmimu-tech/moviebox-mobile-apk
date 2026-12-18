import { useEffect, useRef, useState } from 'react';
import {
  Check,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  Film,
  HelpCircle,
  ListPlus,
  Loader2,
  Maximize,
  Pause,
  PictureInPicture2,
  Play,
  Share2,
  Star,
  Tv,
  Video,
  X,
} from 'lucide-react';
import {
  buildStreamProxyUrl,
  DetailResponse,
  fetchMediaDetail,
  fetchMediaStreams,
  MediaItem,
  StreamOption,
} from '../data/api';

interface DetailViewProps {
  item: MediaItem;
  inWatchlist: boolean;
  isDownloaded: boolean;
  onBack: () => void;
  onToggleWatchlist: (item: MediaItem) => void;
  onSaveDownload: (item: MediaItem, quality: string, streamUrl?: string) => void;
  onSelectItem: (item: MediaItem) => void;
  onToast: (message: string) => void;
}

/** Exact MovieBox gold-bag / crown-download emblem matching reference screenshot */
function DownloadCrownBagIcon({ className = 'h-4 w-4' }: { className?: string }) {
  return (
    <svg viewBox="0 0 24 24" fill="currentColor" className={className} aria-hidden="true">
      <path d="M5.2 6.8L8.4 9.5L12 5L15.6 9.5L18.8 6.8C19.5 6.2 20.5 6.8 20.3 7.7L18.9 16.8C18.7 18.1 17.6 19 16.3 19H7.7C6.4 19 5.3 18.1 5.1 16.8L3.7 7.7C3.5 6.8 4.5 6.2 5.2 6.8ZM12 15.6L14.9 12.6H13V10.2H11V12.6H9.1L12 15.6Z" />
    </svg>
  );
}

/** Mini crown corner tag on series episode tiles */
function MiniCrownTag() {
  return (
    <span className="pointer-events-none absolute top-0 right-0 flex h-[14px] w-[18px] items-center justify-center rounded-tr-[8px] rounded-bl-[6px] bg-[#F5DE96] text-[#1A1508]">
      <svg viewBox="0 0 16 16" fill="currentColor" className="h-2.5 w-2.5" aria-hidden="true">
        <path d="M2.2 4.6L5.3 7.2L8 3.6L10.7 7.2L13.8 4.6L12.7 12.2H3.3L2.2 4.6Z" />
      </svg>
    </span>
  );
}

export function DetailView({
  item,
  inWatchlist,
  isDownloaded,
  onBack,
  onToggleWatchlist,
  onSaveDownload,
  onSelectItem,
  onToast,
}: DetailViewProps) {
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const playerBoxRef = useRef<HTMLDivElement | null>(null);
  const lastTapRef = useRef<{ time: number; side: 'left' | 'right' | 'center' }>({
    time: 0,
    side: 'center',
  });

  const isSeries =
    item.subjectType === 2 || item.category === 'TV' || item.category === 'Anime' || item.category === 'ShortTV';

  const [detail, setDetail] = useState<DetailResponse | null>(null);
  const [streams, setStreams] = useState<StreamOption[]>([]);
  const [activeStreamIdx, setActiveStreamIdx] = useState(0);
  const [loadingStream, setLoadingStream] = useState(true);
  const [streamError, setStreamError] = useState('');

  const [selectedSeason, setSelectedSeason] = useState(isSeries ? 1 : 0);
  const [selectedEpisode, setSelectedEpisode] = useState(isSeries ? 1 : 0);

  const [isPlaying, setIsPlaying] = useState(false);
  const [fitCover, setFitCover] = useState(false);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState(0);
  const [showTopOverlay, setShowTopOverlay] = useState(true);
  const [seekBadge, setSeekBadge] = useState<string | null>(null);
  const [activeBottomTab, setActiveBottomTab] = useState<'foryou' | 'comments'>('foryou');
  const [showInfo, setShowInfo] = useState(false);
  const [dubMenuOpen, setDubMenuOpen] = useState(false);
  const [seasonMenuOpen, setSeasonMenuOpen] = useState(false);
  const [allEpisodesOpen, setAllEpisodesOpen] = useState(false);
  const [playingTrailer, setPlayingTrailer] = useState(false);

  // Reset when item changes
  useEffect(() => {
    const nextIsSeries =
      item.subjectType === 2 || item.category === 'TV' || item.category === 'Anime' || item.category === 'ShortTV';
    setDetail(null);
    setStreams([]);
    setActiveStreamIdx(0);
    setSelectedSeason(nextIsSeries ? 1 : 0);
    setSelectedEpisode(nextIsSeries ? 1 : 0);
    setCurrentTime(0);
    setDuration(0);
    setIsPlaying(false);
    setShowInfo(false);
    setDubMenuOpen(false);
    setSeasonMenuOpen(false);
    setAllEpisodesOpen(false);
    setPlayingTrailer(false);
    setStreamError('');

    let cancelled = false;
    fetchMediaDetail(item.id, item.detailPath)
      .then((res) => {
        if (!cancelled) {
          setDetail(res);
          if (res.seasons.length > 0 && !nextIsSeries) {
            setSelectedSeason(res.seasons[0].se);
            setSelectedEpisode(1);
          }
        }
      })
      .catch(() => {
        // non-fatal, base item metadata remains visible
      });

    return () => {
      cancelled = true;
    };
  }, [item.id, item.detailPath, item.subjectType, item.category]);

  // Fetch real playable MP4 streams for current subject + season/episode
  useEffect(() => {
    let cancelled = false;
    setLoadingStream(true);
    setStreamError('');

    async function load() {
      try {
        let res = await fetchMediaStreams(item.id, item.detailPath, selectedSeason, selectedEpisode);
        if (res.streams.length === 0) {
          const altSe = selectedSeason === 0 ? 1 : 0;
          const altEp = selectedEpisode === 0 ? 1 : 0;
          res = await fetchMediaStreams(item.id, item.detailPath, altSe, altEp);
        }
        if (!cancelled) {
          setStreams(res.streams);
          setActiveStreamIdx(0);
          if (res.streams.length === 0) {
            setStreamError('No playable stream available right now.');
          }
        }
      } catch {
        if (!cancelled) {
          setStreamError('Could not load stream. Tap Retry.');
        }
      } finally {
        if (!cancelled) setLoadingStream(false);
      }
    }

    load();
    return () => {
      cancelled = true;
    };
  }, [item.id, item.detailPath, selectedSeason, selectedEpisode]);

  const activeStream = streams[activeStreamIdx] ?? null;
  const effectiveSourceUrl =
    playingTrailer && item.trailerUrl
      ? item.trailerUrl
      : activeStream
        ? activeStream.url
        : !loadingStream && item.trailerUrl
          ? item.trailerUrl
          : '';
  const isShowingTrailer = Boolean(
    effectiveSourceUrl && effectiveSourceUrl === item.trailerUrl && (!activeStream || playingTrailer),
  );
  const proxiedVideoSrc = effectiveSourceUrl ? buildStreamProxyUrl(effectiveSourceUrl) : '';

  const togglePlay = () => {
    const v = videoRef.current;
    if (!v) return;
    if (v.paused) {
      v.play().catch(() => {});
    } else {
      v.pause();
    }
  };

  const seekBy = (deltaSec: number) => {
    const v = videoRef.current;
    if (!v) return;
    v.currentTime = Math.max(0, Math.min(v.duration || 0, v.currentTime + deltaSec));
    setSeekBadge(deltaSec > 0 ? '+10s' : '-10s');
    window.setTimeout(() => setSeekBadge(null), 650);
  };

  const handleVideoTap = (e: React.MouseEvent<HTMLDivElement>) => {
    const rect = e.currentTarget.getBoundingClientRect();
    const x = e.clientX - rect.left;
    const ratio = rect.width > 0 ? x / rect.width : 0.5;
    const side: 'left' | 'right' | 'center' = ratio < 0.32 ? 'left' : ratio > 0.68 ? 'right' : 'center';
    const now = Date.now();
    if (now - lastTapRef.current.time < 280 && lastTapRef.current.side === side && side !== 'center') {
      seekBy(side === 'right' ? 10 : -10);
      lastTapRef.current = { time: 0, side: 'center' };
      return;
    }
    lastTapRef.current = { time: now, side };
    setShowTopOverlay((v) => !v);
  };

  const togglePipOrFit = async () => {
    const v = videoRef.current;
    if (v && document.pictureInPictureEnabled && typeof v.requestPictureInPicture === 'function') {
      try {
        if (document.pictureInPictureElement) {
          await document.exitPictureInPicture();
        } else {
          await v.requestPictureInPicture();
        }
        return;
      } catch {
        // Fallback to fit/cover toggle
      }
    }
    setFitCover((prev) => {
      onToast(prev ? 'Aspect: Fit' : 'Aspect: Fill Screen');
      return !prev;
    });
  };

  const toggleFullscreen = () => {
    const el = playerBoxRef.current;
    if (!el) return;
    if (document.fullscreenElement) {
      document.exitFullscreen().catch(() => {});
    } else {
      el.requestFullscreen?.().catch(() => {
        onToast('Rotate phone for fullscreen');
      });
    }
  };

  const triggerDownload = () => {
    if (!activeStream) {
      onToast('Stream is still loading…');
      return;
    }
    const safeName = `${item.title}${selectedEpisode > 0 ? `-S${selectedSeason}E${selectedEpisode}` : ''}-${activeStream.quality}.mp4`;
    onSaveDownload(item, activeStream.quality, activeStream.url);
    const a = document.createElement('a');
    a.href = buildStreamProxyUrl(activeStream.url, true, safeName);
    a.download = safeName;
    document.body.appendChild(a);
    a.click();
    a.remove();
  };

  const seasons =
    detail?.seasons && detail.seasons.length > 0
      ? detail.seasons
      : isSeries
        ? [{ se: 1, maxEp: item.maxEpisode && item.maxEpisode > 0 ? Math.min(item.maxEpisode, 48) : 12 }]
        : [];

  const activeSeasonInfo = seasons.find((s) => s.se === selectedSeason) ?? seasons[0];
  const episodeNumbers = activeSeasonInfo
    ? Array.from({ length: Math.min(activeSeasonInfo.maxEp, 60) }, (_, i) => i + 1)
    : [];

  const formatTime = (sec: number) => {
    if (!Number.isFinite(sec) || sec <= 0) return '00:00';
    const h = Math.floor(sec / 3600);
    const m = Math.floor((sec % 3600) / 60);
    const s = Math.floor(sec % 60);
    if (h > 0) return `${h}:${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
    return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
  };

  const pct = duration > 0 ? Math.min(100, (currentTime / duration) * 100) : 0;
  const synopsisText =
    detail?.synopsis || item.synopsis || 'Watch in full HD with fast streaming and direct download.';
  const dubDropdownLabel =
    item.languageTag && item.languageTag !== 'HD' && !item.languageTag.toLowerCase().includes('dub')
      ? `${item.languageTag} dub`
      : item.languageTag && item.languageTag !== 'HD'
        ? item.languageTag
        : 'English dub';

  const commentCount = detail?.comments?.length ?? 0;
  const commentCountLabel = commentCount >= 100 ? '99+' : String(commentCount);

  return (
    <div className="min-h-screen bg-[#0E0F12] pb-24 text-white">
      {/* 1. EXACT MOVIEBOX PORTRAIT VIDEO PLAYER */}
      <div className="sticky top-0 z-30 bg-black">
        <div ref={playerBoxRef} className="mx-auto w-full max-w-4xl bg-black">
          {/* 16:9 Video Frame */}
          <div className="relative aspect-video w-full overflow-hidden bg-black" onClick={handleVideoTap}>
            {proxiedVideoSrc ? (
              <video
                ref={videoRef}
                key={proxiedVideoSrc}
                src={proxiedVideoSrc}
                poster={item.backdrop || item.poster}
                playsInline
                autoPlay
                onPlay={() => setIsPlaying(true)}
                onPause={() => setIsPlaying(false)}
                onTimeUpdate={(e) => setCurrentTime(e.currentTarget.currentTime)}
                onLoadedMetadata={(e) => setDuration(e.currentTarget.duration)}
                onError={() => {
                  if (activeStreamIdx + 1 < streams.length) {
                    setActiveStreamIdx((i) => i + 1);
                  } else {
                    setStreamError('Playback interrupted. Try switching quality below.');
                  }
                }}
                className={`h-full w-full bg-black ${fitCover ? 'object-cover' : 'object-contain'}`}
              />
            ) : (
              <img
                src={item.backdrop || item.poster}
                alt={item.title}
                referrerPolicy="no-referrer"
                className="h-full w-full object-cover opacity-65"
              />
            )}

            {/* Subtle top gradient scrim so <, TV, Help stay razor-sharp */}
            {showTopOverlay && (
              <div className="pointer-events-none absolute inset-x-0 top-0 h-20 bg-gradient-to-b from-black/75 via-black/30 to-transparent" />
            )}

            {/* Top Overlay Row: crisp < left | stacked TV + Help right */}
            {showTopOverlay && (
              <div
                onClick={(e) => e.stopPropagation()}
                className="absolute inset-x-0 top-0 z-30 flex items-start justify-between px-3 pt-2.5"
              >
                <button
                  onClick={onBack}
                  className="flex h-10 w-10 items-center justify-center text-white transition active:scale-90"
                  aria-label="Back"
                >
                  <ChevronLeft className="h-7 w-7 stroke-[2.2]" />
                </button>

                <div className="flex items-center gap-4 pr-1">
                  <button
                    onClick={() => onToast('Casting ready for nearby TV devices')}
                    className="flex flex-col items-center gap-0.5 text-white/95 transition active:scale-90"
                    aria-label="Cast to TV"
                  >
                    <Tv className="h-[21px] w-[21px] stroke-[1.9]" />
                    <span className="text-[10.5px] font-medium leading-none text-white/90">TV</span>
                  </button>
                  <button
                    onClick={() =>
                      onToast(
                        activeStream
                          ? `Streaming ${activeStream.quality} (${activeStream.size}) directly`
                          : 'Switch server or quality below if buffering',
                      )
                    }
                    className="flex flex-col items-center gap-0.5 text-white/95 transition active:scale-90"
                    aria-label="Help"
                  >
                    <HelpCircle className="h-[21px] w-[21px] stroke-[1.9]" />
                    <span className="text-[10.5px] font-medium leading-none text-white/90">Help</span>
                  </button>
                </div>
              </div>
            )}

            {/* Double-tap seek indicator */}
            {seekBadge && (
              <div className="pointer-events-none absolute top-1/2 left-1/2 z-30 -translate-x-1/2 -translate-y-1/2 rounded-full bg-black/70 px-4 py-1.5 text-sm font-bold text-white backdrop-blur-sm">
                {seekBadge}
              </div>
            )}

            {/* Subtle Trailer indicator when previewing trailer */}
            {isShowingTrailer && (
              <div className="pointer-events-none absolute bottom-2 left-3 z-20 rounded bg-black/70 px-2 py-0.5 text-[10px] font-semibold text-[#23E088]">
                Trailer preview
              </div>
            )}

            {/* Loading / Retry Overlay */}
            {(loadingStream || (streamError && !isShowingTrailer)) && (
              <div
                onClick={(e) => e.stopPropagation()}
                className="absolute inset-0 z-20 flex flex-col items-center justify-center bg-black/50 px-4 text-center"
              >
                {loadingStream ? (
                  <>
                    <Loader2 className="h-7 w-7 animate-spin text-[#23E088]" />
                    <p className="mt-2 text-xs font-medium text-white/90">Loading...</p>
                  </>
                ) : (
                  <>
                    <p className="text-xs font-medium text-white/90">{streamError}</p>
                    <button
                      onClick={() => {
                        setStreamError('');
                        setLoadingStream(true);
                        fetchMediaStreams(item.id, item.detailPath, selectedSeason, selectedEpisode)
                          .then((r) => {
                            setStreams(r.streams);
                            setActiveStreamIdx(0);
                          })
                          .catch(() => setStreamError('Stream server busy. Please try again.'))
                          .finally(() => setLoadingStream(false));
                      }}
                      className="mt-2.5 rounded-full bg-[#23E088] px-4 py-1.5 text-xs font-bold text-[#0A1410]"
                    >
                      Retry
                    </button>
                  </>
                )}
              </div>
            )}
          </div>

          {/* Dedicated Bottom Control Strip (exact solid black bar: Play | pure white seekbar | 00:33/47:11 | PiP | Fullscreen) */}
          <div className="flex h-11 w-full items-center gap-2.5 bg-black px-3">
            <button
              onClick={togglePlay}
              className="flex h-9 w-8 shrink-0 items-center justify-center text-white transition active:scale-90"
              aria-label={isPlaying ? 'Pause' : 'Play'}
            >
              {isPlaying ? (
                <Pause className="h-[19px] w-[19px] fill-white" />
              ) : (
                <Play className="h-[19px] w-[19px] translate-x-0.5 fill-white" />
              )}
            </button>

            <div className="relative flex flex-1 items-center py-2.5">
              <div className="h-[2.5px] w-full rounded-full bg-white/30">
                <div className="h-full rounded-full bg-white" style={{ width: `${pct}%` }} />
              </div>
              <input
                type="range"
                min={0}
                max={duration || 100}
                step={1}
                value={currentTime}
                onChange={(e) => {
                  const val = Number(e.target.value);
                  if (videoRef.current) videoRef.current.currentTime = val;
                  setCurrentTime(val);
                }}
                aria-label="Seek video"
                className="absolute inset-0 h-full w-full cursor-pointer opacity-0"
              />
              <div
                className="pointer-events-none absolute h-[11px] w-[11px] -translate-x-1/2 rounded-full bg-white shadow"
                style={{ left: `${pct}%` }}
              />
            </div>

            <span className="shrink-0 text-[12.5px] font-medium tabular-nums tracking-tight text-white">
              {formatTime(currentTime)}/{formatTime(duration)}
            </span>

            <button
              onClick={togglePipOrFit}
              className="flex h-9 w-8 shrink-0 items-center justify-center text-white transition active:scale-90"
              aria-label="Picture in Picture"
            >
              <PictureInPicture2 className="h-[19px] w-[19px] stroke-[2]" />
            </button>

            <button
              onClick={toggleFullscreen}
              className="flex h-9 w-8 shrink-0 items-center justify-center text-white transition active:scale-90"
              aria-label="Fullscreen"
            >
              <Maximize className="h-[19px] w-[19px] stroke-[2]" />
            </button>
          </div>
        </div>
      </div>

      {/* 2. MAIN DETAIL CONTENT */}
      <div className="mx-auto max-w-4xl px-3.5 pt-3">
        {/* Title (single-line truncated) + Info > */}
        <div className="flex items-center justify-between gap-2">
          <h1 className="font-display min-w-0 flex-1 truncate text-[19.5px] font-bold leading-snug tracking-tight text-white">
            {item.title}
          </h1>
          <button
            onClick={() => setShowInfo((v) => !v)}
            className="flex shrink-0 items-center gap-0.5 py-1 text-[13px] font-medium text-[#9A9EA8] transition hover:text-white"
          >
            <span>Info</span>
            <ChevronRight className={`h-4 w-4 transition-transform ${showInfo ? 'rotate-90' : ''}`} />
          </button>
        </div>

        {/* Metadata line: TV/Movie icon | Gold Star Rating | Year | Country | Genre | N seasons */}
        <div className="mt-1 flex flex-wrap items-center gap-x-1.5 gap-y-0.5 text-[12.5px] text-[#9A9EA8]">
          <span className="inline-flex items-center text-[#8A8E99]">
            {isSeries ? <Tv className="h-3.5 w-3.5" /> : <Film className="h-3.5 w-3.5" />}
          </span>
          {item.rating && (
            <>
              <span className="text-[#3A3D46]" aria-hidden="true">
                |
              </span>
              <span className="inline-flex items-center gap-1 font-semibold tabular-nums text-[#F4C844]">
                <Star className="h-3.5 w-3.5 fill-[#F4C844] text-[#F4C844]" />
                {item.rating}
              </span>
            </>
          )}
          {item.year && (
            <>
              <span className="text-[#3A3D46]" aria-hidden="true">
                |
              </span>
              <span className="tabular-nums">{item.year}</span>
            </>
          )}
          {item.country && (
            <>
              <span className="text-[#3A3D46]" aria-hidden="true">
                |
              </span>
              <span>{item.country}</span>
            </>
          )}
          {item.genres.length > 0 && (
            <>
              <span className="text-[#3A3D46]" aria-hidden="true">
                |
              </span>
              <span>{item.genres.slice(0, 2).join(', ')}</span>
            </>
          )}
          {seasons.length > 0 && (
            <>
              <span className="text-[#3A3D46]" aria-hidden="true">
                |
              </span>
              <span>
                {seasons.length} {seasons.length === 1 ? 'season' : 'seasons'}
              </span>
            </>
          )}
        </div>

        {showInfo && (
          <div className="mt-2.5 rounded-xl bg-[#181A20] p-3 text-xs leading-relaxed text-[#C6CAD4]">
            {synopsisText}
          </div>
        )}

        {/* 3. FULL-CAPSULE HORIZONTAL ACTION PILLS (+ Add to list | Share | Warm Gold Download | Video) */}
        <div className="no-scrollbar mt-3.5 flex items-center gap-2.5 overflow-x-auto pb-0.5">
          <button
            onClick={() => onToggleWatchlist(item)}
            className={`flex h-[38px] shrink-0 items-center gap-1.5 rounded-full px-4 text-[13px] font-medium whitespace-nowrap transition active:scale-95 ${
              inWatchlist ? 'bg-[#10382B] text-[#23E088]' : 'bg-[#24262B] text-white'
            }`}
          >
            {inWatchlist ? <Check className="h-4 w-4" /> : <ListPlus className="h-4 w-4" />}
            <span>{inWatchlist ? 'In list' : 'Add to list'}</span>
          </button>

          <button
            onClick={() => {
              navigator.clipboard?.writeText(window.location.href).catch(() => {});
              onToast(`Copied share link for "${item.title}"`);
            }}
            className="flex h-[38px] shrink-0 items-center gap-1.5 rounded-full bg-[#24262B] px-4 text-[13px] font-medium text-white whitespace-nowrap transition active:scale-95"
          >
            <Share2 className="h-4 w-4" />
            <span>Share</span>
          </button>

          <button
            onClick={triggerDownload}
            className="flex h-[38px] shrink-0 items-center gap-1.5 rounded-full bg-[#362F22] px-4 text-[13px] font-medium text-[#F4DCA2] whitespace-nowrap transition active:scale-95"
          >
            {isDownloaded ? <Check className="h-4 w-4" /> : <DownloadCrownBagIcon className="h-4 w-4" />}
            <span>{isDownloaded ? 'Saved' : 'Download'}</span>
          </button>

          <button
            onClick={() => {
              if (streams.length > 1) {
                const next = (activeStreamIdx + 1) % streams.length;
                setActiveStreamIdx(next);
                setPlayingTrailer(false);
                onToast(`Switched quality to ${streams[next].quality}`);
              } else if (item.trailerUrl) {
                setPlayingTrailer((v) => {
                  const next = !v;
                  onToast(next ? 'Playing Official Trailer' : 'Back to Full Stream');
                  return next;
                });
              } else {
                onToast('Using fastest HD stream server');
              }
            }}
            className="flex h-[38px] shrink-0 items-center gap-1.5 rounded-full bg-[#24262B] px-4 text-[13px] font-medium text-white whitespace-nowrap transition active:scale-95"
          >
            <Video className="h-4 w-4" />
            <span>{activeStream?.quality ? `Video · ${activeStream.quality}` : 'Video'}</span>
          </button>
        </div>

        {/* 4. RESOURCES SECTION */}
        <div className="mt-5">
          <div className="flex items-center gap-2">
            <h2 className="font-display shrink-0 text-[17.5px] font-bold text-white">Resources</h2>
            <span className="truncate text-[12.5px] text-[#8E929C]">
              Uploaded by {detail?.uploader || 'MovieBox HD'} etc.
            </span>
            <button
              onClick={() => onToast('Streams are sourced live from high-speed MovieBox servers')}
              className="flex h-6 w-6 shrink-0 items-center justify-center text-[#8E929C] hover:text-white"
              aria-label="Resource info"
            >
              <HelpCircle className="h-4 w-4" />
            </button>
          </div>

          {/* Left-aligned Outlined Dropdown Boxes: English dub v  |  Season 01 v */}
          <div className="mt-3 flex flex-wrap items-center gap-2.5">
            {/* Language / Quality Dropdown */}
            <div className="relative">
              <button
                onClick={() => {
                  setDubMenuOpen((v) => !v);
                  setSeasonMenuOpen(false);
                }}
                className="flex h-9 items-center gap-2 rounded-[8px] border border-[#3A3D46] bg-[#16171B] px-3.5 text-[13.5px] font-medium text-white whitespace-nowrap transition active:scale-95"
              >
                <span>{dubDropdownLabel}</span>
                <ChevronDown className="h-4 w-4 text-white/80" />
              </button>

              {dubMenuOpen && streams.length > 0 && (
                <div className="absolute top-10 left-0 z-30 min-w-[170px] rounded-xl border border-white/12 bg-[#1D1F26] p-1.5 shadow-2xl">
                  {streams.map((st, idx) => (
                    <button
                      key={st.url}
                      onClick={() => {
                        setActiveStreamIdx(idx);
                        setDubMenuOpen(false);
                        setPlayingTrailer(false);
                        onToast(`Switched stream to ${st.quality} (${st.size})`);
                      }}
                      className={`flex w-full items-center justify-between rounded-lg px-3 py-2 text-xs ${
                        idx === activeStreamIdx
                          ? 'bg-[#0E4333] font-bold text-[#23E088]'
                          : 'text-white/90 hover:bg-white/5'
                      }`}
                    >
                      <span>{st.quality}</span>
                      <span className="text-[10.5px] opacity-75">{st.size}</span>
                    </button>
                  ))}
                </div>
              )}
            </div>

            {/* Season Dropdown (for Series) */}
            {seasons.length > 0 && (
              <div className="relative">
                <button
                  onClick={() => {
                    setSeasonMenuOpen((v) => !v);
                    setDubMenuOpen(false);
                  }}
                  className="flex h-9 items-center gap-2 rounded-[8px] border border-[#3A3D46] bg-[#16171B] px-3.5 text-[13.5px] font-medium text-white whitespace-nowrap transition active:scale-95"
                >
                  <span>Season {String(selectedSeason).padStart(2, '0')}</span>
                  <ChevronDown className="h-4 w-4 text-white/80" />
                </button>

                {seasonMenuOpen && (
                  <div className="absolute top-10 left-0 z-30 min-w-[145px] rounded-xl border border-white/12 bg-[#1D1F26] p-1.5 shadow-2xl">
                    {seasons.map((s) => (
                      <button
                        key={s.se}
                        onClick={() => {
                          setSelectedSeason(s.se);
                          setSelectedEpisode(1);
                          setSeasonMenuOpen(false);
                        }}
                        className={`flex w-full items-center justify-between rounded-lg px-3 py-2 text-xs ${
                          s.se === selectedSeason
                            ? 'bg-[#0E4333] font-bold text-[#23E088]'
                            : 'text-white/90 hover:bg-white/5'
                        }`}
                      >
                        <span>Season {String(s.se).padStart(2, '0')}</span>
                        <span className="text-[10.5px] opacity-70">{s.maxEp} eps</span>
                      </button>
                    ))}
                  </div>
                )}
              </div>
            )}
          </div>

          {/* Episode Square Tiles Strip: [All] [01 (emerald gradient)] [02] [03👑] [04👑] [05👑]... */}
          {episodeNumbers.length > 0 ? (
            <div className="mt-3.5">
              <div className="no-scrollbar flex items-center gap-2.5 overflow-x-auto pb-1">
                <button
                  onClick={() => setAllEpisodesOpen((v) => !v)}
                  className={`flex h-[52px] w-[56px] shrink-0 items-center justify-center rounded-[8px] text-[14.5px] font-medium transition active:scale-95 ${
                    allEpisodesOpen
                      ? 'bg-gradient-to-br from-[#0E4333] to-[#112A24] font-semibold text-[#23E088]'
                      : 'bg-[#212328] text-white/90 hover:bg-[#2A2D34]'
                  }`}
                >
                  All
                </button>

                {episodeNumbers.map((ep) => {
                  const active = ep === selectedEpisode;
                  return (
                    <button
                      key={ep}
                      onClick={() => {
                        setSelectedEpisode(ep);
                        onToast(`Loading S${String(selectedSeason).padStart(2, '0')} E${String(ep).padStart(2, '0')}…`);
                      }}
                      className={`relative flex h-[52px] w-[56px] shrink-0 items-center justify-center rounded-[8px] text-[15px] tabular-nums transition active:scale-95 ${
                        active
                          ? 'bg-gradient-to-br from-[#0F4938] via-[#0E362B] to-[#112420] font-bold text-[#23E088]'
                          : 'bg-[#212328] font-medium text-white/80 hover:bg-[#2A2D34]'
                      }`}
                    >
                      {!active && ep >= 3 && <MiniCrownTag />}
                      {String(ep).padStart(2, '0')}
                    </button>
                  );
                })}
              </div>

              {/* Expanded All Episodes Grid when user taps "All" */}
              {allEpisodesOpen && (
                <div className="mt-3 rounded-xl border border-white/10 bg-[#17191F] p-3">
                  <div className="mb-2.5 flex items-center justify-between">
                    <span className="text-xs font-semibold text-[#C6CAD4]">
                      Season {String(selectedSeason).padStart(2, '0')} · {episodeNumbers.length} Episodes
                    </span>
                    <button
                      onClick={() => setAllEpisodesOpen(false)}
                      className="flex h-6 w-6 items-center justify-center rounded-full bg-white/10 text-white/80"
                      aria-label="Close episodes"
                    >
                      <X className="h-3.5 w-3.5" />
                    </button>
                  </div>
                  <div className="grid grid-cols-5 gap-2 sm:grid-cols-8">
                    {episodeNumbers.map((ep) => {
                      const active = ep === selectedEpisode;
                      return (
                        <button
                          key={`all_${ep}`}
                          onClick={() => {
                            setSelectedEpisode(ep);
                            setAllEpisodesOpen(false);
                          }}
                          className={`flex h-11 items-center justify-center rounded-lg text-sm tabular-nums transition ${
                            active
                              ? 'bg-gradient-to-br from-[#0F4938] to-[#112420] font-bold text-[#23E088]'
                              : 'bg-[#22242A] font-medium text-white/85 hover:bg-[#2C2F37]'
                          }`}
                        >
                          {String(ep).padStart(2, '0')}
                        </button>
                      );
                    })}
                  </div>
                </div>
              )}
            </div>
          ) : (
            <button
              onClick={() => {
                if (streams.length > 1) {
                  const next = (activeStreamIdx + 1) % streams.length;
                  setActiveStreamIdx(next);
                  onToast(`Playing ${streams[next].quality} (${streams[next].size})`);
                } else {
                  togglePlay();
                }
              }}
              className="mt-3.5 flex w-full items-center justify-between rounded-[8px] border border-[#2C2F37] bg-[#181A20] px-3.5 py-2.5 text-left text-xs font-medium text-white/95 transition hover:bg-[#20232B]"
            >
              <span className="truncate">
                {item.title}
                {activeStream ? ` · ${activeStream.quality} (${activeStream.size})` : ''}
              </span>
              <span className="ml-2 shrink-0 text-[11px] font-semibold text-[#23E088]">HD</span>
            </button>
          )}
        </div>

        {/* 5. UNDERLINE TABS: For you (full white bottom bar) | Comments(99+) */}
        <div className="mt-5 flex items-center gap-6 border-b border-white/[0.08]">
          <button
            onClick={() => setActiveBottomTab('foryou')}
            className={`relative pb-2.5 text-[16.5px] transition ${
              activeBottomTab === 'foryou' ? 'font-bold text-white' : 'font-medium text-[#9A9EA8]'
            }`}
          >
            For you
            {activeBottomTab === 'foryou' && (
              <span className="absolute inset-x-0 bottom-0 h-[3px] rounded-full bg-white" />
            )}
          </button>
          <button
            onClick={() => setActiveBottomTab('comments')}
            className={`relative pb-2.5 text-[16.5px] transition ${
              activeBottomTab === 'comments' ? 'font-bold text-white' : 'font-medium text-[#9A9EA8]'
            }`}
          >
            Comments({commentCountLabel})
            {activeBottomTab === 'comments' && (
              <span className="absolute inset-x-0 bottom-0 h-[3px] rounded-full bg-white" />
            )}
          </button>
        </div>

        {/* 6. 3-COLUMN "FOR YOU" POSTER GRID WITH INTEGRATED DARK FOOTER CAPTION */}
        {activeBottomTab === 'foryou' ? (
          <div className="mt-3.5 grid grid-cols-3 gap-2 sm:grid-cols-4 md:grid-cols-6">
            {(detail?.related ?? []).map((rec) => (
              <button
                key={rec.id}
                onClick={() => onSelectItem(rec)}
                className="group flex flex-col overflow-hidden rounded-[8px] bg-[#1C1E24] text-left transition active:scale-[0.98]"
              >
                <div className="relative aspect-[2/3] w-full overflow-hidden bg-[#15171C]">
                  <img
                    src={rec.poster}
                    alt={rec.title}
                    referrerPolicy="no-referrer"
                    className="h-full w-full object-cover transition duration-300 group-hover:scale-105"
                  />
                  {rec.languageTag && (
                    <span className="absolute top-1.5 right-1.5 rounded bg-black/70 px-1.5 py-0.5 text-[10px] font-medium text-white backdrop-blur-sm">
                      {rec.languageTag}
                    </span>
                  )}
                </div>
                <div className="px-2 py-2">
                  <p className="truncate text-[12px] font-medium text-[#ECEEF4]">{rec.title}</p>
                </div>
              </button>
            ))}
          </div>
        ) : (
          <div className="mt-3.5 space-y-2.5">
            {(detail?.comments ?? []).length > 0 ? (
              detail!.comments.map((c, idx) => (
                <div key={`${c.author}-${idx}`} className="rounded-xl bg-[#1A1C22] p-3">
                  <div className="flex items-center justify-between text-xs">
                    <span className="font-semibold text-white">{c.author}</span>
                    {c.likes > 0 && <span className="tabular-nums text-[#8C909A]">{c.likes} likes</span>}
                  </div>
                  <p className="mt-1 text-xs leading-relaxed text-[#C2C6D0]">{c.text}</p>
                </div>
              ))
            ) : (
              <p className="py-8 text-center text-xs text-[#8C909A]">No comments yet for this title.</p>
            )}
          </div>
        )}
      </div>

      {/* 7. FLOATING BOTTOM-CENTER WARM CREAM-GOLD "Download" CAPSULE CTA */}
      <div className="pointer-events-none fixed inset-x-0 bottom-5 z-40 flex justify-center">
        <button
          onClick={triggerDownload}
          disabled={!activeStream}
          className="pointer-events-auto flex h-[48px] min-w-[176px] items-center justify-center gap-2 rounded-full bg-gradient-to-r from-[#FCEBA9] to-[#F5DE93] px-7 text-[15.5px] font-bold text-[#111216] shadow-[0_8px_28px_rgba(0,0,0,0.65)] transition active:scale-95 disabled:opacity-60"
        >
          {isDownloaded ? (
            <Check className="h-[19px] w-[19px] stroke-[2.5]" />
          ) : (
            <DownloadCrownBagIcon className="h-[20px] w-[20px]" />
          )}
          <span>{loadingStream ? 'Loading…' : isDownloaded ? 'Saved' : 'Download'}</span>
        </button>
      </div>
    </div>
  );
}
