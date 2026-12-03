package com.marketmaker.events;
import java.util.*;
/** Bounded immutable event snapshots with strictly increasing sequence numbers. */
public final class EventJournal {
  public record Event(long sequence, long time, String type, String message) {}
  private final int capacity;
  private final Deque<Event> events = new ArrayDeque<>();
  private long sequence;
  public EventJournal(int capacity) {
    if (capacity <= 0)
      throw new IllegalArgumentException("capacity");
    this.capacity = capacity;
  }
  public void append(long time, String type, String message) {
    Objects.requireNonNull(type);
    Objects.requireNonNull(message);
    if (time < 0 || (!events.isEmpty() && events.getLast().time() > time))
      throw new IllegalArgumentException("event time");
    sequence = Math.incrementExact(sequence);
    events.addLast(new Event(sequence, time, type, message));
    while (events.size() > capacity) events.removeFirst();
  }
  public List<Event> snapshot() {
    return List.copyOf(events);
  }
}
