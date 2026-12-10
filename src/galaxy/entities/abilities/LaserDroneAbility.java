package galaxy.entities.abilities;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.*;
import galaxy.content.*;
import galaxy.graphics.*;
import mindustry.entities.*;
import mindustry.entities.abilities.*;
import mindustry.gen.*;
import mindustry.graphics.*;

/**
 * Sustained close-range laser & heat glow ability for 激光浮游炮 (Laser Drone).
 */
public class LaserDroneAbility extends Ability{
    public float laserRange = 540f;
    public float reloadTime = 60f;
    public float duration = 300f;

    private float reload = 0f;
    private float bulletLife = 0f;
    private float heat = 0f;
    private @Nullable Bullet activeBeam;

    @Override
    public String localized(){
        return Core.bundle.get("unit.galaxy-laser-drone.name");
    }

    @Override
    public void update(Unit unit){
        Teamc target = Units.closestTarget(unit.team, unit.x, unit.y, unit.type.range);

        if(target != null && reload <= reloadTime && bulletLife <= 0f){
            reload += Time.delta;
        }

        if(target != null && reload > reloadTime){
            Sounds.shootMeltdown.at(unit, Mathf.random(0.9f, 1.1f));
            reload = 0f;
            activeBeam = GalaxyBullets.laserDroneBeam.create(unit, unit.team, unit.x, unit.y, unit.rotation);
            bulletLife = duration;
        }

        if(bulletLife > 0f && activeBeam != null && activeBeam.isAdded() && target != null && unit.within(target, laserRange)){
            if(Mathf.chanceDelta(0.4f)){
                GalaxyFx.laserSmokeCoral.at(unit.x, unit.y, unit.rotation);
            }
            Effect.shake(0.6f, 0.6f, unit);
            heat = 1f;
            activeBeam.rotation(unit.rotation);
            activeBeam.set(unit.x, unit.y);
            activeBeam.time = 0f;
            bulletLife -= Time.delta;
        }else{
            heat = Mathf.lerpDelta(heat, 0f, 0.04f);
            if(bulletLife > 0f) bulletLife -= Time.delta;
        }

        if(bulletLife <= 0f){
            activeBeam = null;
        }
    }

    @Override
    public void draw(Unit unit){
        if(heat > 0.01f){
            TextureRegion heatReg = Core.atlas.find("galaxy-laser-drone-heat");
            if(heatReg.found()){
                Draw.z(Layer.flyingUnit + 0.1f);
                Draw.color(GalaxyFx.coral);
                Draw.blend(Blending.additive);
                Draw.alpha(heat);
                Draw.rect(heatReg, unit.x, unit.y, unit.rotation - 90f);
                Draw.blend();
                Draw.reset();
            }
        }
    }
}
