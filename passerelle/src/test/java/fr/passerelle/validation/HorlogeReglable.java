package fr.passerelle.validation;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** Horloge de test qu'on fait avancer à la main : pas de Thread.sleep dans les tests (publique : servie aussi aux tests des contrôleurs). */
public class HorlogeReglable extends Clock {

    private Instant maintenant = Instant.parse("2026-12-07T10:00:00Z");

    public void avancer(Duration d) {
        maintenant = maintenant.plus(d);
    }

    @Override
    public Instant instant() {
        return maintenant;
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return this;
    }
}
