package galaxy.spacecraft.physics;

import arc.*;
import arc.math.geom.*;
import arc.struct.*;
import galaxy.spacecraft.blocks.*;
import galaxy.spacecraft.model.*;
import mindustry.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.world.*;

/**
 * Scans connected SpacecraftModuleBlock structures touching a dockyard and computes
 * bounding box, center of mass, center of thrust, nozzle clearances, and leading heat shield coverage.
 */
public class SpacecraftAssembler{
    private static final int MAX_FLOOD_TILES = 625;

    /** Scans the spacecraft currently docked adjacent to the given dockyard tile. */
    public static SpacecraftBlueprint scan(Building dock){
        SpacecraftBlueprint bp = new SpacecraftBlueprint();
        if(dock == null || Vars.world == null || Vars.world.tiles == null){
            bp.errors.add("No world");
            return bp;
        }

        // Collect unique SpacecraftModuleBlock buildings adjacent to any edge tile of the dockyard
        OrderedSet<Building> found = new OrderedSet<>();
        IntSet visitedPos = new IntSet();
        IntQueue queue = new IntQueue();

        int minD = dock.block.sizeOffset;
        int maxD = minD + dock.block.size - 1;
        for(int dx = minD - 1; dx <= maxD + 1; dx++){
            for(int dy = minD - 1; dy <= maxD + 1; dy++){
                // Only orthogonal perimeter neighbors of the dockyard footprint
                boolean inX = dx >= minD && dx <= maxD;
                boolean inY = dy >= minD && dy <= maxD;
                if(inX && inY) continue;
                if(!inX && !inY) continue;
                enqueueIfModule(dock.tileX() + dx, dock.tileY() + dy, dock.team, visitedPos, queue);
            }
        }

        while(!queue.isEmpty() && found.size < MAX_FLOOD_TILES){
            int packed = queue.removeFirst();
            Tile tile = Vars.world.tile(packed);
            if(tile == null || tile.build == null || tile.build.team != dock.team) continue;
            if(!(tile.build.block instanceof SpacecraftModuleBlock)) continue;
            Building b = tile.build;
            if(found.add(b)){
                int bMin = b.block.sizeOffset;
                int bMax = bMin + b.block.size - 1;
                for(int dx = bMin - 1; dx <= bMax + 1; dx++){
                    for(int dy = bMin - 1; dy <= bMax + 1; dy++){
                        boolean inX = dx >= bMin && dx <= bMax;
                        boolean inY = dy >= bMin && dy <= bMax;
                        if(inX && inY) continue;
                        if(!inX && !inY) continue;
                        enqueueIfModule(b.tileX() + dx, b.tileY() + dy, dock.team, visitedPos, queue);
                    }
                }
            }
        }

        if(found.size == 0){
            bp.errors.add(tr("galaxy.space.err.no-modules", "No spacecraft modules adjacent to dockyard."));
            return bp;
        }

        // Compute exact bounding box over all occupied tile cells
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
            SpacecraftModuleBlock mb = (SpacecraftModuleBlock)b.block;
            int dx = b.tileX() - minX;
            int dy = b.tileY() - minY;
            float hpFrac = b.maxHealth > 0f ? Math.max(0.05f, Math.min(1f, b.health / b.maxHealth)) : 1f;
            SpacecraftTileData td = new SpacecraftTileData(dx, dy, b.block.name, (byte)b.rotation, hpFrac);

            float tileFuelMass = 0f;
            if(b.items != null){
                b.items.each((item, amt) -> {
                    if(amt > 0) td.items.put(item.name, amt);
                });
            }
            if(b.liquids != null){
                for(Liquid liq : Vars.content.liquids()){
                    float amt = b.liquids.get(liq);
                    if(amt > 0.001f){
                        td.liquids.put(liq.name, amt);
                        OrbitalMechanics.PropellantSpec sp = OrbitalMechanics.getPropellantSpec(liq);
                        if(sp != null) tileFuelMass += amt * sp.massPerUnit;
                    }
                }
            }
            float tileCargoMass = td.totalItems() * 0.0018f;

            bp.tiles.add(td);

            drySum += mb.dryMass;
            heatSum += mb.heatResist;
            float cx = dx + mb.sizeOffset + (mb.size - 1) * 0.5f;
            float cy = dy + mb.sizeOffset + (mb.size - 1) * 0.5f;
            float m = mb.dryMass + tileFuelMass + tileCargoMass;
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
                if(tb.thrusterType != SpacecraftThrusterBlock.ThrusterType.RCS){
                    thrusterCount++;
                }
                // Check nozzle clearance (-Y direction below thruster footprint)
                int bx0 = b.tileX() + mb.sizeOffset;
                int bx1 = bx0 + mb.size - 1;
                int by0 = b.tileY() + mb.sizeOffset;
                boolean blocked = false;
                for(int cxTile = bx0; cxTile <= bx1 && !blocked; cxTile++){
                    for(int step = 1; step <= tb.nozzleClearance; step++){
                        if(occupiedShipCells.contains(Point2.pack(cxTile, by0 - step))){
                            blocked = true;
                            break;
                        }
                    }
                }
                if(blocked){
                    bp.errors.add(tr("galaxy.space.err.nozzle-blocked", "Thruster exhaust blocked below nozzle."));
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
            if(topBuild != null && ((SpacecraftModuleBlock)topBuild.block).isHeatShield){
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
            bp.errors.add(tr("galaxy.space.err.torque", "Severe CoM/CoT imbalance! Realign engines or add RCS thrusters."));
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
