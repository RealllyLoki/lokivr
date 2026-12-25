package dev.lokivr.backrooms;

import dev.lokivr.config.LokiConfig;
import dev.lokivr.util.Noise;

/**
 * Turns the chaser's state into *feel*: shake, vignette, heartbeat.
 *
 * Every effect is gated by a config flag and scaled by horrorIntensity, so a
 * player who does not want to be scared gets a calm Backrooms with the same
 * gameplay (spec 5: "korku efektleri açılıp kapatılabilmeli").
 */
public final class ChaseDirector {

    private final LokiConfig cfg;
    private double shakeTime;
    private double heartbeatPhase;
    private double vignette;

    public ChaseDirector(LokiConfig cfg) { this.cfg = cfg; }

    public double vignette() { return vignette; }
    public double heartbeatPhase() { return heartbeatPhase; }

    /** @return camera shake offsets (pitch, yaw) in degrees */
    public double[] tick(ChaserEntity chaser, double dt) {
        double intensity = cfg.horrorIntensity * (chaser.state() == ChaserEntity.State.HUNT ? 1.0 : 0.45);
        double targetVignette = cfg.horrorVignette ? intensity * (0.35 + chaser.suspicion() * 0.65) : 0;
        vignette += (targetVignette - vignette) * Math.min(1, dt * 3);

        double pitch = 0, yaw = 0;
        if (cfg.horrorShake && intensity > 0.01) {
            shakeTime += dt;
            double amp = intensity * 1.6;
            pitch = Noise.smooth2(1337L, shakeTime * 9, 0) * amp - amp / 2;
            yaw = Noise.smooth2(7331L, shakeTime * 9, 0) * amp - amp / 2;
        }

        if (cfg.horrorSound) {
            heartbeatPhase += dt * (0.8 + intensity * 1.4);
            if (heartbeatPhase > 1.0) heartbeatPhase -= 1.0;   // MC side plays the sample
        }
        return new double[]{pitch, yaw};
    }

    public void reset() { shakeTime = 0; heartbeatPhase = 0; vignette = 0; }
}
