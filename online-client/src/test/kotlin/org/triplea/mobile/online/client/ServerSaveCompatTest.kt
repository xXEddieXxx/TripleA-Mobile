package org.triplea.mobile.online.client

import games.strategy.engine.framework.SafeObjectInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectOutputStream
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/**
 * The server (a JVM) writes List.of / Set.of / Map.of values as `java.util.CollSer`, a class Android only has from API 30.
 * The save reader must rebuild them without it, or Android 10 cannot load any server save (#40).
 */
class ServerSaveCompatTest {
    @Test
    fun `immutable collections of a JVM save are read without java util CollSer`() {
        val bytes = ByteArrayOutputStream().also { out ->
            ObjectOutputStream(out).use {
                it.writeObject(jdk(List::class.java, "a", "b"))
                it.writeObject(jdk(Set::class.java, 1, 2, 3))
                it.writeObject(jdk(Map::class.java, "k", listOf(1), "j", jdk(List::class.java)))
            }
        }.toByteArray()

        val read = SafeObjectInputStream(ByteArrayInputStream(bytes)).use { input -> List(3) { input.readObject() } }

        assertThat(read[0] as List<*>).containsExactly("a", "b")
        assertThat(read[1] as Set<*>).containsExactlyInAnyOrder(1, 2, 3)
        assertThat((read[2] as Map<*, *>).keys).containsExactlyInAnyOrder("k", "j")
        assertThat((read[2] as Map<*, *>)["j"] as List<*>).isEmpty()
        // the Android-safe rebuild ran: no class of the JVM's own ImmutableCollections came back
        read.forEach { assertThat(it!!.javaClass.name).doesNotStartWith("java.util.ImmutableCollections") }
    }

    /** Java's own List.of / Set.of / Map.of (Kotlin cannot call them on its mapped types), i.e. what the server writes. */
    private fun jdk(type: Class<*>, vararg items: Any): Any = when (type) {
        Map::class.java -> {
            val entries = items.toList().chunked(2).map { (k, v) -> java.util.AbstractMap.SimpleEntry(k, v) }
            val array = java.lang.reflect.Array.newInstance(Map.Entry::class.java, entries.size) as Array<Any?>
            entries.forEachIndexed { i, e -> array[i] = e }
            Map::class.java.getMethod("ofEntries", array.javaClass).invoke(null, array)
        }
        else -> type.getMethod("of", Array<Any>::class.java).invoke(null, items)
    }
}
