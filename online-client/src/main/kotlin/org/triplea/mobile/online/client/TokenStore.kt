package org.triplea.mobile.online.client

import org.triplea.mobile.protocol.TokensDto

/** Where tokens are kept; the app stores them in private SharedPreferences. */
interface TokenStore {
    var tokens: TokensDto?

    fun clear()

    /**
     * Changes the stored login in one step (null logs out) and returns what is stored then; nothing happens once logged
     * out. Implementations lock on themselves in the setter and in [clear], so neither can land in between.
     */
    fun update(change: (TokensDto) -> TokensDto?): TokensDto? = synchronized(this) {
        val current = tokens ?: return null
        change(current).also { if (it != current) tokens = it }
    }
}

class MemoryTokenStore : TokenStore {
    @get:Synchronized @set:Synchronized
    override var tokens: TokensDto? = null

    @Synchronized
    override fun clear() {
        tokens = null
    }
}
