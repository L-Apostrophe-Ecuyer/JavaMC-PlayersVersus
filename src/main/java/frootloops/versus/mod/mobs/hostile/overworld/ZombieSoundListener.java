package frootloops.versus.mod.mobs.hostile.overworld;

import frootloops.versus.mod.mobs.hostile.overworld.PaleZombieEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ZombieSoundListener {

    private static long lastUpdateTime = -1;
    private final static GameEvent STEP_EVENT =  GameEvent.STEP.value();
    private final static GameEvent PROJECTILE_EVENT =  GameEvent.PROJECTILE_LAND.value();
    private final static GameEvent EAT_EVENT =  GameEvent.EAT.value();
    private final static GameEvent DRINK_EVENT =  GameEvent.DRINK.value();
    private final static GameEvent DAMAGE_EVENT =  GameEvent.ENTITY_DAMAGE.value();
    private final static GameEvent BREAK_EVENT =  GameEvent.BLOCK_DESTROY.value();

    /** How much a sound draws zombies: how far it carries, how fast they come, and how long they keep quiet as they do. */
    private enum Priority {
        NORMAL(12d, 1.0d, 200), RAISED(20d, 1.3d, 400), HIGH(40d, 1.4d, 200);

        final double range, speedMultiplier;
        final int ambientSoundDelay;

        Priority(double range, double speedMultiplier, int ambientSoundDelay) {
            this.range = range;
            this.speedMultiplier = speedMultiplier;
            this.ambientSoundDelay = ambientSoundDelay;
        }
    }

    public static boolean OnGameEvent(ServerLevel serverWorld, GameEvent event, Vec3 emitterPos, GameEvent.Context emitter) {

        // Optimizations:
        long currentTime = serverWorld.getGameTime();
        if(currentTime - lastUpdateTime < 3) return false;
        if(event == STEP_EVENT && currentTime % 10 != 0) return false;

        // If the sound comes from an entity, skip if the entity is sneaking or on wool:
        boolean heardProjectileLanding = (event == PROJECTILE_EVENT);
        if(!heardProjectileLanding && !isAudible(event, emitter)) return false;
        Player player = !heardProjectileLanding && emitter.sourceEntity() instanceof Player p ? p : null;
        boolean heardPlayerSprinting = !heardProjectileLanding && event == STEP_EVENT && emitter.sourceEntity().isSprinting();

        // How much zombies should be attracted to the sound:
        Priority priority = heardProjectileLanding || event == DRINK_EVENT || event == EAT_EVENT ? Priority.HIGH
                : heardPlayerSprinting || event == DAMAGE_EVENT || event == BREAK_EVENT ? Priority.RAISED : Priority.NORMAL;
        if(priority == Priority.NORMAL && currentTime % 2 != 0) return false; // Optimization: chance for zombies to ignore certain sounds/events

        // Create a bounding box surrounding the event's position:
        double x = emitterPos.x, y = emitterPos.y, z = emitterPos.z;
        double range = priority.range;
        AABB boundingBox = new AABB(x - range, y - 12d, z - range, x + range, y + 10d, z + range);

        // For every zombie inside the bounds, make them walk towards the sound:
        List<PaleZombieEntity> witheredNearby = serverWorld.getEntitiesOfClass(PaleZombieEntity.class, boundingBox, EntitySelector.LIVING_ENTITY_STILL_ALIVE);
        for (PaleZombieEntity zombie : witheredNearby) {
            if(zombie.getTarget() == null && zombie.getNavigation().isDone()) {
                lastUpdateTime = currentTime;
                if(shouldWalkTo(zombie, player, x, y, priority)) {
                    Path path = zombie.getNavigation().createPath(BlockPos.containing(x, y, z), 1);
                    if (path != null) zombie.getNavigation().moveTo(path, priority.speedMultiplier);
                }
            }
        }
        return true;
    }

    /** A sound zombies follow: from a player not in creative, or a villager; a step only when not sneaking and not on wool. */
    private static boolean isAudible(GameEvent event, GameEvent.Context emitter) {
        Entity source = emitter.sourceEntity();
        if (source == null) return false;
        if (!(source instanceof Player) && !(source instanceof Villager)) return false;
        if (source instanceof Player player && player.isCreative()) return false;

        // For consistency with wool occlusion and sneaking mechanics:
        if (event == STEP_EVENT) {
            if (source.isSteppingCarefully()) return false; // Sneaking
            if (emitter.affectedState() != null && emitter.affectedState().is(BlockTags.DAMPENS_VIBRATIONS)) return false; // Walking on wool
        }
        return true;
    }

    /** A zombie close to a player making a loud sound goes for them; otherwise it walks to the sound, quiet for a while. */
    private static boolean shouldWalkTo(PaleZombieEntity zombie, Player player, double x, double y, Priority priority) {
        if(priority != Priority.NORMAL && player != null) {
            double dx = x - zombie.getX();
            double dz = y - zombie.getY();
            if ((dx * dx + dz * dz) < 144d) {
                zombie.setTarget(player);
                return false;
            }
            zombie.ambientSoundTime += 1000;
            return true;
        }
        zombie.ambientSoundTime += priority.ambientSoundDelay;
        return true;
    }
}
