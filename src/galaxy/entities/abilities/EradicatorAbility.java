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
 * Dual swivel laser turret pods & heat glow ability for 清除者 (Eradicator flagship).
 */
public class EradicatorAbility extends Ability{
    public float laserRange = 640f;
    public float reloadTime = 60f;
    public float duration = 300f;

    private float reload = 0f;
    private float bulletLife = 0f;
    private float bulletRot = 0f;
    private float searchT = 0f;
    private float heat = 0f;
    private @Nullable Bullet beamRight;
    private @Nullable Bullet beamLeft;

    @Override
    public String localized(){
        return Core.bundle.get("unit.galaxy-eradicator.name");
    }

    @Override
    public void update(Unit unit){
        float x = unit.x, y = unit.y, rot = unit.rotation;
        Teamc target = Units.closestTarget(unit.team, x, y, laserRange);

        float wx = x + Angles.trnsx(rot, -40f);
        float wy = y + Angles.trnsy(rot, -40f);
        float xRight = wx + Angles.trnsx(rot - 90f, 65f) + Angles.trnsx(bulletRot, -heat * 5f);
        float yRight = wy + Angles.trnsy(rot - 90f, 65f) + Angles.trnsy(bulletRot, -heat * 5f);
        float xLeft = wx + Angles.trnsx(rot + 90f, 65f) + Angles.trnsx(bulletRot, -heat * 5f);
        float yLeft = wy + Angles.trnsy(rot + 90f, 65f) + Angles.trnsy(bulletRot, -heat * 5f);

        if(target != null){
            searchT = 0f;
            bulletRot = Angles.moveToward(bulletRot, Angles.angle(wx, wy, target.x(), target.y()), 2.2f * Time.delta);
            if(reload <= reloadTime && bulletLife <= 0f){
                reload += Time.delta;
            }
        }else{
            if(searchT >= 15f){
                bulletRot = Angles.moveToward(bulletRot, rot, 2.2f * Time.delta);
            }else{
                searchT += Time.delta;
            }
        }

        if(target != null && reload > reloadTime){
            Sounds.shootMeltdown.at(unit, Mathf.random(0.9f, 1.1f));
            reload = 0f;
            beamRight = GalaxyBullets.eradicatorBeam.create(unit, unit.team, xRight, yRight, bulletRot);
            beamLeft = GalaxyBullets.eradicatorBeam.create(unit, unit.team, xLeft, yLeft, bulletRot);
            bulletLife = duration;
        }

        if(bulletLife > 0f && beamRight != null && beamLeft != null && beamRight.isAdded() && beamLeft.isAdded()){
            if(Mathf.chanceDelta(0.4f)){
                GalaxyFx.laserSmokeCoral.at(xRight, yRight, bulletRot);
                GalaxyFx.laserSmokeCoral.at(xLeft, yLeft, bulletRot);
            }
            Effect.shake(1f, 1f, unit);
            heat = 1f;
            float angR = target != null ? Angles.angle(xRight, yRight, target.x(), target.y()) : bulletRot;
            float angL = target != null ? Angles.angle(xLeft, yLeft, target.x(), target.y()) : bulletRot;
            beamRight.rotation(angR);
            beamRight.set(xRight, yRight);
            beamRight.time = 0f;

            beamLeft.rotation(angL);
            beamLeft.set(xLeft, yLeft);
            beamLeft.time = 0f;

            bulletLife -= Time.delta;
        }else{
            heat = Mathf.lerpDelta(heat, 0f, 0.03f);
            if(bulletLife > 0f) bulletLife -= Time.delta;
        }

        if(bulletLife <= 0f){
            beamRight = null;
            beamLeft = null;
        }
    }

    @Override
    public void draw(Unit unit){
        float x = unit.x, y = unit.y, rot = unit.rotation;
        float wx = x + Angles.trnsx(rot, -40f);
        float wy = y + Angles.trnsy(rot, -40f);
        float xRight = wx + Angles.trnsx(rot - 90f, 65f) + Angles.trnsx(bulletRot, -heat * 5f);
        float yRight = wy + Angles.trnsy(rot - 90f, 65f) + Angles.trnsy(bulletRot, -heat * 5f);
        float xLeft = wx + Angles.trnsx(rot + 90f, 65f) + Angles.trnsx(bulletRot, -heat * 5f);
        float yLeft = wy + Angles.trnsy(rot + 90f, 65f) + Angles.trnsy(bulletRot, -heat * 5f);

        Draw.z(Layer.flyingUnit + 0.1f);
        TextureRegion hullHeat = Core.atlas.find("galaxy-eradicator-heat");
        if(heat > 0.01f && hullHeat.found()){
            Draw.color(GalaxyFx.coral);
            Draw.blend(Blending.additive);
            Draw.alpha(heat);
            Draw.rect(hullHeat, x, y, rot - 90f);
            Draw.blend();
            Draw.reset();
        }

        TextureRegion podReg = Core.atlas.find("galaxy-eradicator-laser");
        TextureRegion podHeat = Core.atlas.find("galaxy-eradicator-laser-heat");
        if(podReg.found()){
            Draw.mixcol(Color.white, unit.hitTime);
            Draw.rect(podReg, xRight, yRight, 48f, 56f, bulletRot - 90f);
            Draw.rect(podReg, xLeft, yLeft, 48f, 56f, bulletRot - 90f);
            Draw.mixcol();
        }
        if(heat > 0.01f && podHeat.found()){
            Draw.color(GalaxyFx.coral);
            Draw.blend(Blending.additive);
            Draw.alpha(heat);
            Draw.rect(podHeat, xRight, yRight, 48f, 56f, bulletRot - 90f);
            Draw.rect(podHeat, xLeft, yLeft, 48f, 56f, bulletRot - 90f);
            Draw.blend();
            Draw.reset();
        }
    }
}
