package app.ytaudio

/** Chooses which audio stream to play. Generic so it is testable without NewPipe types. */
object AudioPick {
    /**
     * Prefers original-language tracks (multi-language videos also list dubs), then the highest bitrate,
     * or with [saver] the lowest known bitrate.
     *
     * With [universalOnly], only streams every phone can decode ([universal], i.e. AAC in M4A) are considered,
     * as long as at least one exists. Some phones cannot play WebM/Opus, so this is the compatibility fallback.
     */
    fun <T> choose(
        items: List<T>,
        bitrate: (T) -> Int,
        original: (T) -> Boolean,
        saver: Boolean,
        universal: (T) -> Boolean = { true },
        universalOnly: Boolean = false,
    ): T? {
        var pool = items.filter(original).ifEmpty { items }
        if (universalOnly) pool = pool.filter(universal).ifEmpty { pool }
        return if (saver) pool.filter { bitrate(it) > 0 }.minByOrNull(bitrate) ?: pool.firstOrNull()
        else pool.maxByOrNull(bitrate)
    }
}
