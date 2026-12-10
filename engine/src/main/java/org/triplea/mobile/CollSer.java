package org.triplea.mobile;

import games.strategy.engine.framework.SafeObjectInputStream;
import java.io.IOException;
import java.io.InvalidObjectException;
import java.io.ObjectInputStream;
import java.io.ObjectStreamException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Reads the serial form of {@code java.util.CollSer}, which the JVM writes for {@code List.of},
 * {@code Set.of} and {@code Map.of} values. Android has that class (and those factories) only from
 * API 30, so a save written by the server or a newer phone would not load on Android 10. {@link
 * SafeObjectInputStream} resolves the stream class to this one: Java serialization matches classes
 * by their simple name and serialVersionUID, and the stream layout below is the JDK's. The values
 * come back as unmodifiable collections, as with the JDK.
 */
public final class CollSer implements Serializable {
  private static final long serialVersionUID = 6309168927139932177L;
  private static final int IMM_LIST = 1;
  private static final int IMM_SET = 2;
  private static final int IMM_MAP = 3;
  private static final int IMM_LIST_NULLS = 4;
  /** More elements than any save holds in one collection. */
  private static final int MAX_LENGTH = 1_000_000;

  /** The kind of collection, as written by the JDK (the low byte; the rest is reserved). */
  private final int tag;

  private transient Object[] array;

  private CollSer() {
    tag = 0;
  }

  private void readObject(final ObjectInputStream in) throws IOException, ClassNotFoundException {
    in.defaultReadObject();
    final int length = in.readInt();
    if (length < 0 || length > MAX_LENGTH) {
      throw new InvalidObjectException("invalid length " + length);
    }
    // grows with what is really in the stream: nested collections that only claim a length cost nothing
    final List<Object> read = new ArrayList<>();
    for (int i = 0; i < length; i++) {
      read.add(in.readObject());
    }
    array = read.toArray();
  }

  private Object readResolve() throws ObjectStreamException {
    switch (tag & 0xff) {
      case IMM_LIST:
      case IMM_LIST_NULLS:
        return Collections.unmodifiableList(new ArrayList<>(Arrays.asList(array)));
      case IMM_SET:
        return Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(array)));
      case IMM_MAP:
        final Map<Object, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < array.length; i += 2) {
          map.put(array[i], array[i + 1]);
        }
        return Collections.unmodifiableMap(map);
      default:
        throw new InvalidObjectException(String.format("invalid flags 0x%x", tag));
    }
  }
}
