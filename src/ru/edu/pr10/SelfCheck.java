package ru.edu.pr10;

import java.time.Duration;
import java.time.LocalDateTime;

public class SelfCheck {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        LocalDateTime now = LocalDateTime.of(2026, 10, 1, 9, 0);
        BookingRepository repository = new BookingRepository();
        BookingService service = new BookingService(repository);

        Booking first = service.book("B1", "R1", at(10, 0), at(11, 0), now);
        check("created booking id", first.id().equals("B1"));
        check("duration is one hour", first.duration().equals(Duration.ofHours(1)));
        check("booking is saved", repository.findByRoom("R1").size() == 1);

        check("overlap at start", service.overlaps(first, at(10, 30), at(10, 45)));
        check("overlap at end", service.overlaps(first, at(9, 30), at(10, 15)));
        check("inner interval overlaps", service.overlaps(first, at(9, 0), at(12, 0)));
        check("touching ends do not overlap", !service.overlaps(first, at(11, 0), at(11, 30)));
        check("touching start does not overlap", !service.overlaps(first, at(9, 30), at(10, 0)));

        check("gap of 35 minutes is available", service.isAvailable("R1", at(11, 35), at(12, 5)));
        check("gap of 34 minutes is unavailable", !service.isAvailable("R1", at(11, 34), at(12, 4)));
        check("touching booking is unavailable", !service.isAvailable("R1", at(11, 0), at(11, 30)));
        check("another room is available", service.isAvailable("R3", at(10, 30), at(10, 45)));

        check("minimum duration of 15 minutes is allowed", service.isAvailable("R1", at(9, 0), at(9, 15)));
        check("maximum duration of 8 hours is allowed", service.isAvailable("R1", at(12, 0), at(20, 0)));

        Booking shortBooking = service.book("B2", "R4", at(10, 30), at(10, 45), now);
        check("minimum duration is accepted", shortBooking.duration().equals(Duration.ofMinutes(15)));
        expect(IllegalArgumentException.class,
                () -> service.book("B3", "R1", at(10, 0), at(10, 14), now),
                "duration below 15 minutes is rejected");
        expect(IllegalArgumentException.class,
                () -> service.book("B4", "R1", at(12, 0), at(20, 1), now),
                "duration above 8 hours is rejected");
        expect(IllegalArgumentException.class,
                () -> service.book("B5", "R1", at(11, 0), at(11, 0), now),
                "equal start and end is rejected");
        expect(IllegalArgumentException.class,
                () -> service.book("B6", "R1", at(11, 30), at(11, 0), now),
                "end before start is rejected");
        expect(IllegalArgumentException.class,
                () -> service.book("B7", "R1", at(8, 0), at(8, 30), now),
                "booking in the past is rejected");
        expect(IllegalArgumentException.class,
                () -> service.book("B8", "R1", null, at(12, 0), now),
                "null start is rejected");
        expect(IllegalArgumentException.class,
                () -> service.book("B9", "  ", at(12, 0), at(12, 30), now),
                "blank room is rejected");
        expect(IllegalArgumentException.class,
                () -> service.isAvailable("R1", at(12, 0), at(12, 10)),
                "availability validates duration");
        expect(IllegalStateException.class,
                () -> service.book("B10", "R1", at(10, 30), at(11, 30), now),
                "overlap is rejected");

        try {
            service.book("B11", "R1", at(10, 30), at(10, 45), now);
            check("conflict message contains booking id", false);
        } catch (IllegalStateException e) {
            check("conflict message contains booking id", e.getMessage().contains("B1"));
        }

        Booking overnight = service.book("B12", "R2", at(22, 0), nextDay(1, 0), now);
        check("booking crosses midnight", overnight.duration().equals(Duration.ofHours(3)));
        check("midnight overlap is found", service.overlaps(overnight, nextDay(0, 30), nextDay(1, 30)));
        check("midnight touching is not overlap", !service.overlaps(overnight, nextDay(1, 0), nextDay(2, 0)));

        System.out.println(passed + " passed, " + failed + " failed");
        System.out.println(failed == 0 ? "PASS" : "FAIL  complete TODO methods");
        System.exit(failed == 0 ? 0 : 1);
    }

    private static LocalDateTime at(int hour, int minute) {
        return LocalDateTime.of(2026, 10, 1, hour, minute);
    }

    private static LocalDateTime nextDay(int hour, int minute) {
        return LocalDateTime.of(2026, 10, 2, hour, minute);
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL " + name);
        }
    }

    private static void expect(Class<? extends Throwable> type, Runnable action, String name) {
        try {
            action.run();
            check(name, false);
        } catch (Throwable e) {
            check(name, type.isInstance(e));
        }
    }
}
