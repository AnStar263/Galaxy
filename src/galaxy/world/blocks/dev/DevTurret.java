package galaxy.world.blocks.dev;

import mindustry.entities.bullet.*;
import mindustry.entities.pattern.*;
import mindustry.world.blocks.defense.turrets.*;

/**
 * 开发用炮塔：既不消耗弹药也不消耗电力，直接发射 {@link #bullet}。
 *
 * <p>只随开发模式一起注册，用于快速验证伤害、射程、开火手感与子弹效果。</p>
 */
public class DevTurret extends Turret{
    /** 发射的子弹，由内容类在初始化时指定。 */
    public BulletType bullet;

    public DevTurret(String name){
        super(name);

        update = true;
        solid = true;
        targetAir = true;
        targetGround = true;
        shootCone = 6f;
        rotateSpeed = 10f;
        shoot = new ShootPattern();
    }

    public class DevTurretBuild extends TurretBuild{
        @Override
        public BulletType useAmmo(){
            return bullet;
        }

        @Override
        public BulletType peekAmmo(){
            return bullet;
        }

        @Override
        public boolean hasAmmo(){
            return bullet != null;
        }
    }
}
