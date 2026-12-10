package galaxy.world.blocks.defense;

import arc.math.*;
import galaxy.content.*;
import mindustry.gen.*;
import mindustry.world.blocks.defense.*;

/**
 * 闪电反击墙: Launches a homing lightning missile from the hit position when struck by enemy bullets.
 */
public class LightningCounterWall extends Wall{
    public float counterChance = 1f;
    public float counterCooldown = 8f;

    public LightningCounterWall(String name){
        super(name);
        lightningChance = 0.05f;
        lightningDamage = 20f;
        lightningLength = 17;
    }

    public class LightningCounterWallBuild extends WallBuild{
        public float cooldown = 0f;

        @Override
        public void updateTile(){
            super.updateTile();
            if(cooldown > 0f) cooldown -= delta();
        }

        @Override
        public boolean collision(Bullet bullet){
            boolean hit = super.collision(bullet);
            if(bullet.team != team && cooldown <= 0f && Mathf.chance(counterChance)){
                GalaxyBullets.counterMissile.create(this, team, bullet.x, bullet.y, Mathf.random(360f));
                cooldown = counterCooldown;
            }
            return hit;
        }
    }
}
