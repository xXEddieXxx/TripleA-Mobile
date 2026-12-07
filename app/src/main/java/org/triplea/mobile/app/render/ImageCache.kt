package org.triplea.mobile.app.render

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import games.strategy.triplea.ResourceLoader
import java.nio.file.Files
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Decodes map tiles and unit icons from the map folder (with the engine assets as fallback) and
 * keeps them in a memory bounded cache. Missing images are decoded on a background thread; the
 * [version] flow ticks whenever a new image is available so the map can redraw.
 */
class ImageCache(private val loader: ResourceLoader) {
    // a quarter of the heap, so large maps zoomed out do not evict tiles as fast as they load
    private val maxBytes = (Runtime.getRuntime().maxMemory() / 4).coerceIn(64L * 1024 * 1024, 512L * 1024 * 1024).toInt()
    private val cache = object : LruCache<String, Bitmap>(maxBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val missing: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val loading: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val executor = Executors.newFixedThreadPool(2) { runnable ->
        Thread(runnable, "image-loader").apply { isDaemon = true }
    }
    private val notifier = Executors.newSingleThreadScheduledExecutor { runnable ->
        Thread(runnable, "image-notify").apply { isDaemon = true }
    }
    private val dirty = AtomicBoolean(false)

    private val _version = MutableStateFlow(0)
    val version = _version.asStateFlow()

    /** Redraw requests from the decoder threads are coalesced so a burst of tiles gives one redraw. */
    private fun markDirty() {
        if (dirty.compareAndSet(false, true)) {
            notifier.schedule({
                dirty.set(false)
                _version.value = _version.value + 1
            }, 40, TimeUnit.MILLISECONDS)
        }
    }

    private fun cacheKey(key: String, sampleSize: Int) = if (sampleSize <= 1) key else "$key@$sampleSize"

    /**
     * True once decode attempts found none of [candidates]; such tiles are simply not drawn. Kept per path,
     * so a caller with other fallbacks for the same key (a flag's `_large`) still finds its image.
     */
    fun isMissing(key: String, candidates: List<String> = listOf(key)): Boolean = candidates.all { it in missing }

    /**
     * True when the relief tiles are byte-identical copies of the base tiles (argomidweight ships
     * them so): drawn over the owner colours, an opaque copy turns every territory white and adds
     * nothing. Compares a few tiles along the diagonal, once per map; reads files, so ask off the UI thread.
     */
    val reliefCopiesBase: Boolean by lazy {
        val pairs = (0 until 8).mapNotNull { i ->
            val base = loader.optionalResource("baseTiles/${i}_$i.png").orElse(null) ?: return@mapNotNull null
            val relief = loader.optionalResource("reliefTiles/${i}_$i.png").orElse(null) ?: return@mapNotNull null
            base to relief
        }
        pairs.isNotEmpty() && pairs.all { (base, relief) ->
            runCatching { Files.size(base) == Files.size(relief) && Files.readAllBytes(base).contentEquals(Files.readAllBytes(relief)) }
                .getOrDefault(false)
        }
    }

    /**
     * Returns the image if it is already decoded, otherwise starts decoding and returns null.
     * [sampleSize] (1, 2, 4, ...) requests a downscaled decode for zoomed out views; while that
     * is loading, an already decoded version at another sample size is returned instead so
     * zooming never blanks tiles.
     */
    fun get(key: String, candidates: List<String> = listOf(key), sampleSize: Int = 1): Bitmap? =
        getDecoded(key, candidates, sampleSize)?.bitmap

    /** A decoded image and the sample size it was decoded at (its pixels are that many map pixels each). */
    class Decoded(val bitmap: Bitmap, val sampleSize: Int)

    /** Like [get], but also tells at which sample size the returned bitmap was decoded. */
    fun getDecoded(key: String, candidates: List<String> = listOf(key), sampleSize: Int = 1): Decoded? {
        val wanted = cacheKey(key, sampleSize)
        cache.get(wanted)?.let { return Decoded(it, sampleSize) }
        if (isMissing(key, candidates)) return null
        if (loading.add(wanted)) {
            executor.execute {
                try {
                    decode(candidates, sampleSize)?.let {
                        cache.put(wanted, it)
                        markDirty()
                    }
                } finally {
                    loading.remove(wanted)
                }
            }
        }
        for (other in SAMPLE_SIZES) {
            if (other == sampleSize) continue
            cache.get(cacheKey(key, other))?.let { return Decoded(it, other) }
        }
        return null
    }

    /** Decodes synchronously; use for small icons shown in dialogs. */
    fun getNow(key: String, candidates: List<String> = listOf(key)): Bitmap? {
        cache.get(key)?.let { return it }
        if (isMissing(key, candidates)) return null
        return decode(candidates)?.also { cache.put(key, it) }
    }

    /** The full size image if it is already decoded; never starts a decode. */
    fun getCachedOrNull(key: String): Bitmap? = cache.get(key)

    /** Like [getNow], but decodes on [Dispatchers.IO]; null when no candidate exists. */
    suspend fun load(key: String, candidates: List<String> = listOf(key)): Bitmap? =
        getCachedOrNull(key) ?: if (isMissing(key, candidates)) null else withContext(Dispatchers.IO) { getNow(key, candidates) }

    /** The first candidate that decodes; every one tried before it is remembered as missing. */
    private fun decode(candidates: List<String>, sampleSize: Int = 1): Bitmap? {
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize.coerceAtLeast(1) }
        for (candidate in candidates) {
            if (candidate in missing) continue
            val path = loader.optionalResource(candidate).orElse(null)
            val bitmap = path?.let { BitmapFactory.decodeFile(it.toString(), options) }
            if (bitmap != null) return bitmap
            missing.add(candidate)
        }
        return null
    }

    fun close() {
        executor.shutdownNow()
        notifier.shutdownNow()
        cache.evictAll()
    }

    companion object {
        val SAMPLE_SIZES = intArrayOf(1, 2, 4, 8)

        /** The decode sample size that keeps tiles at roughly screen resolution for a map scale. */
        fun sampleSizeFor(scale: Float): Int = when {
            scale <= 0.14f -> 8
            scale <= 0.27f -> 4
            scale <= 0.55f -> 2
            else -> 1
        }
    }
}
