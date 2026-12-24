package galaxy.world.blocks.defense;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.*;
import galaxy.entities.bullet.*;
import galaxy.graphics.*;
import mindustry.*;
import mindustry.entities.bullet.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.world.blocks.defense.turrets.*;
import mindustry.world.meta.*;

/**
 * 4x4 Harmonic (震弧) — Spectre-tier twin-rail psionic turret with optional conductive power:
 * - Fires continuously at full base fire rate even without electricity.
 * - When optionally powered (power coverage >= {@link #minPowerFraction}), charges a MOBA
 *   Statikk-Shiv style conductive counter on each shot and marks every Nth shot as an
 *   overloaded conductive bolt that leaps between enemies, spreads Field Dissonance, and
 *   plays vanilla {@link Sounds#shootArc}.
 * - Renders an additive power-charge glow layer that pulses brighter as the next conductive
 *   discharge approaches, and shuts off cleanly when unpowered.
 */
public class HarmonicTurret extends ItemTurret{
    public static final Stat conductiveChainStat = new Stat("galaxy-conductive-chain", StatCat.function);

    /** Optional power consumption per tick (e.g. 10f = 600/s) while firing/reloading. */
    public float conductivePowerUse = 10f;
    /** Minimum power grid satisfaction ratio required to activate conductive chaining. */
    public float minPowerFraction = 0.5f;

    public Color chargeLowColor = Color.valueOf("7ed4ff");
    public Color chargeReadyColor = Color.valueOf("bf92f9");

    public TextureRegion chargeGlowRegion;

    private final Color tmpChargeColor = new Color();

    public HarmonicTurret(String name){
        super(name);
    }

    @Override
    public void init(){
        if(conductivePowerUse > 0f && consPower == null){
            consumePower(conductivePowerUse).optional(true, false);
        }
        super.init();
    }

    @Override
    public void load(){
        super.load();
        chargeGlowRegion = Core.atlas.find(name + "-charge");
    }

    @Override
    public void setStats(){
        super.setStats();

        stats.add(conductiveChainStat, table -> {
            table.row();
            table.add(Core.bundle.format(
                "galaxy.harmonic.stat.power",
                Strings.autoFixed(conductivePowerUse * 60f, 0)
            )).left().wrap().width(360f).padBottom(4f);
            table.row();

            ammoTypes.each((Item item, BulletType type) -> {
                if(type instanceof ConductivePulseBulletType cb){
                    table.add(Core.bundle.format(
                        "galaxy.harmonic.stat.ammo",
                        item.localizedName,
                        cb.chargeShots,
                        cb.chainJumps,
                        Strings.autoFixed(cb.chainRange / Vars.tilesize, 1),
                        Strings.autoFixed(cb.chainDamage, 0),
                        Math.round(cb.chainDamageFalloff * 100f)
                    )).left().wrap().width(360f).padBottom(2f);
                    table.row();
                }
            });
        });
    }

    @Override
    public void setBars(){
        super.setBars();

        addBar("harmonic-charge", (HarmonicTurretBuild b) -> new Bar(
            () -> {
                if(!b.isConductivePowered()){
                    return Core.bundle.get("galaxy.harmonic.bar.unpowered");
                }
                int req = b.currentChargeShots();
                if(req <= 0){
                    return Core.bundle.get("galaxy.harmonic.bar.idle");
                }
                if(b.conductiveShots >= req - 1){
                    return Core.bundle.get("galaxy.harmonic.bar.ready");
                }
                return Core.bundle.format("galaxy.harmonic.bar.charging", b.conductiveShots, req);
            },
            () -> {
                if(!b.isConductivePowered()) return Color.darkGray;
                return tmpChargeColor.set(chargeLowColor).lerp(chargeReadyColor, b.chargeFraction());
            },
            () -> b.isConductivePowered() ? b.chargeFraction() : 0f
        ));
    }

    public class HarmonicTurretBuild extends ItemTurretBuild{
        public int conductiveShots = 0;
        public float powerGlow = 0f;

        public boolean isConductivePowered(){
            return cheating() || (power != null && power.status >= minPowerFraction);
        }

        public int currentChargeShots(){
            BulletType peek = peekAmmo();
            if(peek instanceof ConductivePulseBulletType cb){
                return cb.chargeShots;
            }
            return 0;
        }

        public float chargeFraction(){
            int req = currentChargeShots();
            if(req <= 0) return isConductivePowered() ? 0.25f : 0f;
            // Show 100% full when the very next shot will trigger conductive chain
            if(req <= 1) return 1f;
            return Mathf.clamp((float)(conductiveShots + 1) / (float)req);
        }

        @Override
        public void updateTile(){
            super.updateTile();
            boolean powered = isConductivePowered();
            powerGlow = Mathf.lerpDelta(powerGlow, powered ? 1f : 0f, 0.08f);
            if(!powered){
                conductiveShots = 0;
            }
        }

        @Override
        protected void handleBullet(@Nullable Bullet bullet, float offsetX, float offsetY, float angleOffset){
            super.handleBullet(bullet, offsetX, offsetY, angleOffset);
            if(bullet == null) return;

            if(bullet.type instanceof ConductivePulseBulletType cb){
                if(isConductivePowered()){
                    conductiveShots++;
                    if(conductiveShots >= cb.chargeShots){
                        conductiveShots = 0;
                        bullet.data = Boolean.TRUE;
                        GalaxyFx.harmonicOverchargeShoot.at(bullet.x, bullet.y, bullet.rotation(), cb.chainColor);
                    }else{
                        bullet.data = Boolean.FALSE;
                    }
                }else{
                    conductiveShots = 0;
                    bullet.data = Boolean.FALSE;
                }
            }
        }

        @Override
        public void draw(){
            super.draw();

            if(powerGlow > 0.01f && chargeGlowRegion.found()){
                float frac = chargeFraction();
                boolean primed = currentChargeShots() > 0 && conductiveShots >= currentChargeShots() - 1;
                float pulse = primed
                    ? (0.78f + 0.22f * Mathf.absin(Time.time, 3.2f, 1f))
                    : (0.35f + 0.45f * frac + 0.12f * Mathf.absin(Time.time, 7f, 1f));
                tmpChargeColor.set(chargeLowColor).lerp(chargeReadyColor, primed ? 0.85f : frac * 0.55f);
                tmpChargeColor.a = Mathf.clamp(powerGlow * pulse);

                Drawf.additive(
                    chargeGlowRegion,
                    tmpChargeColor,
                    x + recoilOffset.x,
                    y + recoilOffset.y,
                    drawrot(),
                    Layer.turretHeat + 0.05f
                );
            }
        }
    }
}
