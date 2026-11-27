package rlsms.service;

import rlsms.model.MicroCreditScheme;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/** Runs N officer threads competing for a limited number of slots, on a private sandbox service. */
public final class ConcurrencyDemo {
    private ConcurrencyDemo() { }

    public static final class Result {
        public final boolean safe;
        public final int threads, slots, success, rejected, finalSlots;
        Result(boolean safe, int threads, int slots, int success, int rejected, int finalSlots) {
            this.safe = safe; this.threads = threads; this.slots = slots;
            this.success = success; this.rejected = rejected; this.finalSlots = finalSlots;
        }
        @Override public String toString() {
            return (safe ? "SYNCHRONIZED  " : "UNSYNCHRONIZED") + " | " + threads + " threads, " + slots + " slots -> "
                    + success + " allocated, " + rejected + " rejected, final available slots = " + finalSlots
                    + (finalSlots < 0 ? "  (RACE CONDITION: over-allocation!)" : success > slots ? "  (RACE CONDITION!)" : "  (quota respected)");
        }
    }

    public static Result run(int threads, int slots, boolean safe) {
        try {
            AllocationService sandbox = new AllocationService();
            MicroCreditScheme scheme = new MicroCreditScheme("DEMO-1", "Demo Micro-Credit", slots, 50_000);
            sandbox.addScheme(scheme);
            List<String> ids = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                ids.add(sandbox.registerBeneficiary("Officer Case " + (char) ('A' + (i % 26)) + (char) ('A' + (i / 26)),
                        "Demo Village", 30, 40_000, String.valueOf(9_000_000_000L + i)).getId());
            }
            CountDownLatch gate = new CountDownLatch(1);
            AtomicInteger ok = new AtomicInteger(), no = new AtomicInteger();
            List<Thread> ts = new ArrayList<>();
            for (String id : ids) {
                Thread t = new Thread(new OfficerTask(sandbox, id, "DEMO-1", safe, gate, ok, no));
                ts.add(t);
                t.start();
            }
            gate.countDown();
            for (Thread t : ts) t.join();
            return new Result(safe, threads, slots, ok.get(), no.get(), scheme.getAvailableSlots());
        } catch (Exception e) {
            throw new IllegalStateException("Concurrency demo failed: " + e.getMessage(), e);
        }
    }
}
