package rlsms.service;

import rlsms.exception.SchemeNotEligibleException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/** A field officer (worker thread) trying to allocate a scheme slot to one beneficiary. */
public class OfficerTask implements Runnable {
    private final AllocationService service;
    private final String beneficiaryId;
    private final String schemeId;
    private final boolean safe;
    private final CountDownLatch startGate;
    private final AtomicInteger success;
    private final AtomicInteger rejected;

    public OfficerTask(AllocationService service, String beneficiaryId, String schemeId, boolean safe,
                       CountDownLatch startGate, AtomicInteger success, AtomicInteger rejected) {
        this.service = service;
        this.beneficiaryId = beneficiaryId;
        this.schemeId = schemeId;
        this.safe = safe;
        this.startGate = startGate;
        this.success = success;
        this.rejected = rejected;
    }

    @Override public void run() {
        try {
            startGate.await();  // all officers start at the same instant -> maximum contention
            if (safe) service.allocateScheme(beneficiaryId, schemeId);
            else service.allocateSchemeUnsafe(beneficiaryId, schemeId);
            success.incrementAndGet();
        } catch (SchemeNotEligibleException e) {
            rejected.incrementAndGet();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
