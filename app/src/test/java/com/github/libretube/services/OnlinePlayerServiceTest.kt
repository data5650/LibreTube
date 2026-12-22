package com.github.libretube.services

import com.github.libretube.api.obj.PipedStream
import com.github.libretube.api.obj.Streams
import org.junit.Assert.assertEquals
import org.junit.Test

class OnlinePlayerServiceTest {
    private fun baseStreams(
        duration: Long = 0,
        livestream: Boolean = false,
        hls: String? = null,
        dash: String? = null,
        videoStreams: List<PipedStream> = emptyList(),
        serverAbrStreamingUrl: String? = null,
        videoPlaybackUstreamerConfig: String? = null,
    ) = Streams(
        title = "Test stream",
        description = "",
        uploader = "Test uploader",
        uploaderUrl = "/channel/test",
        thumbnailUrl = "https://example.com/thumb.jpg",
        category = "News",
        uploaderVerified = false,
        duration = duration,
        hls = hls,
        dash = dash,
        videoStreams = videoStreams,
        livestream = livestream,
        serverAbrStreamingUrl = serverAbrStreamingUrl,
        videoPlaybackUstreamerConfig = videoPlaybackUstreamerConfig,
    )

    @Test
    fun livestreamPrefersHlsWhenDashIsEmptyString() {
        val hlsUrl = "https://manifest.googlevideo.com/api/manifest/hls_variant/test/index.m3u8"
        val streams = baseStreams(
            duration = 0,
            livestream = true,
            hls = hlsUrl,
            dash = "",
            videoStreams = listOf(PipedStream(url = "https://example.com/video.mp4")),
            serverAbrStreamingUrl = "https://example.com/sabr",
            videoPlaybackUstreamerConfig = "config",
        )

        assertEquals(StreamSource.Hls(hlsUrl), selectStreamSource(streams))
    }

    @Test
    fun livestreamWithPositiveDurationStillSkipsSabrAndGeneratedDash() {
        val hlsUrl = "https://manifest.googlevideo.com/api/manifest/hls_variant/test/index.m3u8"
        val streams = baseStreams(
            duration = 3600,
            livestream = true,
            hls = hlsUrl,
            dash = "https://manifest.googlevideo.com/api/manifest/dash/test",
            videoStreams = listOf(PipedStream(url = "https://example.com/video.mp4")),
            serverAbrStreamingUrl = "https://example.com/sabr",
            videoPlaybackUstreamerConfig = "config",
        )

        assertEquals(StreamSource.Hls(hlsUrl), selectStreamSource(streams))
    }

    @Test
    fun livestreamFallsBackToDashManifestWhenHlsIsBlank() {
        val dashUrl = "https://manifest.googlevideo.com/api/manifest/dash/test"
        val streams = baseStreams(
            duration = -1,
            livestream = false,
            hls = "",
            dash = dashUrl,
            videoStreams = listOf(PipedStream(url = "https://example.com/video.mp4")),
        )

        assertEquals(StreamSource.DashManifest(dashUrl), selectStreamSource(streams))
    }

    @Test
    fun livestreamReturnsNoneWhenHlsAndDashAreBlank() {
        val streams = baseStreams(
            duration = 0,
            livestream = true,
            hls = "",
            dash = "   ",
        )

        assertEquals(StreamSource.None, selectStreamSource(streams))
    }

    @Test
    fun vodUsesSabrWhenAvailable() {
        val sabrUrl = "https://example.com/sabr"
        val streams = baseStreams(
            duration = 120,
            hls = "https://example.com/index.m3u8",
            videoStreams = listOf(PipedStream(url = "https://example.com/video.mp4")),
            serverAbrStreamingUrl = sabrUrl,
            videoPlaybackUstreamerConfig = "config",
        )

        assertEquals(StreamSource.Sabr(sabrUrl), selectStreamSource(streams))
    }

    @Test
    fun vodUsesGeneratedDashWhenNonSabrVideoStreamsExist() {
        val streams = baseStreams(
            duration = 120,
            hls = "https://example.com/index.m3u8",
            videoStreams = listOf(PipedStream(url = "https://example.com/video.mp4")),
        )

        assertEquals(StreamSource.GeneratedDash, selectStreamSource(streams))
    }

    @Test
    fun vodFallsBackToHlsWhenOnlySabrPlaceholderUrlsExist() {
        val hlsUrl = "https://example.com/index.m3u8"
        val streams = baseStreams(
            duration = 120,
            hls = hlsUrl,
            videoStreams = listOf(PipedStream(url = "sabr://135")),
        )

        assertEquals(StreamSource.Hls(hlsUrl), selectStreamSource(streams))
    }

    @Test
    fun vodReturnsNoneWhenOnlyBlankManifestsExist() {
        val streams = baseStreams(
            duration = 120,
            hls = "",
            dash = "",
            videoStreams = listOf(PipedStream(url = "sabr://135")),
        )

        assertEquals(StreamSource.None, selectStreamSource(streams))
    }
}
