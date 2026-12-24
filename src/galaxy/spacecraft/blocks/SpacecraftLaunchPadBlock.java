package galaxy.spacecraft.blocks;

import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.util.*;
import arc.util.io.*;
import arc.util.serialization.*;
import galaxy.spacecraft.entities.*;
import galaxy.spacecraft.model.*;
import galaxy.spacecraft.system.*;
import galaxy.spacecraft.ui.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.world.*;

import java.io.*;

/**
 * 5x5 Rocket Launch Pad.
 * Ships assembled at a Spacecraft Dockyard (with onboard storage containers/vaults and
 * fuel tanks built directly inside the DIY hull) mount upright onto this pad in full
 * top-down vertical view, then ignite directly from the pad with zero abrupt sprite swap.
 */
public class SpacecraftLaunchPadBlock extends Block{
    public SpacecraftLaunchPadBlock(String name){
        super(name);
        size = 5;
        solid = true;
        update = true;
        configurable = true;
        destructible = true;
        rebuildable = true;
    }

    public class LaunchPadBuild extends Building{
        public @Nullable SpacecraftBlueprint loadedShip = null;
        public String loadedShipName = "";
        public float mountAnim = 1f;
        public transient boolean assemblyAnimating = false;
        private transient boolean launchingNow = false;
        private final Interval steamInterval = new Interval();

        public boolean hasLoadedShip(){
            return loadedShip != null && !loadedShip.tiles.isEmpty();
        }

        public float rocketDrawSize(){
            return SpacecraftTransitEffect.verticalRocketDrawSize(loadedShip);
        }

        public void mountShip(SpacecraftBlueprint bp, String shipName){
            if(bp == null || bp.tiles.isEmpty()) return;
            loadedShip = bp.copy();
            loadedShipName = shipName != null ? shipName : "";
            mountAnim = Vars.headless ? 1f : 0f;
            assemblyAnimating = false;
            launchingNow = false;
        }

        public void beginAssemblyAnimation(){
            assemblyAnimating = true;
            mountAnim = 0f;
        }

        public void clearShip(){
            SpacecraftAssemblyEffect.cancelForPad(this);
            loadedShip = null;
            loadedShipName = "";
            mountAnim = 0f;
            assemblyAnimating = false;
        }

        public void clearShipForLaunch(){
            SpacecraftAssemblyEffect.cancelForPad(this);
            launchingNow = true;
            clearShip();
            launchingNow = false;
        }

        @Override
        public void updateTile(){
            if(!hasLoadedShip() || assemblyAnimating) return;
            if(mountAnim < 1f){
                mountAnim = Mathf.approachDelta(mountAnim, 1f, 0.04f);
            }else if(!Vars.headless && steamInterval.get(72f)){
                // Subtle cryogenic pre-launch venting puffs around the upright vehicle
                float ang = Mathf.random(360f);
                float r = rocketDrawSize() * 0.24f;
                Fx.smoke.at(x + Angles.trnsx(ang, r), y + Angles.trnsy(ang, r));
            }
        }

        @Override
        public void draw(){
            super.draw();
            if(!hasLoadedShip()) return;

            TextureRegion rocket = SpacecraftTransitEffect.resolveVerticalRocketRegion(loadedShip);
            float ease = Interp.pow2Out.apply(Mathf.clamp(mountAnim, 0.25f, 1f));
            float drawSz = rocketDrawSize() * ease;
            float zPrev = Draw.z();

            // 4 pulsing corner standby beacon lights seated in the pad's corner sockets (under the rocket fairing)
            float pulse = 0.55f + 0.45f * Mathf.absin(Time.time, 9f, 1f);
            float off = size * Vars.tilesize * 0.415f;
            Draw.z(Layer.blockOver - 0.15f);
            Draw.color(!assemblyAnimating && mountAnim >= 0.99f ? Pal.heal : Pal.accent, 0.85f * pulse);
            Fill.circle(x + off, y + off, 1.2f);
            Fill.circle(x - off, y + off, 1.2f);
            Fill.circle(x + off, y - off, 1.2f);
            Fill.circle(x - off, y - off, 1.2f);

            if(!assemblyAnimating && rocket != null && rocket.found()){
                Draw.z(Layer.blockOver - 0.1f);
                Draw.color(0f, 0f, 0f, 0.28f * ease);
                Draw.rect(rocket, x - 1.5f, y - 1.5f, drawSz, drawSz, 0f);

                Draw.z(Layer.blockOver);
                Draw.color(1f, 1f, 1f, Math.min(1f, 0.45f + 0.55f * ease));
                Draw.rect(rocket, x, y, drawSz, drawSz, 0f);
            }

            Draw.color();
            Draw.z(zPrev);
        }

        @Override
        public void drawSelect(){
            super.drawSelect();
            if(hasLoadedShip()){
                Drawf.dashCircle(x, y, size * Vars.tilesize * 0.65f, Pal.heal);
            }else if(team != null && team.data() != null){
                SpacecraftDockyardBlock.DockyardBuild nearest = null;
                float bestDst2 = Float.MAX_VALUE;
                for(Building b : team.data().buildings){
                    if(b instanceof SpacecraftDockyardBlock.DockyardBuild db && db.isValid()){
                        float d2 = Mathf.dst2(x, y, db.x, db.y);
                        if(d2 < bestDst2){
                            bestDst2 = d2;
                            nearest = db;
                        }
                    }
                }
                if(nearest != null){
                    Drawf.dashLine(Pal.accent, x, y, nearest.x, nearest.y);
                }
            }
        }

        @Override
        public boolean configTapped(){
            if(!Vars.headless){
                SpacecraftLaunchPadDialog.show(this);
            }
            return false;
        }

        @Override
        public void onRemoved(){
            SpacecraftAssemblyEffect.cancelForPad(this);
            if(!launchingNow && hasLoadedShip() && Vars.state != null && Vars.state.isPlaying()
                && (Vars.world == null || !Vars.world.isGenerating())){
                SpacecraftBlueprint bp = loadedShip;
                clearShip();
                Point2 spot = SpacecraftFleetSystem.findClearLandingOrigin(bp, tileX(), tileY());
                if(spot != null){
                    SpacecraftFleetSystem.placeShipModulesOnWorld(bp, spot.x, spot.y, team);
                }
            }
            super.onRemoved();
        }

        @Override
        public byte version(){
            return 2;
        }

        @Override
        public void write(Writes write){
            super.write(write);
            boolean has = hasLoadedShip();
            write.bool(has);
            if(has){
                write.str(loadedShipName != null ? loadedShipName : "");
                StringWriter sw = new StringWriter();
                Json json = new Json();
                json.setWriter(new JsonWriter(sw));
                loadedShip.writeJson(json);
                write.str(sw.toString());
            }
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            boolean has = read.bool();
            if(has){
                loadedShipName = read.str();
                String bpJson = read.str();
                try{
                    JsonValue root = new JsonReader().parse(bpJson);
                    loadedShip = SpacecraftBlueprint.readJson(root);
                    mountAnim = 1f;
                }catch(Throwable t){
                    Log.err("Failed to restore mounted spacecraft on Rocket Launch Pad", t);
                    clearShip();
                }
            }else{
                clearShip();
            }

            // Backward compatibility: safely drain legacy revision 1 pad-buffer / shuttle fields
            if(revision == 1){
                read.str(); // stationName
                if(read.bool()){
                    read.str(); // shuttleRoute JSON
                }
                read.f(); // shuttleDwellSec
                int obCount = read.i();
                for(int i = 0; i < obCount; i++){
                    read.str();
                    read.i();
                }
            }
        }
    }
}
