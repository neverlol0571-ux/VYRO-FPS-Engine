package studio.minereal.vyro;

public record VnaeAiObservation(double frameP95Ms, double heapPercent, int frameSamples,
                                VnaePolicy.Tier pressureTier) {
    public VnaeAiObservation {
        if (!Double.isFinite(frameP95Ms) || frameP95Ms < 0.0) throw new IllegalArgumentException("Invalid frame p95");
        if (!Double.isFinite(heapPercent) || heapPercent < -1.0 || heapPercent > 100.0) throw new IllegalArgumentException("Invalid heap percent");
        if (frameSamples < 0 || frameSamples > 120) throw new IllegalArgumentException("Invalid sample count");
        if (pressureTier == null) throw new IllegalArgumentException("pressureTier is required");
    }
}
