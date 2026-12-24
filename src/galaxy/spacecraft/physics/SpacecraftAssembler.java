package galaxy.spacecraft.physics;

import arc.*;
import arc.math.*;
import arc.math.geom.*;
import arc.struct.*;
import arc.util.*;
import galaxy.spacecraft.blocks.*;
import galaxy.spacecraft.model.*;
import galaxy.world.blocks.defense.*;
import galaxy.world.blocks.distribution.*;
import galaxy.world.blocks.liquid.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.campaign.*;
import mindustry.world.blocks.defense.*;
import mindustry.world.blocks.defense.turrets.*;
import mindustry.world.blocks.distribution.*;
import mindustry.world.blocks.heat.*;
import mindustry.world.blocks.liquid.*;
import mindustry.world.blocks.logic.*;
import mindustry.world.blocks.power.*;
import mindustry.world.blocks.production.*;
import mindustry.world.blocks.storage.*;
import mindustry.world.blocks.units.*;
import mindustry.world.meta.*;

/**
 * Scans connected SpacecraftModuleBlock structures touching a dockyard plus mounted
 * defenses (turrets, walls, power, support projectors) and enclosed internal logistics,
 * computing bounding box, center of mass, center of thrust, defense rating, and shield coverage.
 */
public class SpacecraftAssembler{
    private static final int MAX_FLOOD_TILES = 625;
    private static final int MAX_EQUIP_HOPS = 2;
    private static final int MAX_EXTERIOR_MARGIN = 8;

    /** True for solid liquid storage blocks (Liquid Container, Liquid Tank, Reinforced variants, etc.) usable as spacecraft fuel tanks. */
    public static boolean isLiquidStorageBlock(@Nullable Block b){
        if(b == null || !b.hasBuilding() || b.privileged) return false;
        if(b instanceof SpacecraftDockyardBlock || b instanceof SpacecraftLaunchPadBlock
            || b instanceof SpacecraftLandingBeaconBlock || b instanceof SpacecraftModuleBlock
            || b instanceof CoreBlock || b instanceof Pump){
            return false;
        }
        return b instanceof LiquidRouter && b.solid && b.liquidCapacity >= 200f;
    }

    /** True for item storage blocks (Container, Vault, Reinforced variants, Heavy Steel Vault, etc.) usable as spacecraft cargo holds. */
    public static boolean isItemStorageBlock(@Nullable Block b){
        if(b == null || !b.hasBuilding() || b.privileged) return false;
        if(b instanceof CoreBlock || b instanceof SpacecraftModuleBlock){
            return false;
        }
        return b instanceof StorageBlock && b.itemCapacity > 0;
    }

    /** True for defense, power, support, utility, logic, and storage blocks players can DIY-mount onto a ship hull. */
    public static boolean isMountableDefenseOrPower(@Nullable Block b){
        if(b == null || !b.hasBuilding() || b.privileged) return false;
        if(b instanceof SpacecraftDockyardBlock || b instanceof SpacecraftLaunchPadBlock
            || b instanceof SpacecraftLandingBeaconBlock
            || b instanceof SpacecraftModuleBlock || b instanceof CoreBlock
            || b instanceof LaunchPad || b instanceof LandingPad || b instanceof Accelerator
            || b instanceof Drill || b instanceof BeamDrill || b instanceof Pump || b instanceof WallCrafter
            || b instanceof UnitBlock || b instanceof UnitAssemblerModule
            || b instanceof GenericCrafter || b instanceof Separator){
            return false;
        }
        return b instanceof BaseTurret
            || b instanceof Wall
            || b instanceof PowerBlock
            || b instanceof PowerDiode
            || b instanceof LightBlock
            || b instanceof MendProjector
            || b instanceof ForceProjector
            || b instanceof OverdriveProjector
            || b instanceof RegenProjector
            || b instanceof Radar
            || b instanceof ShockMine
            || b instanceof ShockwaveTower
            || b instanceof RepairTurret
            || b instanceof RepairTower
            || b instanceof PsionicWallUpgrader
            || b instanceof LiquidDistributionTower
            || b instanceof LogicBlock
            || b instanceof LogicDisplay
            || b instanceof MemoryBlock
            || b instanceof MessageBlock
            || b instanceof SwitchBlock
            || b instanceof CanvasBlock
            || isItemStorageBlock(b)
            || isLiquidStorageBlock(b);
    }

    /** True for logistics, heat, and disposal blocks allowed ONLY when enclosed strictly inside the hull bounding box. */
    public static boolean isInternalLogisticsBlock(@Nullable Block b){
        if(b == null || !b.hasBuilding() || b.privileged) return false;
        if(b instanceof SpacecraftDockyardBlock || b instanceof SpacecraftLaunchPadBlock
            || b instanceof SpacecraftLandingBeaconBlock
            || b instanceof SpacecraftModuleBlock || b instanceof LaunchPad
            || b instanceof LandingPad || b instanceof Pump){
            return false;
        }
        return b instanceof Unloader
            || b instanceof DirectionalUnloader
            || b instanceof LiquidRouter
            || b instanceof HeatConductor
            || b instanceof UndirectedHeatBlock
            || b instanceof PowerDiode
            || b instanceof Incinerator
            || b instanceof ItemIncinerator
            || b.group == BlockGroup.transportation
            || b.group == BlockGroup.liquids;
    }

    /** Scans the spacecraft currently docked adjacent to the given dockyard tile. */
    public static SpacecraftBlueprint scan(Building dock){
        SpacecraftBlueprint bp = new SpacecraftBlueprint();
        if(dock == null || Vars.world == null || Vars.world.tiles == null){
            bp.errors.add("No world");
            return bp;
        }

        // Pass 1: Collect unique SpacecraftModuleBlock buildings adjacent to any edge tile of the dockyard
        OrderedSet<Building> found = new OrderedSet<>();
        OrderedSet<Building> hullModules = new OrderedSet<>();
        Seq<Building> equipQueue = new Seq<>();
        ObjectIntMap<Building> hopMap = new ObjectIntMap<>();
        int[] hullBounds = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};

        IntSet visitedPos = new IntSet();
        IntQueue queue = new IntQueue();

        int minD = dock.block.sizeOffset;
        int maxD = minD + dock.block.size - 1;
        for(int dx = minD - 1; dx <= maxD + 1; dx++){
            for(int dy = minD - 1; dy <= maxD + 1; dy++){
                boolean inX = dx >= minD && dx <= maxD;
                boolean inY = dy >= minD && dy <= maxD;
                if(inX && inY) continue;
                if(!inX && !inY) continue;
                enqueueIfModule(dock.tileX() + dx, dock.tileY() + dy, dock.team, visitedPos, queue);
            }
        }

        // Fallback: if dockyard only touches a vanilla liquid/item storage block, look up to 2 hops through mountable blocks for a hull module
        if(queue.isEmpty()){
            OrderedSet<Building> seedVisited = new OrderedSet<>();
            Seq<Building> seedQueue = new Seq<>();
            ObjectIntMap<Building> seedHop = new ObjectIntMap<>();
            for(int dx = minD - 1; dx <= maxD + 1; dx++){
                for(int dy = minD - 1; dy <= maxD + 1; dy++){
                    boolean inX = dx >= minD && dx <= maxD;
                    boolean inY = dy >= minD && dy <= maxD;
                    if(inX && inY) continue;
                    if(!inX && !inY) continue;
                    Tile st = Vars.world.tile(dock.tileX() + dx, dock.tileY() + dy);
                    if(st == null || st.build == null || st.build == dock || st.build.team != dock.team) continue;
                    Building sb = st.build;
                    if((isLiquidStorageBlock(sb.block) || isItemStorageBlock(sb.block)) && seedVisited.add(sb)){
                        seedQueue.add(sb);
                        seedHop.put(sb, 0);
                    }
                }
            }
            for(int si = 0; si < seedQueue.size; si++){
                Building cur = seedQueue.get(si);
                int curHop = seedHop.get(cur, 0);
                int bMin = cur.block.sizeOffset;
                int bMax = bMin + cur.block.size - 1;
                for(int dx = bMin - 1; dx <= bMax + 1; dx++){
                    for(int dy = bMin - 1; dy <= bMax + 1; dy++){
                        boolean inX = dx >= bMin && dx <= bMax;
                        boolean inY = dy >= bMin && dy <= bMax;
                        if(inX && inY) continue;
                        if(!inX && !inY) continue;
                        Tile nt = Vars.world.tile(cur.tileX() + dx, cur.tileY() + dy);
                        if(nt == null || nt.build == null || nt.build == dock || nt.build.team != dock.team) continue;
                        Building nb = nt.build;
                        if(nb.block instanceof SpacecraftModuleBlock){
                            int bpos = nb.pos();
                            if(visitedPos.add(bpos)){
                                queue.addLast(bpos);
                            }
                        }else if(curHop < MAX_EQUIP_HOPS && isMountableDefenseOrPower(nb.block) && seedVisited.add(nb)){
                            seedQueue.add(nb);
                            seedHop.put(nb, curHop + 1);
                        }
                    }
                }
            }
        }

        floodModules(queue, visitedPos, dock.team, hullModules, found, equipQueue, hopMap, hullBounds);

        if(hullModules.isEmpty()){
            bp.errors.add(tr("galaxy.space.err.no-modules", "No spacecraft modules adjacent to dockyard."));
            return bp;
        }

        // Pass 2: Convergent scan attaching DIY mounted defenses/storage/power, enclosed logistics,
        // AND any interior SpacecraftModuleBlock (such as a Command Pod) isolated inside mounted equipment!
        boolean expanded;
        do{
            expanded = false;
            for(int qi = 0; qi < equipQueue.size && found.size < MAX_FLOOD_TILES; qi++){
                Building cur = equipQueue.get(qi);
                int curHop = hopMap.get(cur, 0);
                int bMin = cur.block.sizeOffset;
                int bMax = bMin + cur.block.size - 1;

                for(int dx = bMin - 1; dx <= bMax + 1; dx++){
                    for(int dy = bMin - 1; dy <= bMax + 1; dy++){
                        boolean inX = dx >= bMin && dx <= bMax;
                        boolean inY = dy >= bMin && dy <= bMax;
                        if(inX && inY) continue;
                        if(!inX && !inY) continue;

                        Tile nt = Vars.world.tile(cur.tileX() + dx, cur.tileY() + dy);
                        if(nt == null || nt.build == null || nt.build == dock || nt.build.team != dock.team) continue;
                        Building nb = nt.build;
                        if(found.contains(nb)) continue;

                        int nMinX = nb.tileX() + nb.block.sizeOffset;
                        int nMinY = nb.tileY() + nb.block.sizeOffset;
                        int nMaxX = nMinX + nb.block.size - 1;
                        int nMaxY = nMinY + nb.block.size - 1;
                        boolean enclosed = nMinX >= hullBounds[0] && nMaxX <= hullBounds[2]
                            && nMinY >= hullBounds[1] && nMaxY <= hullBounds[3];

                        if(nb.block instanceof SpacecraftModuleBlock){
                            // Always accept connected spacecraft modules (even isolated interior Command Pods!)
                            if(visitedPos.add(nb.pos())){
                                queue.addLast(nb.pos());
                                if(floodModules(queue, visitedPos, dock.team, hullModules, found, equipQueue, hopMap, hullBounds)){
                                    expanded = true;
                                }
                            }
                        }else if(isMountableDefenseOrPower(nb.block)){
                            if(enclosed){
                                // No hop penalty inside hull bounds so large ships always reach interior Command Pods
                                found.add(nb);
                                equipQueue.add(nb);
                                hopMap.put(nb, curHop);
                            }else if(curHop < MAX_EQUIP_HOPS
                                && nMinX >= hullBounds[0] - MAX_EXTERIOR_MARGIN && nMaxX <= hullBounds[2] + MAX_EXTERIOR_MARGIN
                                && nMinY >= hullBounds[1] - MAX_EXTERIOR_MARGIN && nMaxY <= hullBounds[3] + MAX_EXTERIOR_MARGIN){
                                found.add(nb);
                                equipQueue.add(nb);
                                hopMap.put(nb, curHop + 1);
                            }
                        }else if(isInternalLogisticsBlock(nb.block)){
                            // Strictly inside the structural hull frame so base conveyors/pipes never lift off
                            if(enclosed){
                                found.add(nb);
                                equipQueue.add(nb);
                                hopMap.put(nb, curHop);
                            }
                        }
                    }
                }
            }
        }while(expanded && found.size < MAX_FLOOD_TILES);

        // Compute exact bounding box over all occupied tile cells (hull + mounted equipment)
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        IntSet occupiedShipCells = new IntSet();

        for(Building b : found){
            int bx0 = b.tileX() + b.block.sizeOffset;
            int by0 = b.tileY() + b.block.sizeOffset;
            int bx1 = bx0 + b.block.size - 1;
            int by1 = by0 + b.block.size - 1;
            if(bx0 < minX) minX = bx0;
            if(by0 < minY) minY = by0;
            if(bx1 > maxX) maxX = bx1;
            if(by1 > maxY) maxY = by1;
            for(int tx = bx0; tx <= bx1; tx++){
                for(int ty = by0; ty <= by1; ty++){
                    occupiedShipCells.add(Point2.pack(tx, ty));
                }
            }
        }

        bp.originX = minX;
        bp.originY = minY;
        bp.width = maxX - minX + 1;
        bp.height = maxY - minY + 1;

        int cmdCount = 0;
        int thrusterCount = 0;
        float drySum = 0f;
        float heatSum = 0f;
        float comXSum = 0f;
        float comYSum = 0f;
        float totalMassForCom = 0f;

        for(Building b : found){
            SpacecraftModuleBlock mb = b.block instanceof SpacecraftModuleBlock sm ? sm : null;
            int dx = b.tileX() - minX;
            int dy = b.tileY() - minY;
            float hpFrac = b.maxHealth > 0f ? Math.max(0.05f, Math.min(1f, b.health / b.maxHealth)) : 1f;
            SpacecraftTileData td = new SpacecraftTileData(dx, dy, b.block.name, (byte)b.rotation, hpFrac);

            float tileFuelMass = 0f;
            if(b instanceof ItemTurret.ItemTurretBuild itb && b.block instanceof ItemTurret it){
                for(Turret.AmmoEntry entry : itb.ammo){
                    if(entry instanceof ItemTurret.ItemEntry ie && ie.item != null && ie.amount > 0){
                        var bt = it.ammoTypes.get(ie.item);
                        float mult = bt != null && bt.ammoMultiplier > 0.01f ? bt.ammoMultiplier : 1f;
                        int itemsAmt = Math.max(1, Mathf.ceil(ie.amount / mult));
                        td.items.put(ie.item.name, td.items.get(ie.item.name, 0) + itemsAmt);
                    }
                }
            }else if(b instanceof StorageBlock.StorageBuild sb && sb.linkedCore != null){
                // Do not duplicate or lift off the planet Core's shared inventory
            }else if(b.items != null){
                b.items.each((item, amt) -> {
                    if(amt > 0) td.items.put(item.name, amt);
                });
            }
            if(b.liquids != null){
                boolean countFuel = isLiquidStorageBlock(b.block);
                for(Liquid liq : Vars.content.liquids()){
                    float amt = b.liquids.get(liq);
                    if(amt > 0.001f){
                        td.liquids.put(liq.name, amt);
                        if(countFuel){
                            OrbitalMechanics.PropellantSpec sp = OrbitalMechanics.getPropellantSpec(liq);
                            if(sp != null) tileFuelMass += amt * sp.massPerUnit;
                        }
                    }
                }
            }
            if(b.power != null && b.block.consPower != null && b.block.consPower.buffered){
                td.powerStored = Mathf.clamp(b.power.status, 0f, 1f);
            }
            if(b.config() instanceof Item ci){
                td.configItem = ci.name;
            }
            if(b instanceof PowerNode.PowerNodeBuild pnb && pnb.power != null){
                for(int li = 0; li < pnb.power.links.size; li++){
                    Building target = Vars.world.build(pnb.power.links.get(li));
                    if(target != null && found.contains(target)){
                        td.powerLinks.add(target.tileX() - b.tileX());
                        td.powerLinks.add(target.tileY() - b.tileY());
                    }
                }
            }

            float tileCargoMass = (b instanceof ItemTurret.ItemTurretBuild)
                ? td.totalItems() * 0.0005f
                : td.totalItems() * 0.0018f;

            bp.tiles.add(td);

            float blockDryMass;
            float blockHeatResist;
            if(mb != null){
                blockDryMass = mb.dryMass;
                blockHeatResist = mb.heatResist;
            }else{
                float area = b.block.size * b.block.size;
                if(isLiquidStorageBlock(b.block)){
                    blockDryMass = area * 1.25f;
                    blockHeatResist = area * 8.5f;
                }else if(isItemStorageBlock(b.block)){
                    blockDryMass = area * 1.15f;
                    blockHeatResist = area * 9.5f;
                }else{
                    blockDryMass = area * (b.block instanceof BaseTurret ? 2.4f : (b.block instanceof Wall ? 1.8f : 1.4f));
                    blockHeatResist = b.block instanceof Wall ? Math.min(45f, b.block.health / 30f) : 12f;
                }
            }

            if(b.block instanceof BaseTurret){
                bp.turretCount++;
                boolean hasAmmoOrPower = !(b instanceof ItemTurret.ItemTurretBuild itb) || itb.totalAmmo > 0;
                bp.defenseRating += b.block.size * b.block.size * (hasAmmoOrPower ? 18f : 6f);
            }else if(b.block instanceof Wall){
                bp.defenseRating += Math.min(18f, b.block.health / 160f);
            }else if(b.block instanceof MendProjector || b.block instanceof ForceProjector || b.block instanceof RegenProjector){
                bp.defenseRating += 15f;
            }else if(b.block instanceof ShockwaveTower || b.block instanceof RepairTower
                || b.block instanceof RepairTurret || b.block instanceof PsionicWallUpgrader){
                bp.defenseRating += 12f;
            }

            drySum += blockDryMass;
            heatSum += blockHeatResist;
            float cx = dx + b.block.sizeOffset + (b.block.size - 1) * 0.5f;
            float cy = dy + b.block.sizeOffset + (b.block.size - 1) * 0.5f;
            float m = blockDryMass + tileFuelMass + tileCargoMass;
            totalMassForCom += m;
            comXSum += m * cx;
            comYSum += m * cy;

            if(mb instanceof SpacecraftCommandBlock cb){
                cmdCount++;
                if(cmdCount == 1){
                    bp.commandTier = cb.tier;
                    bp.maxSpan = cb.maxSpan;
                    bp.navRange = cb.navRange;
                    bp.commandDx = dx;
                    bp.commandDy = dy;
                }else{
                    bp.errorTilePositions.add(b.pos());
                }
            }

            if(mb instanceof SpacecraftThrusterBlock tb){
                thrusterCount++;
                int rot = Mathf.mod(b.rotation, 4);
                int ndx = Geometry.d4x(rot);
                int ndy = Geometry.d4y(rot);
                boolean blocked = false;
                for(int i = 0; i < mb.size && !blocked; i++){
                    mb.nearbySide(b.tileX(), b.tileY(), rot, i, Tmp.p1);
                    for(int step = 0; step < tb.nozzleClearance; step++){
                        if(occupiedShipCells.contains(Point2.pack(Tmp.p1.x + ndx * step, Tmp.p1.y + ndy * step))){
                            blocked = true;
                            break;
                        }
                    }
                }
                if(blocked){
                    bp.errors.add(tr("galaxy.space.err.nozzle-blocked", "Thruster exhaust clearance blocked in front of nozzle."));
                    bp.errorTilePositions.add(b.pos());
                }
            }
        }

        bp.dryMass = drySum;
        bp.totalHeatResist = heatSum;
        if(totalMassForCom > 0f){
            bp.comX = comXSum / totalMassForCom;
            bp.comY = comYSum / totalMassForCom;
        }else{
            bp.comX = (bp.width - 1) * 0.5f;
            bp.comY = (bp.height - 1) * 0.5f;
        }

        // Evaluate leading (top-most Y) column exposure & heat shield coverage
        int coveredCols = 0;
        for(int colX = minX; colX <= maxX; colX++){
            int topY = Integer.MIN_VALUE;
            Building topBuild = null;
            for(Building b : found){
                int bx0 = b.tileX() + b.block.sizeOffset;
                int bx1 = bx0 + b.block.size - 1;
                int by1 = b.tileY() + b.block.sizeOffset + b.block.size - 1;
                if(colX >= bx0 && colX <= bx1 && by1 > topY){
                    topY = by1;
                    topBuild = b;
                }
            }
            if(topBuild != null && topBuild.block instanceof SpacecraftModuleBlock sm && sm.isHeatShield){
                coveredCols++;
            }
        }
        bp.leadingShieldCoverage = bp.width > 0 ? (float)coveredCols / bp.width : 0f;

        if(cmdCount == 0){
            bp.errors.add(tr("galaxy.space.err.no-command", "Missing spacecraft Command Module."));
        }else if(cmdCount > 1){
            bp.errors.add(tr("galaxy.space.err.multi-command", "Only 1 Command Module allowed per ship."));
        }else if(bp.width > bp.maxSpan || bp.height > bp.maxSpan){
            bp.errors.add(Core.bundle != null && Core.bundle.has("galaxy.space.err.oversize")
                ? Core.bundle.format("galaxy.space.err.oversize", bp.width, bp.height, bp.maxSpan)
                : ("Hull size " + bp.width + "x" + bp.height + " exceeds T" + bp.commandTier + " limit " + bp.maxSpan + "x" + bp.maxSpan));
        }

        if(thrusterCount == 0){
            bp.errors.add(tr("galaxy.space.err.no-thruster", "At least 1 main thruster (Chemical or Psionic) required."));
        }

        Planet fromPlanet = Vars.state != null ? Vars.state.getPlanet() : null;
        OrbitalMechanics.computeBlueprintKinematics(bp, fromPlanet);

        if(bp.torqueRatio > OrbitalMechanics.MAX_TORQUE_RATIO){
            bp.errors.add(tr("galaxy.space.err.torque", "Severe CoM/CoT imbalance! Realign engines symmetrically around the Center of Mass."));
        }else if(bp.torqueRatio > OrbitalMechanics.WARN_TORQUE_RATIO){
            bp.warnings.add(tr("galaxy.space.warn.torque", "Moderate torque imbalance (+12% delta-v penalty)."));
        }

        if(bp.twr < OrbitalMechanics.MIN_LAUNCH_TWR && thrusterCount > 0){
            bp.errors.add(tr("galaxy.space.err.twr", "Thrust-to-Weight Ratio (TWR) below 1.15; cannot lift off."));
        }

        if(bp.leadingShieldCoverage < 0.75f){
            bp.warnings.add(tr("galaxy.space.warn.shield", "Leading nose edge < 75% Heat Shielded (atmospheric reentry will ablate hull!)."));
        }

        return bp;
    }

    private static boolean floodModules(
        IntQueue queue, IntSet visitedPos, mindustry.game.Team team,
        OrderedSet<Building> hullModules, OrderedSet<Building> found,
        Seq<Building> equipQueue, ObjectIntMap<Building> hopMap, int[] hullBounds
    ){
        boolean expanded = false;
        while(!queue.isEmpty() && found.size < MAX_FLOOD_TILES){
            int packed = queue.removeFirst();
            Tile tile = Vars.world.tile(packed);
            if(tile == null || tile.build == null || tile.build.team != team) continue;
            if(!(tile.build.block instanceof SpacecraftModuleBlock)) continue;
            Building b = tile.build;
            if(hullModules.add(b)){
                if(found.add(b)){
                    equipQueue.add(b);
                    hopMap.put(b, 0);
                }
                int bx0 = b.tileX() + b.block.sizeOffset;
                int by0 = b.tileY() + b.block.sizeOffset;
                int bx1 = bx0 + b.block.size - 1;
                int by1 = by0 + b.block.size - 1;
                if(bx0 < hullBounds[0]){ hullBounds[0] = bx0; expanded = true; }
                if(by0 < hullBounds[1]){ hullBounds[1] = by0; expanded = true; }
                if(bx1 > hullBounds[2]){ hullBounds[2] = bx1; expanded = true; }
                if(by1 > hullBounds[3]){ hullBounds[3] = by1; expanded = true; }

                int bMin = b.block.sizeOffset;
                int bMax = bMin + b.block.size - 1;
                for(int dx = bMin - 1; dx <= bMax + 1; dx++){
                    for(int dy = bMin - 1; dy <= bMax + 1; dy++){
                        boolean inX = dx >= bMin && dx <= bMax;
                        boolean inY = dy >= bMin && dy <= bMax;
                        if(inX && inY) continue;
                        if(!inX && !inY) continue;
                        enqueueIfModule(b.tileX() + dx, b.tileY() + dy, team, visitedPos, queue);
                    }
                }
            }
        }
        return expanded;
    }

    private static void enqueueIfModule(int x, int y, mindustry.game.Team team, IntSet visitedPos, IntQueue queue){
        Tile t = Vars.world.tile(x, y);
        if(t == null || t.build == null || t.build.team != team) return;
        if(!(t.build.block instanceof SpacecraftModuleBlock)) return;
        int bpos = t.build.pos();
        if(visitedPos.add(bpos)){
            queue.addLast(bpos);
        }
    }

    private static String tr(String key, String fallback){
        return Core.bundle != null && Core.bundle.has(key) ? Core.bundle.get(key) : fallback;
    }
}
