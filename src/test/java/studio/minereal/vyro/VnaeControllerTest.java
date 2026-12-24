package studio.minereal.vyro;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VnaeControllerTest {
    @Test void verificationWindowUsesSixtyFreshFrameIntervals() {
        VnaeController.setEnabled(true);
        try {
            VnaeController.startVerificationWindow();
            long now = 1_000_000_000L;
            for (int i = 0; i <= 60; i++) {
                VnaeController.recordFrame(now);
                now += 16_000_000L;
            }
            assertEquals(16.0, VnaeController.verificationP95Ms(), 0.001);
        } finally {
            VnaeController.setEnabled(false);
        }
    }

    @Test void cancelledVerificationWindowReturnsToCollectingState() {
        VnaeController.setEnabled(true);
        try {
            VnaeController.startVerificationWindow();
            VnaeController.recordFrame(1_000_000_000L);
            VnaeController.recordFrame(1_016_000_000L);
            VnaeController.cancelVerificationWindow();
            assertTrue(Double.isNaN(VnaeController.verificationP95Ms()));
        } finally {
            VnaeController.setEnabled(false);
        }
    }
}
