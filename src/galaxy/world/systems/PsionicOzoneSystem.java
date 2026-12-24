package galaxy.world.systems;

import arc.*;
import arc.math.*;
import arc.math.geom.*;
import arc.util.*;
import galaxy.content.*;
import galaxy.graphics.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.world.*;
import mindustry.world.blocks.liquid.*;
import mindustry.world.meta.*;

/**
 * Hypergolic combustion handler for Psionic Fluid upon contacting Ozone:
 * - On planets whose natural atmosphere contains ozone (e.g. Serpulo), any leaked Psionic Fluid
 *   puddle (uncapped conduits, splashed fluid, etc.) spontaneously ignites, burns down as fuel,
 *   spreads fire to adjacent tiles, and ejects embers.
 * - Any building storing Psionic Fluid destroyed at 0 HP (tanks, containers, conduits, factories)
 *   in an ozone atmosphere immediately triggers an ozone-ignition burst, spreading flames and
 *   fireballs proportional to the leaked fluid volume.
 * - On airless/non-ozone worlds (Taiyin Moon, Erekir, spacecraft space scene), Psionic Fluid
 *   remains completely non-flammable unless brought into direct contact with {@link Liquids#ozone}
 *   (e.g. an uncapped ozone conduit venting onto a psionic puddle, or co-ruptured ozone/psionic tanks).
 */
public final class PsionicOzoneSystem{
    private static boolean registered = false;
    private static float lastIgniteSoundTime = -1000f;
    private static float lastBurstSoundTime = -1000f;

    private PsionicOzoneSystem(){
    }

    public static void init(){
        if(registered) return;
        registered = true;

        Events.on(BlockDestroyEvent.class, PsionicOzoneSystem::onBlockDestroyed);
        Events.on(ResetEvent.class, e -> {
            lastIgniteSoundTime = -1000f;
            lastBurstSoundTime = -1000f;
        });
    }

    private static void onBlockDestroyed(BlockDestroyEvent event){
        if(Vars.state == null || !Vars.state.isGame() || Vars.state.isEditor()) return;
        Tile tile = event.tile;
        if(tile == null || tile.build == null || tile.build.liquids == null) return;

        Building build = tile.build;
        float psionicAmt = build.liquids.get(GalaxyLiquids.psionicFluid);
        float ozoneAmt = build.liquids.get(Liquids.ozone);
        boolean ozoneAtmo = PlanetaryAtmosphereSystem.isCurrentPlanetOzone();

        // Case 1: Container/conduit/tank holding Psionic Fluid ruptured in ozone atmosphere (or co-holding ozone)
        if(psionicAmt > 0.5f && (ozoneAtmo || ozoneAmt > 0.5f)){
            triggerRuptureCombustion(build, tile, psionicAmt, ozoneAtmo);
            return;
        }

        // Case 2: On a non-ozone planet (e.g. Taiyin / Erekir), rupturing an Ozone container next to Psionic puddles
        if(!ozoneAtmo && ozoneAmt > 3f && Vars.world != null){
            int radius = build.block.size + 2;
            boolean ignitedAny = false;
            for(int dy = -radius; dy <= radius; dy++){
                for(int dx = -radius; dx <= radius; dx++){
                    Tile other = Vars.world.tile(tile.x + dx, tile.y + dy);
                    if(other == null) continue;
                    Puddle p = Puddles.get(other);
                    if(p != null && p.liquid == GalaxyLiquids.psionicFluid && p.amount > 0.2f){
                        reactWithOzone(other, p.x, p.y, Math.min(p.amount, ozoneAmt * 0.25f));
                        if(!Vars.net.client()){
                            p.amount = Math.max(0f, p.amount - Math.min(p.amount, 12f));
                        }
                        ignitedAny = true;
                    }
                }
            }
            if(ignitedAny){
                playBurstFeedback(build.x, build.y, Math.min(ozoneAmt, 120f));
            }
        }
    }

    private static void triggerRuptureCombustion(Building build, Tile centerTile, float psionicAmt, boolean ozoneAtmo){
        float scale = Mathf.clamp(0.85f + Mathf.sqrt(psionicAmt) * 0.045f, 1.0f, 2.5f);
        float wx = build.x;
        float wy = build.y;
        int bSize = build.block.size;

        playBurstFeedback(wx, wy, psionicAmt);

        if(Vars.net.client() || !Vars.state.rules.fire) return;

        boolean canVanillaFire = Vars.state.rules.hasEnv(Env.oxygen);
        if(canVanillaFire){
            // Immediately ignite every tile beneath the ruptured building
            centerTile.getLinkedTiles(Fires::create);

            // Ignite nearby tiles around the spill zone
            int extraFires = Mathf.clamp((int)(psionicAmt / 75f), 1, 10);
            float spreadRad = Math.max(1.5f, bSize * 0.65f + 1.2f);
            for(int i = 0; i < extraFires; i++){
                int tx = centerTile.x + Math.round(Mathf.range(spreadRad));
                int ty = centerTile.y + Math.round(Mathf.range(spreadRad));
                Tile other = Vars.world.tile(tx, ty);
                if(other != null && !other.floor().isLiquid && !other.floor().solid){
                    Fires.create(other);
                }
            }

            if(Vars.state.rules.damageExplosions){
                // Staggered fireball scatter matching flammable tank rupture feel (without nuclear blast waves)
                int fireballs = Mathf.clamp((int)(psionicAmt / 45f), 1, 18);
                for(int i = 0; i < fireballs; i++){
                    Time.run(i * 0.5f, () -> {
                        if(Vars.state != null && Vars.state.isGame()){
                            Bullets.fireball.createNet(Team.derelict, wx, wy, Mathf.random(360f), -1f, 1f, 1f);
                        }
                    });
                }
            }else if(ozoneAtmo){
                // Even if damageExplosions is disabled, leave a localized burning spill when fire rules are active
                float spill = Math.min(psionicAmt * 0.25f, 24f);
                Puddles.deposit(centerTile, GalaxyLiquids.psionicFluid, spill);
            }
        }else{
            // Direct ozone-oxidizer burn in non-oxygen environments (e.g. vacuum co-rupture)
            Damage.damageUnits(
                null, wx, wy, 18f * scale, 10f * scale,
                u -> !u.isImmune(StatusEffects.burning),
                u -> u.apply(StatusEffects.burning, 60f * 4f)
            );
        }
    }

    /**
     * Per-tick update invoked by {@link GalaxyLiquids#psionicFluid} for every active floor puddle.
     * Completely inert on non-ozone worlds unless directly contacted by leaking {@link Liquids#ozone}.
     */
    public static void updatePsionicPuddle(Puddle puddle){
        if(puddle == null || puddle.tile == null || puddle.amount <= 0.01f) return;
        if(Vars.state == null || !Vars.state.isGame() || Vars.state.isEditor()) return;

        boolean ozoneAtmo = PlanetaryAtmosphereSystem.isCurrentPlanetOzone();
        boolean directOzone = !ozoneAtmo && hasDirectOzoneContact(puddle.tile);
        if(!ozoneAtmo && !directOzone) return;

        Tile tile = puddle.tile;
        boolean hadFire = Fires.has(tile.x, tile.y);

        // Distinctive cyan-magenta-amber hypergolic flame visual & throttled ignition sound
        if(!Vars.headless){
            if(!hadFire && puddle.amount >= 0.4f){
                GalaxyFx.psionicOzoneIgnite.at(puddle.x, puddle.y);
                playIgniteSound(puddle.x, puddle.y);
            }
            float flameChance = Mathf.clamp(0.18f + puddle.amount * 0.012f, 0.18f, 0.55f);
            if(Mathf.chanceDelta(flameChance)){
                GalaxyFx.psionicOzoneFlame.at(puddle.x + Mathf.range(3.5f), puddle.y + Mathf.range(3.5f));
            }
        }

        if(Vars.net.client()) return;

        // Actively consume the leaked Psionic Fluid as it reacts with ozone
        float burnRate = Math.min(puddle.amount, (0.20f + puddle.amount * 0.010f) * Time.delta);
        puddle.amount -= burnRate;

        if(!Vars.state.rules.fire) return;

        if(Vars.state.rules.hasEnv(Env.oxygen)){
            // Maintain a live vanilla fire entity while fuel puddle persists
            Fires.create(tile);

            // Spread fire to adjacent tiles (can lick back onto uncapped conduits or nearby flammable blocks)
            if(puddle.amount >= 4f){
                float spreadChance = 0.024f * Mathf.clamp(puddle.amount / 25f, 0.35f, 1.8f);
                if(Mathf.chanceDelta(spreadChance)){
                    Point2 dir = Geometry.d4[Mathf.random(3)];
                    Tile other = Vars.world.tile(tile.x + dir.x, tile.y + dir.y);
                    if(other != null){
                        Fires.create(other);
                    }
                }
            }

            // Launch occasional burning embers from larger pools
            if(puddle.amount >= 12f){
                float fbChance = 0.014f * Mathf.clamp(puddle.amount / 40f, 0.4f, 1.5f);
                if(Mathf.chanceDelta(fbChance)){
                    Bullets.fireball.createNet(Team.derelict, puddle.x, puddle.y, Mathf.random(360f), -1f, 1f, 1f);
                }
            }
        }else{
            // Direct ozone oxidizer burn on worlds without atmospheric oxygen
            if(Mathf.chanceDelta(0.03f)){
                if(tile.build != null){
                    tile.build.damage(1.8f);
                }
                Damage.damageUnits(
                    null, puddle.x, puddle.y, Vars.tilesize * 1.25f, 3.5f,
                    u -> !u.isFlying() && !u.isImmune(StatusEffects.burning),
                    u -> u.apply(StatusEffects.burning, 60f * 3f)
                );
            }
        }
    }

    /** Direct liquid-contact reaction when Psionic Fluid meets {@link Liquids#ozone}. */
    public static void reactWithOzone(Tile tile, float x, float y, float amount){
        if(!Vars.headless){
            GalaxyFx.psionicOzoneIgnite.at(x, y);
            playIgniteSound(x, y);
        }
        if(Vars.net.client() || Vars.state == null || !Vars.state.rules.fire) return;

        if(tile != null && Vars.state.rules.hasEnv(Env.oxygen)){
            Fires.create(tile);
            if(amount >= 6f && Mathf.chance(0.45f)){
                Bullets.fireball.createNet(Team.derelict, x, y, Mathf.random(360f), -1f, 1f, 1f);
            }
        }else{
            Damage.damageUnits(
                null, x, y, Vars.tilesize * 1.5f, Math.min(18f, 3f + amount * 0.5f),
                u -> !u.isImmune(StatusEffects.burning),
                u -> u.apply(StatusEffects.burning, 60f * 3f)
            );
        }
    }

    /**
     * Checks whether an uncapped leaking ozone conduit is venting directly onto {@code tile},
     * or a building on {@code tile} contains ozone.
     */
    private static boolean hasDirectOzoneContact(Tile tile){
        if(tile.build != null && tile.build.liquids != null && tile.build.liquids.get(Liquids.ozone) > 0.1f){
            return true;
        }
        if(Vars.world == null) return false;
        for(int i = 0; i < 4; i++){
            Tile nb = Vars.world.tile(tile.x + Geometry.d4x(i), tile.y + Geometry.d4y(i));
            if(nb == null || !(nb.build instanceof Conduit.ConduitBuild cb)) continue;
            if(cb.block instanceof Conduit conduit && conduit.leaks
                && cb.liquids != null && cb.liquids.get(Liquids.ozone) > 0.1f
                && cb.tile.nearby(cb.rotation) == tile){
                return true;
            }
        }
        return false;
    }

    private static void playIgniteSound(float x, float y){
        if(Time.time - lastIgniteSoundTime < 14f) return;
        lastIgniteSoundTime = Time.time;
        Sounds.shootFlame.at(x, y, Mathf.random(0.95f, 1.15f), 0.55f);
    }

    private static void playBurstFeedback(float x, float y, float amount){
        if(Vars.headless) return;
        float scale = Mathf.clamp(0.85f + Mathf.sqrt(amount) * 0.045f, 1.0f, 2.5f);
        GalaxyFx.psionicOzoneBurst.at(x, y, scale);
        if(Time.time - lastBurstSoundTime < 6f) return;
        lastBurstSoundTime = Time.time;
        if(amount >= 15f){
            Sounds.blockExplodeFlammable.at(x, y, Mathf.random(0.92f, 1.08f), 0.85f);
        }else{
            Sounds.shootFlame.at(x, y, Mathf.random(0.95f, 1.12f), 0.65f);
        }
    }
}
