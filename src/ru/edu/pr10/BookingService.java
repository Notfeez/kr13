package ru.edu.pr10;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

public class BookingService {
    private static final Duration MIN_DURATION = Duration.ofMinutes(15);
    private static final Duration MAX_DURATION = Duration.ofHours(8);
    private static final Duration BUFFER = Duration.ofMinutes(35);

    private final BookingRepository repository;

    public BookingService(BookingRepository repository) {
        this.repository = repository;
    }

    public Booking book(String id, String roomId, LocalDateTime start, LocalDateTime end, LocalDateTime now) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id is required");
        }
        if (roomId == null || roomId.isBlank()) {
            throw new IllegalArgumentException("room is required");
        }
        if (now == null) {
            throw new IllegalArgumentException("now is required");
        }
        requireValidInterval(start, end);
        if (start.isBefore(now)) {
            throw new IllegalArgumentException("start is in the past");
        }
        Booking conflict = findConflict(roomId, start, end);
        if (conflict != null) {
            throw new IllegalStateException("conflict with booking " + conflict.id());
        }
        Booking booking = new Booking(id, roomId, start, end);
        repository.save(booking);
        return booking;
    }

    public boolean isAvailable(String roomId, LocalDateTime start, LocalDateTime end) {
        if (roomId == null || roomId.isBlank()) {
            throw new IllegalArgumentException("room is required");
        }
        requireValidInterval(start, end);
        return findConflict(roomId, start, end) == null;
    }

    boolean overlaps(Booking booking, LocalDateTime start, LocalDateTime end) {
        return start.isBefore(booking.end()) && booking.start().isBefore(end);
    }

    private Booking findConflict(String roomId, LocalDateTime start, LocalDateTime end) {
        List<Booking> bookings = repository.findByRoom(roomId);
        for (Booking booking : bookings) {
            if (overlaps(booking, start, end) || gapTooSmall(booking, start, end)) {
                return booking;
            }
        }
        return null;
    }

    private boolean gapTooSmall(Booking booking, LocalDateTime start, LocalDateTime end) {
        if (!end.isAfter(booking.start())) {
            return Duration.between(end, booking.start()).compareTo(BUFFER) < 0;
        }
        if (!booking.end().isAfter(start)) {
            return Duration.between(booking.end(), start).compareTo(BUFFER) < 0;
        }
        return false;
    }

    private void requireValidInterval(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null) {
            throw new IllegalArgumentException("start and end are required");
        }
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("end must be after start");
        }
        Duration duration = Duration.between(start, end);
        if (duration.compareTo(MIN_DURATION) < 0 || duration.compareTo(MAX_DURATION) > 0) {
            throw new IllegalArgumentException("duration must be from 15 minutes to 8 hours");
        }
    }
}
