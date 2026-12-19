import java.awt.Color;
import java.util.Random;

/** Enemy cars only: creation, movement and collision. Uses Car and constants from PastelRacer. */
class EnemyCars {
    static PastelRacer.Car[] create() {
        return new PastelRacer.Car[] {
            new PastelRacer.Car("Mint", new Color(0x7FE0B0), new Color(0xB59CF0), false, false),
            new PastelRacer.Car("Amber", new Color(0xFFB347), new Color(0xD9A5F0), true, false),
            new PastelRacer.Car("Blue", new Color(0x8FA2F2), new Color(0xB8E6E0), false, false)
        };
    }

    /** Puts the three enemies on the starting grid. */
    static void reset(PastelRacer.Car[] e, Random rng) {
        place(e[0], 0, 14, 45.0, 4.0, 37, rng);
        place(e[1], 1, 26, 43.0, 6.0, 53, rng);
        place(e[2], 3, 8, 46.0, 3.5, 29, rng);
    }

    private static void place(PastelRacer.Car c, int lane, double z,double base, double amplitude, double period, Random rng) {
        c.lane = lane;
        c.x = PastelRacer.laneX(lane);
        c.z = z;
        c.speed = 0;
        c.latVel = 0;
        c.finishTime = -1;
        c.baseSpeed = base;
        c.amplitude = amplitude;
        c.frequency = 1.0 / period;
        c.phase = rng.nextDouble() * Math.PI * 2;
        c.laneTimer = 3 + rng.nextDouble() * 4;
    }

    // ---- movement ----
    static void update(PastelRacer.Car e, PastelRacer.Car[] cars, double playerZ,
                       double raceTime, double dt, Random rng) {
        double desired = e.baseSpeed + e.amplitude * Math.sin(2 * Math.PI * e.frequency * raceTime + e.phase);
        desired += clamp((playerZ - e.z) * 0.04, -3, 5);          // rubber band
        desired = Math.min(desired, PastelRacer.ENEMY_TOP_SPEED);

        PastelRacer.Car ahead = carAhead(e, cars, 24);
        if (ahead != null) {                                      // slow down and try to overtake
            desired = Math.min(desired, ahead.speed);
            if (e.laneTimer > 0.7) e.laneTimer = 0;
        }

        e.laneTimer -= dt;
        if (e.laneTimer <= 0) {
            int target = e.lane + (rng.nextBoolean() ? 1 : -1);
            if (target < 0 || target >= PastelRacer.LANES) target = e.lane + (target < 0 ? 1 : -1);
            if (laneIsClear(e, cars, target)) {
                e.lane = target;
                e.laneTimer = 5 + rng.nextDouble() * 4;
            } else {
                e.laneTimer = 0.7;
            }
        }

        e.speed = desired < e.speed ? Math.max(desired, e.speed - 20 * dt)
                                    : Math.min(desired, e.speed + 10 * dt);
        e.z += e.speed * dt;
        e.x += clamp(PastelRacer.laneX(e.lane) - e.x, -2.5 * dt, 2.5 * dt);
    }

    private static PastelRacer.Car carAhead(PastelRacer.Car me, PastelRacer.Car[] cars, double range) {
        PastelRacer.Car best = null;
        for (PastelRacer.Car c : cars) {
            double dz = c.z - me.z;
            if (c != me && dz > 0 && dz < range && Math.abs(c.x - me.x) < PastelRacer.CAR_WIDTH + 0.4
                    && (best == null || dz < best.z - me.z)) {
                best = c;
            }
        }
        return best;
    }

    private static boolean laneIsClear(PastelRacer.Car me, PastelRacer.Car[] cars, int lane) {
        for (PastelRacer.Car c : cars) {
            double dz = c.z - me.z;
            if (c != me && Math.abs(c.x - PastelRacer.laneX(lane)) < PastelRacer.CAR_WIDTH + 0.4
                    && dz > -(PastelRacer.CAR_LENGTH + 8) && dz < PastelRacer.CAR_LENGTH + 12) {
                return false;
            }
        }
        return true;
    }

    // ---- collision ----
    /** Separates overlapping cars. Returns true if the player was hit. */
    static boolean collide(PastelRacer.Car[] cars, double dt) {
        boolean playerHit = false;
        double limit = PastelRacer.ROAD_HALF_WIDTH - PastelRacer.CAR_WIDTH / 2;
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < cars.length; i++) {
                for (int j = i + 1; j < cars.length; j++) {
                    PastelRacer.Car a = cars[i], b = cars[j];
                    double dx = b.x - a.x, dz = b.z - a.z;
                    double penX = PastelRacer.CAR_WIDTH - Math.abs(dx);
                    double penZ = PastelRacer.CAR_LENGTH - Math.abs(dz);
                    if (penX <= 0 || penZ <= 0) continue;
                    if (a.isPlayer || b.isPlayer) playerHit = true;

                    if (penX < penZ) {                            // side contact
                        int dir = dx >= 0 ? 1 : -1;
                        a.x = clamp(a.x - dir * penX / 2, -limit, limit);
                        b.x = clamp(b.x + dir * penX / 2, -limit, limit);
                        if (a.isPlayer) a.latVel = -dir * 2.5;
                        if (b.isPlayer) b.latVel = dir * 2.5;
                        a.speed = Math.max(0, a.speed - 8 * dt);
                        b.speed = Math.max(0, b.speed - 8 * dt);
                        penX = PastelRacer.CAR_WIDTH - Math.abs(b.x - a.x);
                    }
                    if (penX > 0.001) {                           // rear-end contact
                        PastelRacer.Car rear = dz >= 0 ? a : b, front = dz >= 0 ? b : a;
                        rear.z = front.z - PastelRacer.CAR_LENGTH;
                        rear.speed = Math.min(rear.speed, front.speed * 0.9);
                    }
                }
            }
        }
        return playerHit;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}