package dev.clientutilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class CoordinationTest {
    @TempDir Path temporary;
    @Test void normalCatchWaitsForBiteThenForConfirmedRemoval() {
        var c = new FishingCycle();
        assertEquals(FishingCycle.Action.CAST, tick(c, 0, -1, false));
        assertEquals(FishingCycle.Action.WAIT, tick(c, 1, 70, false));
        assertEquals(FishingCycle.Action.WAIT, tick(c, 30, 70, true));
        assertEquals(FishingCycle.Action.WAIT, tick(c, 35, 70, true));
        assertEquals(FishingCycle.Action.REEL, tick(c, 36, 70, true));
        assertEquals(FishingCycle.Action.WAIT, tick(c, 37, 70, true));
        assertEquals(FishingCycle.Action.WAIT, tick(c, 40, -1, false));
        assertEquals(FishingCycle.Action.WAIT, tick(c, 53, -1, false));
        assertEquals(FishingCycle.Action.CAST, tick(c, 54, -1, false));
    }
    @Test void lostBiteDoesNotReelLaterAndHookIdentityResetsDelay() {
        var c = new FishingCycle();
        tick(c, 0, 1, true);
        assertEquals(FishingCycle.Action.WAIT, tick(c, 5, 1, false));
        assertEquals(FishingCycle.Action.WAIT, tick(c, 9, 1, false));
        tick(c, 10, 1, true);
        assertEquals(FishingCycle.Action.WAIT, tick(c, 15, 2, true));
        assertEquals(FishingCycle.Action.REEL, tick(c, 21, 2, true));
    }
    @Test void rejectedCastIsRateLimitedAndNoAutoCastStillReels() {
        var c = new FishingCycle();
        assertEquals(FishingCycle.Action.CAST, tick(c, 0, -1, false));
        for (int i = 1; i < 54; i++) assertEquals(FishingCycle.Action.WAIT, tick(c, i, -1, false));
        assertEquals(FishingCycle.Action.CAST, tick(c, 54, -1, false));
        c.reset(60, 0);
        assertEquals(FishingCycle.Action.WAIT, c.tick(60, -1, false, false, false, false, 6, 14));
        assertEquals(FishingCycle.Action.REEL, c.tick(61, 3, false, false, true, false, 6, 14));
    }
    @Test void failedWaterLandingHasBoundedRecovery() {
        var c = new FishingCycle();
        assertEquals(FishingCycle.Action.WAIT, c.tick(0, 8, false, false, false, true, 6, 14));
        assertEquals(FishingCycle.Action.WAIT, c.tick(199, 8, false, false, false, true, 6, 14));
        assertEquals(FishingCycle.Action.REEL, c.tick(200, 8, false, false, false, true, 6, 14));
    }
    @Test void bobbingAboveWaterDoesNotTriggerTheDryLandingTimeout() {
        var c = new FishingCycle();
        for (int i=0;i<700;i++) assertEquals(FishingCycle.Action.WAIT,
            c.tick(i,8,false,i%3==0,false,true,6,14));
        assertEquals(FishingCycle.Action.WAIT,c.tick(898,8,false,false,false,true,6,14));
        assertEquals(FishingCycle.Action.REEL,c.tick(899,8,false,false,false,true,6,14));
    }
    @Test void borrowedSlotRestoresOnlyWhileStillOwned() {
        var lease = new SlotLease(); lease.begin(2, 5);
        assertEquals(2, lease.release(5)); assertEquals(5, lease.release(5));
        lease.begin(2, 5); assertEquals(7, lease.release(7));
    }
    @Test void manualOverridePreventsLateRestoreEvenAfterReturningToBorrowedSlot() {
        var lease = new SlotLease(); lease.begin(2, 5); lease.abandon();
        assertFalse(lease.owns(5)); assertEquals(5, lease.release(5));
    }
    @Test void preferencesSurviveReloadWithoutPersistingActionState() throws Exception {
        var config = new ClientConfig(); config.hunger = 11; config.players = true;
        config.friends.add("Friend"); Path path = temporary.resolve("settings.json"); config.save(path);
        var loaded = ClientConfig.load(path); assertEquals(11, loaded.hunger);
        assertTrue(loaded.players); assertEquals(config.friends, loaded.friends);
        assertFalse(Files.readString(path).contains("enabled"));
        assertEquals(1, Files.list(temporary).count());
    }
    @Test void invalidSettingsAreBoundedAndMalformedFilePreserved() throws Exception {
        var c = new ClientConfig(); c.hunger = 500; c.range = Double.NaN; c.catchDelay = -5; c.normalize();
        assertEquals(19, c.hunger); assertEquals(3, c.range); assertEquals(1, c.catchDelay);
        Path p = temporary.resolve("broken.json"); Files.writeString(p, "{broken");
        assertThrows(java.io.IOException.class, () -> ClientConfig.load(p)); assertEquals("{broken", Files.readString(p));
    }
    @Test void oldConfigurationDoesNotEnableWallAttacks() throws Exception {
        Path p = temporary.resolve("old.json"); Files.writeString(p, "{\"range\":2.5,\"hunger\":11}");
        var c = ClientConfig.load(p); assertFalse(c.throughWalls); assertEquals(3.5,c.wallsRange);
        assertEquals(2.5,c.range); assertEquals(11,c.hunger);
    }
    @Test void wallPreferenceSurvivesSavingWithoutChangingNormalRange() throws Exception {
        var c = new ClientConfig(); c.throughWalls=true; c.wallsRange=2.5; c.range=3;
        Path p = temporary.resolve("walls.json"); c.save(p); var loaded=ClientConfig.load(p);
        assertTrue(loaded.throughWalls); assertEquals(2.5,loaded.wallsRange); assertEquals(3,loaded.range);
    }
    @Test void wallRangeRejectsNonFiniteAndOutOfBoundsValues() {
        var c = new ClientConfig(); c.wallsRange=Double.NaN; c.normalize(); assertEquals(3.5,c.wallsRange);
        c.wallsRange=100; c.normalize(); assertEquals(4.5,c.wallsRange);
        c.wallsRange=-1; c.normalize(); assertEquals(0,c.wallsRange);
    }
    @Test void freshAndLegacyConfigurationsKeepTheViewFree() throws Exception {
        Path path = temporary.resolve("settings.json");
        assertFalse(ClientConfig.load(path).faceTarget);
        for (boolean oldRotation : new boolean[] {true, false}) {
            Files.writeString(path, "{\"rotate\":" + oldRotation + ",\"range\":2.5}");
            var config = ClientConfig.load(path);
            assertFalse(config.faceTarget);
            assertEquals(2.5, config.range);
        }
    }
    @Test void explicitlyFollowingTargetsSurvivesSaveAndReload() throws Exception {
        Path path = temporary.resolve("settings.json");
        var config = new ClientConfig();
        config.faceTarget = true;
        config.save(path);
        assertTrue(ClientConfig.load(path).faceTarget);
    }
    @Test void highlightRadiusUpgradesBoundsAndPersistsIndependently() throws Exception {
        Path path = temporary.resolve("settings.json");
        Files.writeString(path, "{\"range\":2.5}");
        var config = ClientConfig.load(path);
        assertEquals(32, config.highlightRange);
        config.highlightRange = 71;
        config.save(path);
        assertEquals(71, ClientConfig.load(path).highlightRange);
        assertEquals(2.5, ClientConfig.load(path).range);
        config.highlightRange = 0;
        config.normalize();
        assertEquals(1, config.highlightRange);
        config.highlightRange = Integer.MAX_VALUE;
        config.normalize();
        assertEquals(ClientConfig.MAX_HIGHLIGHT_RANGE, config.highlightRange);
    }
    private FishingCycle.Action tick(FishingCycle cycle, int tick, int hook, boolean bite) {
        return cycle.tick(tick, hook, bite, hook >= 0, false, true, 6, 14);
    }
}
