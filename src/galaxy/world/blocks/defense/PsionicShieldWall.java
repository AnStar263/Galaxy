package galaxy.world.blocks.defense;

import arc.*;
import arc.graphics.*;
import arc.math.*;
import arc.util.*;
import arc.util.io.*;
import galaxy.content.*;
import galaxy.graphics.*;
import mindustry.gen.*;
import mindustry.ui.*;
import mindustry.world.blocks.defense.*;

/**
 * 灵能盾墙: Projects a hexagonal bullet-absorbing psionic barrier on hit.
 * Can be linked to a PsionicWallUpgrader to upgrade shield level (1-5), max HP, and counter-missiles.
 */
public class PsionicShieldWall extends Wall{
    public static final int maxLevel = 5;

    public PsionicShieldWall(String name){
        super(name);
        update = true;
    }

    @Override
    public void setBars(){
        super.setBars();
        addBar("level", (PsionicShieldWallBuild b) -> new Bar(
            () -> Core.bundle.get("galaxy.psionic.level") + " Lv." + b.level,
            () -> GalaxyFx.psionicBlue,
            () -> (float)b.level / maxLevel
        ));
    }

    public class PsionicShieldWallBuild extends WallBuild{
        public int level = 1;
        public boolean hpUpgraded = false;
        public boolean counterUpgraded = false;
        public boolean linked = false;

        public @Nullable Bullet shieldBullet;
        public float shieldBulletLife = 0f;
        public float counterCooldown = 0f;

        public void applyUpgrades(){
            float targetMax = block.health * (1f + (level - 1) * 0.25f) * (hpUpgraded ? 1.5f : 1f);
            float ratio = maxHealth > 0f ? health / maxHealth : 1f;
            maxHealth = targetMax;
            health = Mathf.clamp(ratio * maxHealth, 1f, maxHealth);
        }

        @Override
        public void updateTile(){
            super.updateTile();
            if(counterCooldown > 0f) counterCooldown -= delta();

            if(shieldBullet != null){
                if(!shieldBullet.isAdded()){
                    shieldBullet = null;
                    shieldBulletLife = 0f;
                }else if(shieldBulletLife > 0f){
                    shieldBullet.time = 0f;
                    shieldBulletLife -= delta();
                }else{
                    shieldBullet = null;
                }
            }
        }

        @Override
        public boolean collision(Bullet bullet){
            boolean hit = super.collision(bullet);
            if(bullet.team != team){
                float scale = 0.85f + level * 0.15f;
                if(shieldBullet == null || !shieldBullet.isAdded()){
                    shieldBullet = GalaxyBullets.psionicShield.create(
                        this, team, bullet.x, bullet.y, bullet.rotation(), -1f, 1f, 1f, scale
                    );
                }else{
                    shieldBullet.set(bullet.x, bullet.y);
                    shieldBullet.data = scale;
                    shieldBullet.time = 0f;
                }
                shieldBulletLife = 90f + level * 45f;

                if(counterUpgraded && counterCooldown <= 0f){
                    GalaxyBullets.counterMissile.create(this, team, bullet.x, bullet.y, Mathf.random(360f));
                    counterCooldown = 25f;
                }
            }
            return hit;
        }

        @Override
        public void write(Writes write){
            super.write(write);
            write.i(level);
            write.bool(hpUpgraded);
            write.bool(counterUpgraded);
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            level = Mathf.clamp(read.i(), 1, maxLevel);
            hpUpgraded = read.bool();
            counterUpgraded = read.bool();
            applyUpgrades();
        }
    }
}
