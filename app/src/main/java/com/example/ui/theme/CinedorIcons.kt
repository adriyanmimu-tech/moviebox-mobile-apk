package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Lightweight Material Rounded vector icons bundled directly to keep APK size minimal
 * (~15 MB saved vs material-icons-extended) with crisp consistent geometry.
 */
object CinedorIcons {
    private fun icon(
        name: String,
        pathData: String,
        autoMirror: Boolean = false
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror
    ).apply {
        addPath(
            pathData = addPathNodes(pathData),
            fill = SolidColor(Color.White)
        )
    }.build()

    val AspectRatio: ImageVector by lazy {
        icon(
            "AspectRatio",
            "M19 12h-2v3h-3v2h5v-5zM7 9h3V7H5v5h2V9zm14-6H3c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h18c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm0 16.01H3V4.99h18v14.02z"
        )
    }

    val Bookmark: ImageVector by lazy {
        icon(
            "Bookmark",
            "M17 3H7c-1.1 0-2 .9-2 2v16l7-3 7 3V5c0-1.1-.9-2-2-2z"
        )
    }

    val BookmarkBorder: ImageVector by lazy {
        icon(
            "BookmarkBorder",
            "M17 3H7c-1.1 0-2 .9-2 2v16l7-3 7 3V5c0-1.1-.9-2-2-2zm0 15l-5-2.18L7 18V5h10v13z"
        )
    }

    val GraphicEq: ImageVector by lazy {
        icon(
            "GraphicEq",
            "M7 18h2V6H7v12zm4 4h2V2h-2v20zm-8-8h2v-4H3v4zm12 4h2V6h-2v12zm4-8v4h2v-4h-2z"
        )
    }

    val BookmarkAdd: ImageVector by lazy {
        icon(
            "BookmarkAdd",
            "M21 7h-2v2h-2V7h-2V5h2V3h2v2h2v2zm-2 14l-7-3-7 3V5c0-1.1.9-2 2-2h7c-.63.84-1 1.87-1 3 0 2.76 2.24 5 5 5 .34 0 .68-.03 1-.1V21z"
        )
    }

    val Campaign: ImageVector by lazy {
        icon(
            "Campaign",
            "M18 11v2h4v-2h-4zm-2 6.61c.96.71 2.21 1.65 3.2 2.39.4-.53.8-1.07 1.2-1.6-.99-.74-2.24-1.68-3.2-2.4-.4.54-.8 1.08-1.2 1.61zM20.4 5.6c-.4-.53-.8-1.07-1.2-1.6-.99.74-2.24 1.68-3.2 2.4.4.53.8 1.07 1.2 1.6.96-.72 2.21-1.65 3.2-2.4zM4 9c-1.1 0-2 .9-2 2v2c0 1.1.9 2 2 2h1v4h2v-4h1l5 3V6L8 9H4zm11.5 3c0-1.33-.58-2.53-1.5-3.35v6.69c.92-.81 1.5-2.01 1.5-3.34z"
        )
    }

    val ClosedCaption: ImageVector by lazy {
        icon(
            "ClosedCaption",
            "M19 4H5c-1.11 0-2 .9-2 2v12c0 1.1.89 2 2 2h14c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zm-8 7H9.5v-.5h-2v3h2V13H11v1c0 .55-.45 1-1 1H7c-.55 0-1-.45-1-1v-4c0-.55.45-1 1-1h3c.55 0 1 .45 1 1v1zm7 0h-1.5v-.5h-2v3h2V13H18v1c0 .55-.45 1-1 1h-3c-.55 0-1-.45-1-1v-4c0-.55.45-1 1-1h3c.55 0 1 .45 1 1v1z"
        )
    }

    val CloudDone: ImageVector by lazy {
        icon(
            "CloudDone",
            "M19.35 10.04C18.67 6.59 15.64 4 12 4 9.11 4 6.6 5.64 5.35 8.04 2.34 8.36 0 10.91 0 14c0 3.31 2.69 6 6 6h13c2.76 0 5-2.24 5-5 0-2.64-2.05-4.78-4.65-4.96zM10 17l-3.5-3.5 1.41-1.41L10 14.17 15.18 9l1.41 1.41L10 17z"
        )
    }

    val CloudOff: ImageVector by lazy {
        icon(
            "CloudOff",
            "M19.35 10.04C18.67 6.59 15.64 4 12 4c-1.48 0-2.85.43-4.01 1.17l1.46 1.46C10.21 6.23 11.08 6 12 6c3.04 0 5.5 2.46 5.5 5.5v.5H19c1.66 0 3 1.34 3 3 0 1.13-.64 2.11-1.56 2.62l1.45 1.45C23.16 18.16 24 16.68 24 15c0-2.64-2.05-4.78-4.65-4.96zM3 5.27l2.75 2.74C2.56 8.15 0 10.77 0 14c0 3.31 2.69 6 6 6h11.73l2 2L21 20.73 4.27 4 3 5.27zM7.73 10l8 8H6c-2.21 0-4-1.79-4-4s1.79-4 4-4h1.73z"
        )
    }

    val DeleteOutline: ImageVector by lazy {
        icon(
            "DeleteOutline",
            "M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM8 9h8v10H8V9zm7.5-5l-1-1h-5l-1 1H5v2h14V4z"
        )
    }

    val DeleteSweep: ImageVector by lazy {
        icon(
            "DeleteSweep",
            "M15 16h4v2h-4zm0-8h7v2h-7zm0 4h6v2h-6zM3 18c0 1.1.9 2 2 2h6c1.1 0 2-.9 2-2V8H3v10zM14 5h-3l-1-1H6L5 5H2v2h12z"
        )
    }

    val Download: ImageVector by lazy {
        icon(
            "Download",
            "M19 9h-4V3H9v6H5l7 7 7-7zM5 18v2h14v-2H5z"
        )
    }

    val DownloadDone: ImageVector by lazy {
        icon(
            "DownloadDone",
            "M5 18h14v2H5v-2zm4.6-2.7L5 10.7l2-1.9 2.6 2.6L17 4l2 2-9.4 9.3z"
        )
    }

    val DownloadForOffline: ImageVector by lazy {
        icon(
            "DownloadForOffline",
            "M12 2C6.49 2 2 6.49 2 12s4.49 10 10 10 10-4.49 10-10S17.51 2 12 2zm-1 8V6h2v4h3l-4 4-4-4h3zm6 7H7v-2h10v2z"
        )
    }

    val DownloadForOfflineOutlined: ImageVector by lazy {
        icon(
            "DownloadForOfflineOutlined",
            "M12 2C6.49 2 2 6.49 2 12s4.49 10 10 10 10-4.49 10-10S17.51 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8zm1-10V6h-2v4H8l4 4 4-4h-3zm-6 5h10v2H7v-2z"
        )
    }

    val ErrorOutline: ImageVector by lazy {
        icon(
            "ErrorOutline",
            "M11 15h2v2h-2zm0-8h2v6h-2zm.99-5C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zM12 20c-4.42 0-8-3.58-8-8s3.58-8 8-8 8 3.58 8 8-3.58 8-8 8z"
        )
    }

    val Explore: ImageVector by lazy {
        icon(
            "Explore",
            "M12 10.9c-.61 0-1.1.49-1.1 1.1s.49 1.1 1.1 1.1c.61 0 1.1-.49 1.1-1.1s-.49-1.1-1.1-1.1zM12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm2.19 12.19L6 18l3.81-8.19L18 6l-3.81 8.19z"
        )
    }

    val ExploreOutlined: ImageVector by lazy {
        icon(
            "ExploreOutlined",
            "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8zm-5.5-2.5l7.51-3.49L17.5 6.5 9.99 9.99 6.5 17.5zm5.5-6.6c.61 0 1.1.49 1.1 1.1s-.49 1.1-1.1 1.1-1.1-.49-1.1-1.1.49-1.1 1.1-1.1z"
        )
    }

    val FolderCopy: ImageVector by lazy {
        icon(
            "FolderCopy",
            "M3 6H1v13c0 1.1.9 2 2 2h17v-2H3V6zm18-2h-7l-2-2H7c-1.1 0-1.99.9-1.99 2L5 15c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2z"
        )
    }

    val Forward10: ImageVector by lazy {
        icon(
            "Forward10",
            "M18 13c0 3.31-2.69 6-6 6s-6-2.69-6-6 2.69-6 6-6v4l5-5-5-5v4c-4.42 0-8 3.58-8 8s3.58 8 8 8 8-3.58 8-8h-2zm-7.1 3v-4.27h-.09l-1.77.63v.69l1.01-.31V16h.85zm3.57-3.46c-.2-.28-.48-.44-.83-.44s-.63.16-.83.44c-.2.28-.3.68-.3 1.18v.66c0 .5.1.9.3 1.18.2.28.48.44.83.44s.63-.16.83-.44c.2-.28.3-.68.3-1.18v-.66c0-.5-.1-.9-.3-1.18zm-.57 1.94c0 .31-.04.54-.12.69-.08.15-.2.22-.37.22s-.29-.07-.37-.22c-.08-.15-.12-.38-.12-.69v-.84c0-.31.04-.54.12-.69.08-.15.2-.22.37-.22s.29.07.37.22c.08.15.12.38.12.69v.84z"
        )
    }

    val Fullscreen: ImageVector by lazy {
        icon(
            "Fullscreen",
            "M7 14H5v5h5v-2H7v-3zm-2-4h2V7h3V5H5v5zm12 7h-3v2h5v-5h-2v3zM14 5v2h3v3h2V5h-5z"
        )
    }

    val FullscreenExit: ImageVector by lazy {
        icon(
            "FullscreenExit",
            "M5 16h3v3h2v-5H5v2zm3-8H5v2h5V5H8v3zm6 11h2v-3h3v-2h-5v5zm2-11V5h-2v5h5V8h-3z"
        )
    }

    val HighQuality: ImageVector by lazy {
        icon(
            "HighQuality",
            "M19 4H5c-1.11 0-2 .9-2 2v12c0 1.1.89 2 2 2h14c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zm-8 11H9.5v-2h-2v2H6V9h1.5v2.5h2V9H11v6zm7-1c0 .55-.45 1-1 1h-.75v1.5h-1.5V15H14c-.55 0-1-.45-1-1v-4c0-.55.45-1 1-1h3c.55 0 1 .45 1 1v4zm-3.5-.5h2v-3h-2v3z"
        )
    }

    val History: ImageVector by lazy {
        icon(
            "History",
            "M13 3c-4.97 0-9 4.03-9 9H1l3.89 3.89.07.14L9 12H6c0-3.87 3.13-7 7-7s7 3.13 7 7-3.13 7-7 7c-1.93 0-3.68-.79-4.94-2.06l-1.42 1.42C8.27 19.99 10.51 21 13 21c4.97 0 9-4.03 9-9s-4.03-9-9-9zm-1 5v5l4.28 2.54.72-1.21-3.5-2.08V8H12z"
        )
    }

    val Key: ImageVector by lazy {
        icon(
            "Key",
            "M21 10h-8.35C11.83 7.67 9.61 6 7 6c-3.31 0-6 2.69-6 6s2.69 6 6 6c2.61 0 4.83-1.67 5.65-4H13l2 2 2-2 2 2 4-4.04L21 10zM7 15c-1.65 0-3-1.35-3-3s1.35-3 3-3 3 1.35 3 3-1.35 3-3 3z"
        )
    }

    val Leaderboard: ImageVector by lazy {
        icon(
            "Leaderboard",
            "M7.5 21H2V9h5.5v12zm7.25-18h-5.5v18h5.5V3zM22 11h-5.5v10H22V11z"
        )
    }

    val LiveTv: ImageVector by lazy {
        icon(
            "LiveTv",
            "M21 6h-7.59l3.29-3.29L16 2l-4 4-4-4-.71.71L10.59 6H3c-1.1 0-2 .89-2 2v12c0 1.1.9 2 2 2h18c1.1 0 2-.9 2-2V8c0-1.11-.9-2-2-2zm0 14H3V8h18v12zM9 10v8l7-4z"
        )
    }

    val LocalFireDepartment: ImageVector by lazy {
        icon(
            "LocalFireDepartment",
            "M13.5.67s.74 2.65.74 4.8c0 2.06-1.35 3.73-3.41 3.73-2.07 0-3.63-1.67-3.63-3.73l.03-.36C5.21 7.51 4 10.62 4 14c0 4.42 3.58 8 8 8s8-3.58 8-8C20 8.61 17.41 3.8 13.5.67zM11.71 19c-1.78 0-3.22-1.4-3.22-3.14 0-1.62 1.05-2.76 2.81-3.12 1.77-.36 3.6-1.21 4.62-2.58.39 1.29.59 2.65.59 4.04 0 2.65-2.15 4.8-4.8 4.8z"
        )
    }

    val LockOpen: ImageVector by lazy {
        icon(
            "LockOpen",
            "M12 17c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm6-9h-1V6c0-2.76-2.24-5-5-5S7 3.24 7 6h1.9c0-1.71 1.39-3.1 3.1-3.1 1.71 0 3.1 1.39 3.1 3.1v2H6c-1.1 0-2 .9-2 2v10c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V10c0-1.1-.9-2-2-2zm0 12H6V10h12v10z"
        )
    }

    val Mic: ImageVector by lazy {
        icon(
            "Mic",
            "M12 14c1.66 0 3-1.34 3-3V5c0-1.66-1.34-3-3-3S9 3.34 9 5v6c0 1.66 1.34 3 3 3zm5.91-3c-.49 0-.9.36-.98.85C16.52 14.2 14.47 16 12 16s-4.52-1.8-4.93-4.15c-.08-.49-.49-.85-.98-.85-.61 0-1.09.54-1 1.14.49 3 2.89 5.35 5.91 5.78V20c0 .55.45 1 1 1s1-.45 1-1v-2.08c3.02-.43 5.42-2.78 5.91-5.78.1-.6-.39-1.14-1-1.14z"
        )
    }

    val Movie: ImageVector by lazy {
        icon(
            "Movie",
            "M18 4l2 4h-3l-2-4h-2l2 4h-3l-2-4H8l2 4H7L5 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V4h-4z"
        )
    }

    val NotificationsActive: ImageVector by lazy {
        icon(
            "NotificationsActive",
            "M7.58 4.08L6.15 2.65C3.75 4.48 2.17 7.3 2.03 10.5h2c.15-2.65 1.51-4.97 3.55-6.42zm12.39 6.42h2c-.15-3.2-1.73-6.02-4.12-7.85l-1.42 1.43c2.02 1.45 3.39 3.77 3.54 6.42zM18 11c0-3.07-1.64-5.64-4.5-6.32V4c0-.83-.67-1.5-1.5-1.5s-1.5.67-1.5 1.5v.68C7.63 5.36 6 7.92 6 11v5l-2 2v1h16v-1l-2-2v-5zm-6 11c.14 0 .27-.01.4-.04.65-.14 1.18-.58 1.44-1.18.1-.24.15-.5.15-.78h-4c.01 1.1.9 2 2.01 2z"
        )
    }

    val NotificationsNone: ImageVector by lazy {
        icon(
            "NotificationsNone",
            "M12 22c1.1 0 2-.9 2-2h-4c0 1.1.9 2 2 2zm6-6v-5c0-3.07-1.63-5.64-4.5-6.32V4c0-.83-.67-1.5-1.5-1.5s-1.5.67-1.5 1.5v.68C7.64 5.36 6 7.92 6 11v5l-2 2v1h16v-1l-2-2zm-2 1H8v-6c0-2.48 1.51-4.5 4-4.5s4 2.02 4 4.5v6z"
        )
    }

    val OfflinePin: ImageVector by lazy {
        icon(
            "OfflinePin",
            "M12 2C6.5 2 2 6.5 2 12s4.5 10 10 10 10-4.5 10-10S17.5 2 12 2zm5 16H7v-2h10v2zm-6.7-4L7 10.7l1.4-1.4 1.9 1.9 5.3-5.3L17 7.3 10.3 14z"
        )
    }

    val OpenInNew: ImageVector by lazy {
        icon(
            "OpenInNew",
            "M19 19H5V5h7V3H5c-1.11 0-2 .9-2 2v14c0 1.1.89 2 2 2h14c1.1 0 2-.9 2-2v-7h-2v7zM14 3v2h3.59l-9.83 9.83 1.41 1.41L19 6.41V10h2V3h-7z",
            autoMirror = true
        )
    }

    val Pause: ImageVector by lazy {
        icon(
            "Pause",
            "M8 19c1.1 0 2-.9 2-2V7c0-1.1-.9-2-2-2s-2 .9-2 2v10c0 1.1.9 2 2 2zm6-12v10c0 1.1.9 2 2 2s2-.9 2-2V7c0-1.1-.9-2-2-2s-2 .9-2 2z"
        )
    }

    val PictureInPicture: ImageVector by lazy {
        icon(
            "PictureInPicture",
            "M19 11h-8v6h8v-6zm4 8V4.98C23 3.88 22.1 3 21 3H3c-1.1 0-2 .88-2 1.98V19c0 1.1.9 2 2 2h18c1.1 0 2-.9 2-2zm-2 .02H3V4.97h18v14.05z"
        )
    }

    val PlayCircle: ImageVector by lazy {
        icon(
            "PlayCircle",
            "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-2 14.5v-9l6 4.5-6 4.5z"
        )
    }

    val PlayCircleOutlined: ImageVector by lazy {
        icon(
            "PlayCircleOutlined",
            "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8zm-2.5-3.5l7-4.5-7-4.5v9z"
        )
    }

    val PlaylistAdd: ImageVector by lazy {
        icon(
            "PlaylistAdd",
            "M14 10H3v2h11v-2zm0-4H3v2h11V6zm4 8v-4h-2v4h-4v2h4v4h2v-4h4v-2h-4zM3 16h7v-2H3v2z",
            autoMirror = true
        )
    }

    val Public: ImageVector by lazy {
        icon(
            "Public",
            "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-1 17.93c-3.95-.49-7-3.85-7-7.93 0-.62.08-1.21.21-1.79L9 15v1c0 1.1.9 2 2 2v1.93zm6.9-2.54c-.26-.81-1-1.39-1.9-1.39h-1v-3c0-.55-.45-1-1-1H8v-2h2c.55 0 1-.45 1-1V7h2c1.1 0 2-.9 2-2v-.41c2.93 1.19 5 4.06 5 7.41 0 2.08-.8 3.97-2.1 5.39z"
        )
    }

    val Replay10: ImageVector by lazy {
        icon(
            "Replay10",
            "M12 5V1L7 6l5 5V7c3.31 0 6 2.69 6 6s-2.69 6-6 6-6-2.69-6-6H4c0 4.42 3.58 8 8 8s8-3.58 8-8-3.58-8-8-8zm-1.1 11v-4.27h-.09l-1.77.63v.69l1.01-.31V16h.85zm3.57-3.46c-.2-.28-.48-.44-.83-.44s-.63.16-.83.44c-.2.28-.3.68-.3 1.18v.66c0 .5.1.9.3 1.18.2.28.48.44.83.44s.63-.16.83-.44c.2-.28.3-.68.3-1.18v-.66c0-.5-.1-.9-.3-1.18zm-.57 1.94c0 .31-.04.54-.12.69-.08.15-.2.22-.37.22s-.29-.07-.37-.22c-.08-.15-.12-.38-.12-.69v-.84c0-.31.04-.54.12-.69.08-.15.2-.22.37-.22s.29.07.37.22c.08.15.12.38.12.69v.84z"
        )
    }

    val Shield: ImageVector by lazy {
        icon(
            "Shield",
            "M12 1L3 5v6c0 5.55 3.84 10.74 9 12 5.16-1.26 9-6.45 9-12V5l-9-4z"
        )
    }

    val Speed: ImageVector by lazy {
        icon(
            "Speed",
            "M20.38 8.57l-1.23 1.85a8 8 0 0 1-.22 7.58H5.07A8 8 0 0 1 15.58 6.85l1.85-1.23A10 10 0 0 0 3.35 19a2 2 0 0 0 1.72 1h13.85a2 2 0 0 0 1.74-1 10 10 0 0 0-.27-10.44zm-9.79 6.84a2 2 0 0 0 2.83 0l5.66-8.49-8.49 5.66a2 2 0 0 0 0 2.83z"
        )
    }

    val SystemUpdate: ImageVector by lazy {
        icon(
            "SystemUpdate",
            "M17 1.01L7 1c-1.1 0-2 .9-2 2v18c0 1.1.9 2 2 2h10c1.1 0 2-.9 2-2V3c0-1.1-.9-1.99-2-1.99zM17 19H7V5h10v14zm-1-6h-3V8h-2v5H8l4 4 4-4z"
        )
    }

    val Tune: ImageVector by lazy {
        icon(
            "Tune",
            "M3 17v2h6v-2H3zM3 5v2h10V5H3zm10 16v-2h8v-2h-8v-2h-2v6h2zM7 9v2H3v2h4v2h2V9H7zm14 4v-2H11v2h10zm-6-4h2V7h4V5h-4V3h-2v6z"
        )
    }

    val Visibility: ImageVector by lazy {
        icon(
            "Visibility",
            "M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5c-1.73-4.39-6-7.5-11-7.5zM12 17c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5zm0-8c-1.66 0-3 1.34-3 3s1.34 3 3 3 3-1.34 3-3-1.34-3-3-3z"
        )
    }

    val VisibilityOff: ImageVector by lazy {
        icon(
            "VisibilityOff",
            "M12 7c2.76 0 5 2.24 5 5 0 .65-.13 1.26-.36 1.83l2.92 2.92c1.51-1.26 2.7-2.89 3.43-4.75-1.73-4.39-6-7.5-11-7.5-1.4 0-2.74.25-3.98.7l2.16 2.16C10.74 7.13 11.35 7 12 7zM2 4.27l2.28 2.28.46.46C3.08 8.3 1.78 10.02 1 12c1.73 4.39 6 7.5 11 7.5 1.55 0 3.03-.3 4.38-.84l.42.42L19.73 22 21 20.73 3.27 3 2 4.27zM7.53 9.8l1.55 1.55c-.05.21-.08.43-.08.65 0 1.66 1.34 3 3 3 .22 0 .44-.03.65-.08l1.55 1.55c-.67.33-1.41.53-2.2.53-2.76 0-5-2.24-5-5 0-.79.2-1.53.53-2.2zm4.31-.78l3.15 3.15.02-.16c0-1.66-1.34-3-3-3l-.17.01z"
        )
    }

    val VolumeOff: ImageVector by lazy {
        icon(
            "VolumeOff",
            "M16.5 12c0-1.77-1.02-3.29-2.5-4.03v2.21l2.45 2.45c.03-.2.05-.41.05-.63zm2.5 0c0 .94-.2 1.82-.54 2.64l1.51 1.51C20.63 14.91 21 13.5 21 12c0-4.28-2.99-7.86-7-8.77v2.06c2.89.86 5 3.54 5 6.71zM4.27 3L3 4.27 7.73 9H3v6h4l5 5v-6.73l4.25 4.25c-.67.52-1.42.93-2.25 1.18v2.06c1.38-.31 2.63-.95 3.69-1.81L19.73 21 21 19.73l-9-9L4.27 3zM12 4L9.91 6.09 12 8.18V4z",
            autoMirror = true
        )
    }

    val VolumeUp: ImageVector by lazy {
        icon(
            "VolumeUp",
            "M3 9v6h4l5 5V4L7 9H3zm13.5 3c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02zM14 3.23v2.06c2.89.86 5 3.54 5 6.71s-2.11 5.85-5 6.71v2.06c4.01-.91 7-4.49 7-8.77s-2.99-7.86-7-8.77z",
            autoMirror = true
        )
    }

    val VolumeDown: ImageVector by lazy {
        icon(
            "VolumeDown",
            "M18.5 12c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02zM5 9v6h4l5 5V4L9 9H5z",
            autoMirror = true
        )
    }

    val Layers: ImageVector by lazy {
        icon(
            "Layers",
            "M11.99 18.54l-7.37-5.73L3 14.07l9 7 9-7-1.63-1.27-7.38 5.74zM12 16l7.36-5.73L21 9l-9-7-9 7 1.63 1.27L12 16z"
        )
    }

    val ShareForward: ImageVector by lazy {
        icon(
            "ShareForward",
            "M14 9V5l7 7-7 7v-4.1c-5 0-8.5 1.6-11 5.1 1-5 4-10 11-11z"
        )
    }

    val NewReleases: ImageVector by lazy {
        icon(
            "NewReleases",
            "M23 12l-2.44-2.78.34-3.68-3.61-.82-1.89-3.18L12 3 8.6 1.54 6.71 4.72l-3.61.81.34 3.68L1 12l2.44 2.78-.34 3.69 3.61.82 1.89 3.18L12 21l3.4 1.46 1.89-3.18 3.61-.82-.34-3.68L23 12zm-10 5h-2v-2h2v2zm0-4h-2V7h2v6z"
        )
    }

    val BrightnessHigh: ImageVector by lazy {
        icon(
            "BrightnessHigh",
            "M20 8.69V4h-4.69L12 .69 8.69 4H4v4.69L.69 12 4 15.31V20h4.69L12 23.31 15.31 20H20v-4.69L23.31 12 20 8.69zM12 18c-3.31 0-6-2.69-6-6s2.69-6 6-6 6 2.69 6 6-2.69 6-6 6zm0-10c-2.21 0-4 1.79-4 4s1.79 4 4 4 4-1.79 4-4-1.79-4-4-4z"
        )
    }

    val BrightnessMedium: ImageVector by lazy {
        icon(
            "BrightnessMedium",
            "M20 15.31L23.31 12 20 8.69V4h-4.69L12 .69 8.69 4H4v4.69L.69 12 4 15.31V20h4.69L12 23.31 15.31 20H20v-4.69zM12 18V6c3.31 0 6 2.69 6 6s-2.69 6-6 6z"
        )
    }

    val BrightnessLow: ImageVector by lazy {
        icon(
            "BrightnessLow",
            "M20 15.31L23.31 12 20 8.69V4h-4.69L12 .69 8.69 4H4v4.69L.69 12 4 15.31V20h4.69L12 23.31 15.31 20H20v-4.69zM12 18c-3.31 0-6-2.69-6-6s2.69-6 6-6 6 2.69 6 6-2.69 6-6 6z"
        )
    }

    val Bedtime: ImageVector by lazy {
        icon(
            "Bedtime",
            "M12.34 2.02C6.59 1.82 2 6.42 2 12c0 5.52 4.48 10 10 10 3.71 0 6.93-2.02 8.66-5.02-7.51-.25-12.09-8.43-8.32-14.96z"
        )
    }

    val SkipNext: ImageVector by lazy {
        icon(
            "SkipNext",
            "M6 18l8.5-6L6 6v12zM16 6v12h2V6h-2z",
            autoMirror = true
        )
    }

    val FastForward: ImageVector by lazy {
        icon(
            "FastForward",
            "M4 18l8.5-6L4 6v12zm9-12v12l8.5-6L13 6z",
            autoMirror = true
        )
    }

    val Wifi: ImageVector by lazy {
        icon(
            "Wifi",
            "M1 9l2 2c4.97-4.97 13.03-4.97 18 0l2-2C16.93 2.93 7.08 2.93 1 9zm8 8l3 3 3-3c-1.65-1.66-4.34-1.66-6 0zm-4-4l2 2c2.76-2.76 7.24-2.76 10 0l2-2C15.14 9.14 8.87 9.14 5 13z"
        )
    }

    val Translate: ImageVector by lazy {
        icon(
            "Translate",
            "M12.87 15.07l-2.54-2.51.03-.03c1.74-1.94 2.98-4.17 3.71-6.53H17V4h-7V2H8v2H1v1.99h11.17C11.5 7.92 10.44 9.75 9 11.35 8.07 10.32 7.3 9.19 6.69 8h-2c.73 1.63 1.73 3.17 2.98 4.56l-5.09 5.02L4 19l5-5 3.11 3.11.76-2.04zM18.5 10h-2L12 22h2l1.12-3h4.75L21 22h2l-4.5-12zm-2.62 7l1.62-4.33L19.12 17h-3.24z"
        )
    }

    val HomeBoxFilled: ImageVector by lazy {
        icon(
            "HomeBoxFilled",
            "M10.4 2.9a2.5 2.5 0 0 1 3.2 0l6.6 5.5A2.5 2.5 0 0 1 21 10.3V19a2.5 2.5 0 0 1-2.5 2.5h-13A2.5 2.5 0 0 1 3 19v-8.7a2.5 2.5 0 0 1 .8-1.9l6.6-5.5zM11 13.5v4a1 1 0 1 0 2 0v-4a1 1 0 1 0-2 0z"
        )
    }

    val HomeBoxOutlined: ImageVector by lazy {
        icon(
            "HomeBoxOutlined",
            "M12 4.3L5 10.1V19c0 .3.2.5.5.5h13c.3 0 .5-.2.5-.5v-8.9L12 4.3zm-1.6-1.4a2.5 2.5 0 0 1 3.2 0l6.6 5.5A2.5 2.5 0 0 1 21 10.3V19a2.5 2.5 0 0 1-2.5 2.5h-13A2.5 2.5 0 0 1 3 19v-8.7a2.5 2.5 0 0 1 .8-1.9l6.6-5.5zM11 13.5a1 1 0 1 1 2 0v3.5a1 1 0 1 1-2 0v-3.5z"
        )
    }

    val CrownFilled: ImageVector by lazy {
        icon(
            "CrownFilled",
            "M3.5 7.5l4.2 3.2L12 5l4.3 5.7 4.2-3.2c.7-.5 1.7.1 1.5 1l-1.9 9.2A2.2 2.2 0 0 1 18 19.5H6a2.2 2.2 0 0 1-2.1-1.8L2 8.5c-.2-.9.8-1.5 1.5-1zm5.8 7.5l2.7 1.8 2.7-1.8-2.7-1.8-2.7 1.8z"
        )
    }

    val CrownOutlined: ImageVector by lazy {
        icon(
            "CrownOutlined",
            "M4.6 9.8l1.2 6.8c.1.5.5.9 1.1.9h10.2c.6 0 1-.4 1.1-.9l1.2-6.8-3.4 2.5L12 7.2l-4 5.1-3.4-2.5zM12 4.2l4.1 5.3 3.8-2.8c1-.7 2.4.1 2.1 1.4l-1.6 8.9A3 3 0 0 1 17.5 19.5h-11A3 3 0 0 1 3.6 17L2 8.1c-.3-1.3 1.1-2.1 2.1-1.4l3.8 2.8L12 4.2zm-2.4 10.1l2.4 1.6 2.4-1.6-1.1-1.3-1.3.9-1.3-.9-1.1 1.3z"
        )
    }

    val DownloadSquareFilled: ImageVector by lazy {
        icon(
            "DownloadSquareFilled",
            "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zm6 4v6.2l-2.3-2.3-1.4 1.4 4.7 4.7 4.7-4.7-1.4-1.4L13 13.2V7h-2z"
        )
    }

    val DownloadSquareOutlined: ImageVector by lazy {
        icon(
            "DownloadSquareOutlined",
            "M6 4.8h12c.7 0 1.2.5 1.2 1.2v12c0 .7-.5 1.2-1.2 1.2H6c-.7 0-1.2-.5-1.2-1.2V6c0-.7.5-1.2 1.2-1.2zM6 3A3 3 0 0 0 3 6v12a3 3 0 0 0 3 3h12a3 3 0 0 0 3-3V6a3 3 0 0 0-3-3H6zm5 4v6.2l-2.3-2.3-1.4 1.4 4.7 4.7 4.7-4.7-1.4-1.4L13 13.2V7h-2z"
        )
    }

    val PersonFilled: ImageVector by lazy {
        icon(
            "PersonFilled",
            "M12 4a4.2 4.2 0 1 0 0 8.4A4.2 4.2 0 0 0 12 4zm0 10.4c-4.4 0-8 2.2-8 5 0 .9.7 1.6 1.6 1.6h12.8c.9 0 1.6-.7 1.6-1.6 0-2.8-3.6-5-8-5z"
        )
    }

    val PersonOutlined: ImageVector by lazy {
        icon(
            "PersonOutlined",
            "M12 5.6a2.8 2.8 0 1 1 0 5.6 2.8 2.8 0 0 1 0-5.6zM12 3.8a4.6 4.6 0 1 0 0 9.2 4.6 4.6 0 0 0 0-9.2zm0 11.4c-3.7 0-6.6 1.6-7.2 3.8h14.4c-.6-2.2-3.5-3.8-7.2-3.8zm0-1.8c4.7 0 8.8 2.4 9 6 .1 1-.7 1.8-1.7 1.8H4.7c-1 0-1.8-.8-1.7-1.8.2-3.6 4.3-6 9-6z"
        )
    }

    val HelpOutline: ImageVector by lazy {
        icon(
            "HelpOutline",
            "M11 18h2v-2h-2v2zm1-16C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8zm0-14c-2.21 0-4 1.79-4 4h2c0-1.1.9-2 2-2s2 .9 2 2c0 2-3 1.75-3 5h2c0-2.25 3-2.5 3-5 0-2.21-1.79-4-4-4z"
        )
    }

    val QrCodeScanner: ImageVector by lazy {
        icon(
            "QrCodeScanner",
            "M4 8V5a1 1 0 0 1 1-1h3V2H5a3 3 0 0 0-3 3v3h2zm16 0V5a3 3 0 0 0-3-3h-3v2h3a1 1 0 0 1 1 1v3h2zM4 16v3a1 1 0 0 0 1 1h3v2H5a3 3 0 0 1-3-3v-3h2zm16 0v3a3 3 0 0 1-3 3h-3v-2h3a1 1 0 0 0 1-1v-3h2zM5 11h14v2H5v-2z"
        )
    }

    val SettingsHex: ImageVector by lazy {
        icon(
            "SettingsHex",
            "M12 2.4l7.6 4.4v8.8L12 20l-7.6-4.4V6.8L12 2.4zm0 2.1L6.2 7.8v6.8L12 17.9l5.8-3.3V7.8L12 4.5zm0 3.7a3 3 0 1 1 0 6 3 3 0 0 1 0-6zm0 1.8a1.2 1.2 0 1 0 0 2.4 1.2 1.2 0 0 0 0-2.4z"
        )
    }

    val ChatFeedback: ImageVector by lazy {
        icon(
            "ChatFeedback",
            "M4 4h16a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H8l-4 3V6a2 2 0 0 1 2-2zm0 2v12.2L7.3 17H20V6H4zm7 2h2v5h-2V8zm0 6.5h2V16h-2v-1.5z"
        )
    }

    val TvCast: ImageVector by lazy {
        icon(
            "TvCast",
            "M21 3H3c-1.1 0-2 .9-2 2v3h2V5h18v14h-7v2h7c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zM1 18v3h3c0-1.66-1.34-3-3-3zm0-4v2c2.76 0 5 2.24 5 5h2c0-3.87-3.13-7-7-7zm0-4v2c4.97 0 9 4.03 9 9h2c0-6.08-4.93-11-11-11z"
        )
    }
}

