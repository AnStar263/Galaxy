package galaxy.content;

import galaxy.entities.abilities.*;
import galaxy.graphics.*;
import mindustry.content.*;
import mindustry.entities.pattern.*;
import mindustry.gen.*;
import mindustry.type.*;

public class GalaxyUnits{
    public static UnitType
        heavySteelMech,
        taianerMech,
        praskoAirship,
        laserDrone,
        striker,
        artilleryAirship,
        spreader,
        eradicator,
        psionicDagger,
        psionicFortress,
        psionicReign,
        magnetoHowl;

    public static void load(){
        // 1. 重钢机甲 (Core unit for 重钢核心)
        heavySteelMech = new UnitType("heavy-steel-mech"){{
            constructor = UnitEntity::create;
            flying = true;
            health = 1000f;
            armor = 6f;
            speed = 2.6f;
            drag = 0.06f;
            accel = 0.1f;
            hitSize = 18f;
            buildSpeed = 2.8f;
            mineSpeed = 8f;
            mineTier = 5;
            itemCapacity = 80;
            engineOffset = 15.325f;
            engineSize = 3.2625f;
            engineColor = GalaxyFx.goldLight;
            coreUnitDock = true;
            weapons.add(new Weapon(){{
                x = 7.25f;
                y = 7.5f;
                mirror = true;
                alternate = true;
                reload = 90f;
                recoil = 1.5f;
                inaccuracy = 1.75f;
                shootSound = Sounds.shootLancer;
                ejectEffect = GalaxyFx.heavyMechEject;
                bullet = GalaxyBullets.heavySteelMechBullet;
            }});
        }};

        // 2. 泰安尔机甲 (Strategic combat mech)
        taianerMech = new UnitType("taianer-mech"){{
            constructor = UnitEntity::create;
            flying = true;
            health = 720f;
            armor = 4f;
            speed = 3.2f;
            drag = 0.05f;
            accel = 0.1f;
            hitSize = 16f;
            buildSpeed = 2.7f;
            mineSpeed = 6f;
            mineTier = 5;
            itemCapacity = 80;
            engineOffset = 15.325f;
            engineSize = 2.5f;
            engineColor = GalaxyFx.goldLight;
            weapons.add(new Weapon(){{
                x = 7.25f;
                y = -6f;
                mirror = true;
                alternate = false;
                reload = 30f;
                recoil = 1.5f;
                inaccuracy = 1f;
                shootSound = Sounds.shootLancer;
                ejectEffect = GalaxyFx.taianerEject;
                bullet = GalaxyBullets.taianerMechBullet;
            }});
        }};

        // 3. 普拉斯科飞艇 (Engineering laser airship)
        praskoAirship = new UnitType("prasko-airship"){{
            constructor = UnitEntity::create;
            flying = true;
            health = 460f;
            armor = 3f;
            speed = 3.8f;
            drag = 0.05f;
            accel = 0.12f;
            hitSize = 16f;
            buildSpeed = 3.5f;
            mineSpeed = 8.5f;
            mineTier = 5;
            itemCapacity = 80;
            engineOffset = 14f;
            engineSize = 2.5f;
            engineColor = GalaxyFx.paleGreen;
            weapons.add(new Weapon(){{
                x = 7.25f;
                y = -6f;
                mirror = true;
                alternate = false;
                reload = 30f;
                recoil = 1.5f;
                inaccuracy = 1f;
                shootSound = Sounds.shootLancer;
                ejectEffect = GalaxyFx.praskoEject;
                bullet = GalaxyBullets.praskoLaserBullet;
            }});
        }};

        // 4. 激光浮游炮 (Laser Drone)
        laserDrone = new UnitType("laser-drone"){{
            constructor = UnitEntity::create;
            flying = true;
            health = 1000f;
            armor = 18f;
            speed = 1.8f;
            drag = 0.08f;
            accel = 0.1f;
            hitSize = 20f;
            rotateSpeed = 2.5f;
            engineOffset = 22f;
            engineSize = 5f;
            range = 400f;
            maxRange = 540f;
            abilities.add(new LaserDroneAbility());
            weapons.add(new Weapon(){{
                x = 0f;
                y = 12f;
                mirror = false;
                reload = 45f;
                recoil = 0f;
                inaccuracy = 0f;
                shootSound = Sounds.shootLancer;
                ejectEffect = Fx.shootBigSmoke2;
                bullet = GalaxyBullets.laserDroneMissile;
            }});
        }};

        // 5. 冲击者 (Striker heavy assault cruiser)
        striker = new UnitType("striker"){{
            constructor = UnitEntity::create;
            flying = true;
            health = 50000f;
            armor = 15f;
            speed = 1.4f;
            drag = 0.08f;
            accel = 0.06f;
            hitSize = 24f;
            rotateSpeed = 1.8f;
            engineOffset = 15.325f;
            engineSize = 5f;
            range = 280f;
            weapons.add(new Weapon(){{
                x = 17.25f;
                y = -2.5f;
                mirror = true;
                alternate = true;
                reload = 90f;
                recoil = 3.75f;
                inaccuracy = 2f;
                velocityRnd = 0.15f;
                ejectEffect = Fx.shootBigSmoke2;
                shootSound = Sounds.shootArtillery;
                bullet = GalaxyBullets.strikerBullet;
            }});
        }};

        // 6. 火炮飞艇 (Artillery Airship)
        artilleryAirship = new UnitType("artillery-airship"){{
            constructor = UnitEntity::create;
            flying = true;
            health = 550f;
            armor = 4f;
            speed = 1.2f;
            drag = 0.08f;
            accel = 0.06f;
            hitSize = 22f;
            rotateSpeed = 1.6f;
            engineOffset = 13f;
            engineSize = 4f;
            range = 220f;
            weapons.add(new Weapon(){{
                x = 8f;
                y = 4f;
                mirror = true;
                alternate = true;
                reload = 180f;
                velocityRnd = 0.3f;
                shootSound = Sounds.shootArtillery;
                bullet = GalaxyBullets.artilleryAirshipBullet;
            }});
        }};

        // 7. 散播者 (Spreader)
        spreader = new UnitType("spreader"){{
            constructor = UnitEntity::create;
            flying = true;
            health = 5000f;
            armor = 8f;
            speed = 2.0f;
            drag = 0.08f;
            accel = 0.08f;
            hitSize = 22f;
            rotateSpeed = 2.2f;
            engineOffset = 18f;
            engineSize = 5f;
            range = 260f;
            weapons.add(new Weapon(){{
                x = 0f;
                y = 14f;
                mirror = false;
                reload = 45f;
                shoot = new ShootPattern(){{
                    shots = 2;
                    shotDelay = 6f;
                }};
                shootSound = Sounds.shootLancer;
                ejectEffect = Fx.shootBigSmoke2;
                bullet = GalaxyBullets.spreaderBullet;
            }});
        }};

        // 8. 清除者 (Eradicator interstellar flagship)
        eradicator = new UnitType("eradicator"){{
            constructor = UnitEntity::create;
            flying = true;
            health = 95000f;
            armor = 25f;
            speed = 1.0f;
            drag = 0.06f;
            accel = 0.04f;
            hitSize = 68f;
            rotateSpeed = 0.9f;
            engineOffset = 63f;
            engineSize = 21f;
            lowAltitude = false;
            range = 640f;
            maxRange = 640f;
            abilities.add(new EradicatorAbility());
            weapons.add(new Weapon(){{
                x = 18f;
                y = -24f;
                mirror = true;
                rotate = true;
                reload = 240f;
                recoil = 5f;
                shoot = new ShootPattern(){{
                    shots = 4;
                    shotDelay = 25f;
                }};
                shootSound = Sounds.shootLancer;
                ejectEffect = Fx.none;
                bullet = GalaxyBullets.eradicatorMissile;
            }});
        }};

        // 9. 灵能尖刀 (Psionic Dagger - Moon reinforced T1 mech)
        psionicDagger = new UnitType("psionic-dagger"){{
            constructor = MechUnit::create;
            outlines = false;
            health = 300f;
            armor = 3f;
            speed = 0.78f;
            hitSize = 8f;
            stepSoundVolume = 0.4f;

            weapons.add(new Weapon("galaxy-psionic-dagger-weapon"){{
                reload = 11f;
                x = 4f;
                y = 2f;
                top = false;
                ejectEffect = Fx.casing1;
                bullet = GalaxyBullets.psionicDaggerBullet;
            }});
        }};

        // 10. 灵能堡垒 (Psionic Fortress - Moon reinforced T3 artillery mech)
        psionicFortress = new UnitType("psionic-fortress"){{
            constructor = MechUnit::create;
            outlines = false;
            speed = 0.66f;
            hitSize = 13f;
            rotateSpeed = 3.6f;
            targetAir = false;
            health = 1980f;
            armor = 16f;
            mechFrontSway = 0.55f;
            stepSound = Sounds.mechStepSmall;
            stepSoundPitch = 0.8f;
            stepSoundVolume = 0.65f;

            weapons.add(new Weapon("galaxy-psionic-fortress-weapon"){{
                top = false;
                y = 1f;
                x = 9f;
                reload = 50f;
                recoil = 4f;
                shake = 2.4f;
                ejectEffect = Fx.casing2;
                shootSound = Sounds.shootArtillery;
                bullet = GalaxyBullets.psionicFortressBullet;
            }});
        }};

        // 11. 灵能王座 (Psionic Reign - Moon reinforced T5 heavy assault mech)
        psionicReign = new UnitType("psionic-reign"){{
            constructor = MechUnit::create;
            outlines = false;
            speed = 0.62f;
            hitSize = 30f;
            rotateSpeed = 2.0f;
            health = 57600f;
            armor = 54f;
            mechStepParticles = true;
            stepShake = 0.85f;
            drownTimeMultiplier = 1.6f;
            mechFrontSway = 1.9f;
            mechSideSway = 0.6f;
            stepSound = Sounds.mechStepHeavy;
            stepSoundPitch = 0.9f;
            stepSoundVolume = 0.45f;

            weapons.add(new Weapon("galaxy-psionic-reign-weapon"){{
                top = false;
                y = 1f;
                x = 21.5f;
                shootY = 11f;
                reload = 8f;
                recoil = 5f;
                shake = 2.4f;
                ejectEffect = Fx.casing4;
                shootSound = Sounds.shootReign;
                bullet = GalaxyBullets.psionicReignBullet;
            }});
        }};

        // 12. 磁啸 (Magneto Howl - heavy arm-railgun arc mech)
        magnetoHowl = new UnitType("magneto-howl"){{
            constructor = MechUnit::create;
            outlines = false;
            health = 2400f;
            armor = 12f;
            speed = 0.50f;
            rotateSpeed = 2.6f;
            hitSize = 18f;
            targetAir = true;
            targetGround = true;
            mechFrontSway = 0.85f;
            mechSideSway = 0.35f;
            mechStride = 13.5f;
            mechStepParticles = true;
            stepShake = 0.18f;
            drownTimeMultiplier = 1.4f;
            stepSound = Sounds.mechStep;
            stepSoundPitch = 0.95f;
            stepSoundVolume = 0.45f;

            weapons.add(new Weapon("galaxy-magneto-howl-weapon"){{
                top = false;
                mirror = true;
                alternate = true;
                rotate = false;
                x = 19.5f;
                y = 2.0f;
                shootY = 14.0f;
                heatColor = arc.graphics.Color.valueOf("a6e8ff");
                reload = 26f;
                recoil = 2.6f;
                shake = 1.4f;
                inaccuracy = 4f;
                shoot = new ShootPattern(){{
                    shots = 2;
                    shotDelay = 3f;
                }};
                ejectEffect = Fx.none;
                shootSound = Sounds.shootArc;
                bullet = GalaxyBullets.magnetoHowlArc;
            }});
        }};
    }
}
