package Glaxium.POV.playback;

import Glaxium.POV.actions.RecordedPovActions;
import Glaxium.POV.actions.clip.ScreenEffectPovActionClip;
import Glaxium.POV.actions.clip.StatusEffectsPovActionClip;
import Glaxium.POV.config.PovSettings;
import Glaxium.POV.editor.UIPovHandEditor;
import Glaxium.POV.hand.RecordedHandData;
import Glaxium.POV.integration.access.bbs.FilmsPovAccess;
import Glaxium.POV.integration.access.bbs.ReplayKeyframesPovAccess;
import Glaxium.POV.render.PovViewportMetrics;
import Glaxium.POV.replay.PovReplaySettings;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.actions.types.item.ItemActionClip;
import mchorse.bbs_mod.film.BaseFilmController;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.film.replays.ReplayKeyframes;
import mchorse.bbs_mod.forms.entities.EntityState;
import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.forms.entities.MCEntity;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.utils.clips.Clip;
import mchorse.bbs_mod.utils.interps.Lerps;
import mchorse.bbs_mod.utils.keyframes.KeyframeChannel;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.Arm;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class PovReplayParticleEmitter {
    private static final Random RANDOM = new Random();
    private static final Map<String, ParticleMotionState> MOTION_STATES = new HashMap<>();
    private static int lastPlayingFilmTick = Integer.MIN_VALUE;

    private PovReplayParticleEmitter() {
    }

    public static void clear() {
        MOTION_STATES.clear();
    }

    public static void tick() {
        Map<String, IEntity> entities;
        boolean playing;
        int cursor;
        Film film;

        if (UIPovHandEditor.isActive() || !PovSettings.isBakeParticles()) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.particleManager == null) {
            return;
        }

        BaseFilmController world = activeWorldController();
        UIFilmPanel panel = PovViewportMetrics.resolveFilmPanel();
        if (panel == null) {
            panel = PovReplaySettings.getFilmPanel();
        }

        if (world != null) {
            film = world.film;
            cursor = world.getTick();
            playing = !world.paused;
            entities = world.getEntities();
        } else if (panel != null && panel.getData() != null && panel.getController() != null) {
            film = panel.getData();
            cursor = panel.getCursor();
            playing = panel.getController().isPlaying();
            entities = panel.getController().getEntities();
        } else {
            lastPlayingFilmTick = Integer.MIN_VALUE;
            clear();
            return;
        }

        if (film == null || entities == null) {
            return;
        }

        if (playing) {
            if (cursor == lastPlayingFilmTick) {
                return;
            }
        } else {
            lastPlayingFilmTick = Integer.MIN_VALUE;
            clear();
            return;
        }

        lastPlayingFilmTick = cursor;
        List<Replay> replays = film.replays.getList();

        for (int replayIndex = 0; replayIndex < replays.size(); ++replayIndex) {
            float height;
            float width;
            Vec3d origin;
            Replay replay = replays.get(replayIndex);
            ReplayKeyframes replayKeyframes = replay.keyframes;
            if (!(replayKeyframes instanceof ReplayKeyframesPovAccess access)) {
                continue;
            }

            RecordedPovActions actions = access.bbsPov$getActions();
            IEntity entity = entities.get(replay.getId());
            if (entity != null) {
                origin = lerpPos(entity, 1.0f);
                width = width(entity);
                height = height(entity);
            } else if (client.player != null) {
                origin = client.player.getPos();
                width = client.player.getWidth();
                height = client.player.getHeight();
            } else {
                if (client.cameraEntity == null) {
                    continue;
                }
                origin = client.cameraEntity.getPos();
                width = client.cameraEntity.getWidth();
                height = client.cameraEntity.getHeight();
            }

            float replayTick = replay.getTick(cursor);
            RecordedHandData handData = access.bbsPov$getHand();
            if (handData != null) {
                int wholeTick = (int) Math.floor(replayTick);
                int active = handData.activeHand.interpolate((float) wholeTick, 0);
                boolean showParticles = handData.showUseParticles.interpolate(replayTick, true);
                if (active != 0 && showParticles) {
                    emitEatingParticles(client, origin, width, height, entity, replay, replayTick, handData);
                }
            }

            emitFireworkParticles(client, origin, height, entity, replay, replayTick, cursor, handData);
            emitMotionParticles(client, origin, replay, replayTick, cursor);

            if (actions == null) {
                continue;
            }

            for (Clip clip : actions.get()) {
                if (clip instanceof ScreenEffectPovActionClip screenClip && screenClip.isActive(replayTick)) {
                    if (screenClip.hasEffect("totem")) {
                        emitTotem(client, origin, width, height, screenClip, replayTick - (float) screenClip.tick.get());
                    }
                    if (!screenClip.hasEffect("fire")) {
                        continue;
                    }
                    emitFlameParticles(client, origin, width, height);
                    continue;
                }
                if (!(clip instanceof StatusEffectsPovActionClip statusClip) || !statusClip.isActive(replayTick) || !statusClip.particles.get()) {
                    continue;
                }
                emitStatusEffectParticles(client, origin, width, height);
            }
        }
    }

    private static void emitMotionParticles(MinecraftClient client, Vec3d origin, Replay replay, float replayTick, int cursorTick) {
        if (client.world == null || origin == null) {
            return;
        }

        String replayId = replay.getId();
        ParticleMotionState state = MOTION_STATES.computeIfAbsent(replayId, k -> new ParticleMotionState());
        if (state.lastTick == Integer.MIN_VALUE || Math.abs(cursorTick - state.lastTick) > 2) {
            state.reset(origin, cursorTick);
            return;
        }
        if (cursorTick == state.lastTick) {
            return;
        }

        double dx = origin.x - state.lastX;
        double dy = origin.y - state.lastY;
        double dz = origin.z - state.lastZ;
        double horizontalSpeed = Math.sqrt(dx * dx + dz * dz);
        BlockPos feetPos = BlockPos.ofFloored(origin.x, origin.y, origin.z);
        BlockPos groundPos = BlockPos.ofFloored(origin.x, origin.y - 0.2, origin.z);
        FluidState fluid = client.world.getFluidState(feetPos);
        boolean inWater = fluid.isIn(FluidTags.WATER);

        if (inWater) {
            if (!state.lastInWater && state.verticalVelocity < -0.15) {
                for (int i = 0; i < 12; ++i) {
                    double px = origin.x + (RANDOM.nextDouble() - 0.5) * 0.6;
                    double py = origin.y + 0.1 + (RANDOM.nextDouble() - 0.5) * 0.2;
                    double pz = origin.z + (RANDOM.nextDouble() - 0.5) * 0.6;
                    double vx = (RANDOM.nextDouble() - 0.5) * 0.3;
                    double vy = RANDOM.nextDouble() * 0.25 + 0.1;
                    double vz = (RANDOM.nextDouble() - 0.5) * 0.3;
                    client.particleManager.addParticle(ParticleTypes.SPLASH, px, py, pz, vx, vy, vz);
                    client.particleManager.addParticle(ParticleTypes.BUBBLE, px, py, pz, vx * 0.5, vy * 0.5, vz * 0.5);
                }
            } else if (horizontalSpeed > 0.05 && RANDOM.nextBoolean()) {
                double px = origin.x + (RANDOM.nextDouble() - 0.5) * 0.4;
                double py = origin.y + 0.1;
                double pz = origin.z + (RANDOM.nextDouble() - 0.5) * 0.4;
                client.particleManager.addParticle(ParticleTypes.BUBBLE, px, py, pz, 0.0, 0.05, 0.0);
            }
        } else {
            boolean isSprinting = false;
            if (replay.keyframes != null && !replay.keyframes.sprinting.isEmpty()) {
                isSprinting = EntityState.isOn(replay.keyframes.sprinting.interpolate(replayTick));
            } else {
                isSprinting = horizontalSpeed > 0.26;
            }
            BlockState groundState = client.world.getBlockState(groundPos);
            if (isSprinting && horizontalSpeed > 0.15 && !groundState.isAir() && groundState.isSolidBlock(client.world, groundPos)) {
                BlockStateParticleEffect blockEffect = new BlockStateParticleEffect(ParticleTypes.BLOCK, groundState);
                int count = 2 + RANDOM.nextInt(3);
                for (int i = 0; i < count; ++i) {
                    double px = origin.x + (RANDOM.nextDouble() - 0.5) * 0.3;
                    double py = origin.y + 0.05;
                    double pz = origin.z + (RANDOM.nextDouble() - 0.5) * 0.3;
                    double vx = -dx * 0.4 + (RANDOM.nextDouble() - 0.5) * 0.05;
                    double vy = 0.12 + RANDOM.nextDouble() * 0.08;
                    double vz = -dz * 0.4 + (RANDOM.nextDouble() - 0.5) * 0.05;
                    client.particleManager.addParticle(blockEffect, px, py, pz, vx, vy, vz);
                }
            }
        }

        state.lastX = origin.x;
        state.lastY = origin.y;
        state.lastZ = origin.z;
        state.lastInWater = inWater;
        state.verticalVelocity = dy;
        state.lastTick = cursorTick;
    }

    private static void emitFireworkParticles(MinecraftClient client, Vec3d origin, float height, IEntity entity, Replay replay, float replayTick, int cursorTick, RecordedHandData handData) {
        if (replay == null) {
            return;
        }

        String replayId = replay.getId();
        ParticleMotionState state = MOTION_STATES.computeIfAbsent(replayId, k -> new ParticleMotionState());
        int curTickInt = (int) Math.floor(replayTick);

        ItemStack renderedMain = handData != null ? handData.renderedMainHand.interpolate((float) curTickInt, ItemStack.EMPTY) : ItemStack.EMPTY;
        if (renderedMain.isEmpty() && replay.keyframes != null && !replay.keyframes.hotbar.isEmpty()) {
            int sel = Math.max(0, Math.min(8, replay.keyframes.getSelectedSlot((float) curTickInt)));
            mchorse.bbs_mod.film.replays.Hotbar hb = replay.keyframes.hotbar.interpolate((float) curTickInt, new mchorse.bbs_mod.film.replays.Hotbar());
            if (hb != null) {
                renderedMain = hb.get(sel);
            }
        }

        ItemStack renderedOff = handData != null
                ? handData.renderedOffHand.interpolate((float) curTickInt, ItemStack.EMPTY)
                : (replay.keyframes != null ? replay.keyframes.offHand.interpolate((float) curTickInt, ItemStack.EMPTY) : ItemStack.EMPTY);

        ItemStack curMain = !renderedMain.isEmpty() ? renderedMain : (entity != null ? entity.getEquipmentStack(EquipmentSlot.MAINHAND) : ItemStack.EMPTY);
        ItemStack curOff = !renderedOff.isEmpty() ? renderedOff : (entity != null ? entity.getEquipmentStack(EquipmentSlot.OFFHAND) : ItemStack.EMPTY);

        boolean isHoldingFirework = curMain.isOf(Items.FIREWORK_ROCKET) || curOff.isOf(Items.FIREWORK_ROCKET);
        if (!isHoldingFirework && replay.keyframes != null) {
            isHoldingFirework = replay.keyframes.getMainHandStack(replayTick).isOf(Items.FIREWORK_ROCKET)
                    || replay.keyframes.offHand.interpolate(replayTick, ItemStack.EMPTY).isOf(Items.FIREWORK_ROCKET);
            if (!isHoldingFirework && replay.keyframes.hotbar != null && !replay.keyframes.hotbar.isEmpty()) {
                mchorse.bbs_mod.film.replays.Hotbar hb = replay.keyframes.hotbar.interpolate(replayTick, new mchorse.bbs_mod.film.replays.Hotbar());
                if (hb != null) {
                    for (int h = 0; h < 9; ++h) {
                        ItemStack slotStack = hb.get(h);
                        if (slotStack == null || !slotStack.isOf(Items.FIREWORK_ROCKET)) {
                            continue;
                        }
                        isHoldingFirework = true;
                        break;
                    }
                }
            }
        }

        float rightSwing = handData != null ? handData.rightSwingProgress.interpolate((float) curTickInt, 0.0f) : 0.0f;
        float leftSwing = handData != null ? handData.leftSwingProgress.interpolate((float) curTickInt, 0.0f) : 0.0f;
        KeyframeChannel<Double> fallFlyingChannel = replay.keyframes != null ? replay.keyframes.state(EntityState.GLIDING) : null;
        boolean isFallFlying = (entity != null && entity.isFallFlying())
                || (fallFlyingChannel != null && !fallFlyingChannel.isEmpty() && fallFlyingChannel.interpolate(replayTick, 0.0) >= 0.5);

        double speed = 0.0;
        if (!Double.isNaN(state.lastOriginX)) {
            double dx = origin.x - state.lastOriginX;
            double dy = origin.y - state.lastOriginY;
            double dz = origin.z - state.lastOriginZ;
            speed = Math.sqrt(dx * dx + dy * dy + dz * dz);
        } else if (replay.keyframes != null && !replay.keyframes.vX.isEmpty()) {
            double vx = replay.keyframes.vX.interpolate((float) curTickInt, 0.0);
            double vy = replay.keyframes.vY.interpolate((float) curTickInt, 0.0);
            double vz = replay.keyframes.vZ.interpolate((float) curTickInt, 0.0);
            speed = Math.sqrt(vx * vx + vy * vy + vz * vz);
        }

        state.lastOriginX = origin.x;
        state.lastOriginY = origin.y;
        state.lastOriginZ = origin.z;

        boolean fireworkAction = false;
        if (replay.actions != null) {
            for (Clip clip : replay.actions.get()) {
                if (!(clip instanceof ItemActionClip itemClip)) {
                    continue;
                }
                int clipTick = itemClip.tick.get();
                if (!itemClip.itemStack.get().isOf(Items.FIREWORK_ROCKET) || (clipTick != curTickInt && clipTick != cursorTick)) {
                    continue;
                }
                fireworkAction = true;
                break;
            }
        }

        boolean fireworkCountDecreased = false;
        if (curTickInt > 0) {
            ItemStack prevMain = handData != null && !handData.renderedMainHand.isEmpty()
                    ? handData.renderedMainHand.interpolate((float) (curTickInt - 1), ItemStack.EMPTY)
                    : (replay.keyframes != null ? replay.keyframes.getMainHandStack((float) (curTickInt - 1)) : ItemStack.EMPTY);
            ItemStack prevOff = handData != null && !handData.renderedOffHand.isEmpty()
                    ? handData.renderedOffHand.interpolate((float) (curTickInt - 1), ItemStack.EMPTY)
                    : (replay.keyframes != null ? replay.keyframes.offHand.interpolate((float) (curTickInt - 1), ItemStack.EMPTY) : ItemStack.EMPTY);

            if (prevMain.isOf(Items.FIREWORK_ROCKET) && (!curMain.isOf(Items.FIREWORK_ROCKET) || curMain.getCount() < prevMain.getCount())) {
                fireworkCountDecreased = true;
            }
            if (prevOff.isOf(Items.FIREWORK_ROCKET) && (!curOff.isOf(Items.FIREWORK_ROCKET) || curOff.getCount() < prevOff.getCount())) {
                fireworkCountDecreased = true;
            }
        }

        float prevRightSwing = handData != null && curTickInt > 0 ? handData.rightSwingProgress.interpolate((float) (curTickInt - 1), 0.0f) : state.lastRightSwing;
        float prevLeftSwing = handData != null && curTickInt > 0 ? handData.leftSwingProgress.interpolate((float) (curTickInt - 1), 0.0f) : state.lastLeftSwing;
        boolean fireworkSwing = isHoldingFirework && ((rightSwing > 0.05f && prevRightSwing <= 0.05f) || (leftSwing > 0.05f && prevLeftSwing <= 0.05f));
        boolean fireworkElytraBoost = isHoldingFirework && isFallFlying && (speed - state.lastSpeed >= 0.02);

        int activeHand = handData != null ? handData.activeHand.interpolate((float) curTickInt, 0) : 0;
        int useTime = handData != null ? handData.useTime.interpolate((float) curTickInt, 0) : 0;
        ItemStack activeItem = handData != null ? handData.activeItem.interpolate((float) curTickInt, ItemStack.EMPTY) : ItemStack.EMPTY;
        boolean fireworkUseTime = activeHand != 0 && activeItem.isOf(Items.FIREWORK_ROCKET) && useTime >= 1;

        boolean offHandHasFirework = curOff.isOf(Items.FIREWORK_ROCKET);
        boolean mainHandHasFirework = curMain.isOf(Items.FIREWORK_ROCKET);
        boolean isOffHandLaunch = false;
        if (offHandHasFirework && !mainHandHasFirework) {
            isOffHandLaunch = true;
        } else if (handData != null && handData.activeHand.interpolate((float) curTickInt, 0) == 2) {
            isOffHandLaunch = true;
        } else if (leftSwing > 0.05f && rightSwing <= 0.05f) {
            isOffHandLaunch = true;
        }

        if (isFallFlying && (fireworkAction || fireworkCountDecreased || fireworkSwing || fireworkElytraBoost || fireworkUseTime)
                && (state.lastFireworkLaunchTick < 0 || curTickInt - state.lastFireworkLaunchTick > 15)) {
            state.lastFireworkLaunchTick = curTickInt;
            state.fireworkBoostTicks = 30;
            state.lastFireworkIsOffHand = isOffHandLaunch;
        }

        if (!isFallFlying) {
            state.fireworkBoostTicks = 0;
        }

        state.lastMainItem = curMain.getItem();
        state.lastMainCount = curMain.getCount();
        state.lastOffItem = curOff.getItem();
        state.lastOffCount = curOff.getCount();
        state.lastRightSwing = rightSwing;
        state.lastLeftSwing = leftSwing;
        state.lastSpeed = speed;

        if (isFallFlying && state.fireworkBoostTicks > 0) {
            --state.fireworkBoostTicks;
            float yaw = entity != null ? entity.getHeadYaw() : (replay.keyframes != null ? replay.keyframes.yaw.interpolate(replayTick, 0.0).floatValue() : 0.0f);
            float pitch = entity != null ? entity.getPitch() : (replay.keyframes != null ? replay.keyframes.pitch.interpolate(replayTick, 0.0).floatValue() : 0.0f);
            float radPitch = -pitch * ((float) Math.PI / 180.0f);
            float radYaw = -yaw * ((float) Math.PI / 180.0f);

            boolean isRightHanded = client != null && client.options != null && client.options.getMainArm() != null
                    ? client.options.getMainArm().getValue() == Arm.RIGHT
                    : true;
            boolean isLeftArm = isRightHanded ? state.lastFireworkIsOffHand : !state.lastFireworkIsOffHand;

            double armOffsetX = isLeftArm ? 0.52 : -0.52;
            double armOffsetY = 0.08;
            double armOffsetZ = -0.25;
            double jitterX = (RANDOM.nextDouble() - 0.5) * 0.04;
            double jitterY = (RANDOM.nextDouble() - 0.5) * 0.04;
            double jitterZ = (RANDOM.nextDouble() - 0.5) * 0.04;

            Vec3d trailOffset = new Vec3d(armOffsetX + jitterX, armOffsetY + jitterY, armOffsetZ + jitterZ)
                    .rotateX(radPitch)
                    .rotateY(radYaw);
            Vec3d pos = origin.add(0.0, height * 0.5, 0.0).add(trailOffset);

            for (int p = 0; p < 2; ++p) {
                client.particleManager.addParticle(
                        ParticleTypes.FIREWORK,
                        pos.x, pos.y, pos.z,
                        (RANDOM.nextDouble() - 0.5) * 0.03,
                        (RANDOM.nextDouble() - 0.5) * 0.03,
                        (RANDOM.nextDouble() - 0.5) * 0.03
                );
            }
        }
    }

    private static void emitFlameParticles(MinecraftClient client, Vec3d origin, float width, float height) {
        for (int i = 0; i < 2; ++i) {
            Vec3d pos = pointInActorAabb(origin, width, height, RANDOM);
            client.particleManager.addParticle(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 0.0, 0.02, 0.0);
            if (!RANDOM.nextBoolean()) {
                continue;
            }
            client.particleManager.addParticle(ParticleTypes.SMOKE, pos.x, pos.y, pos.z, 0.0, 0.05, 0.0);
        }
    }

    private static void emitStatusEffectParticles(MinecraftClient client, Vec3d origin, float width, float height) {
        if (RANDOM.nextInt(3) == 0) {
            Vec3d pos = pointInActorAabb(origin, width, height, RANDOM);
            client.particleManager.addParticle(ParticleTypes.ENTITY_EFFECT, pos.x, pos.y, pos.z, 0.4, 0.8, 1.0);
        }
    }

    private static void emitTotem(MinecraftClient client, Vec3d origin, float width, float height, ScreenEffectPovActionClip clip, float localTick) {
        boolean particles = !clip.totemParticles.isEmpty() && clip.totemParticles.interpolate(localTick);
        if (!particles) {
            clip.lastTotemParticleTick = Integer.MIN_VALUE;
            return;
        }
        int curTick = (int) localTick;
        if (curTick < 0 || clip.lastTotemParticleTick == curTick) {
            return;
        }
        clip.lastTotemParticleTick = curTick;

        for (int i = 0; i < 16; ++i) {
            double d = RANDOM.nextFloat() * 2.0f - 1.0f;
            double e = RANDOM.nextFloat() * 2.0f - 1.0f;
            double f = RANDOM.nextFloat() * 2.0f - 1.0f;
            if (d * d + e * e + f * f > 1.0) {
                continue;
            }
            double px = origin.x + d / 4.0 * width;
            double py = origin.y + (0.5 + e / 4.0) * height;
            double pz = origin.z + f / 4.0 * width;
            client.particleManager.addParticle(ParticleTypes.TOTEM_OF_UNDYING, px, py, pz, d, e + 0.2, f);
        }
    }

    private static void emitEatingParticles(MinecraftClient client, Vec3d origin, float width, float height, IEntity entity, Replay replay, float replayTick, RecordedHandData handData) {
        int wholeTick = (int) Math.floor(replayTick);
        ItemStack itemToUse = handData.activeItem.interpolate((float) wholeTick, ItemStack.EMPTY);
        if ((itemToUse == null || itemToUse.isEmpty() || itemToUse.isOf(Items.AIR)) && replay != null && replay.keyframes != null) {
            ItemStack held = replay.keyframes.getMainHandStack(replayTick);
            if (held == null || held.isEmpty() || held.isOf(Items.AIR)) {
                held = replay.keyframes.offHand.interpolate(replayTick, ItemStack.EMPTY);
            }
            if (held != null && !held.isEmpty() && !held.isOf(Items.AIR)) {
                itemToUse = held;
            }
        }
        if (itemToUse == null || itemToUse.isEmpty() || itemToUse.isOf(Items.AIR)) {
            return;
        }

        UseAction useAction = itemToUse.getUseAction();
        if (useAction != UseAction.EAT && useAction != UseAction.DRINK) {
            return;
        }

        ItemStackParticleEffect effect = new ItemStackParticleEffect(ParticleTypes.ITEM, itemToUse);
        float yaw = entity != null ? entity.getHeadYaw() : (replay != null && replay.keyframes != null ? replay.keyframes.yaw.interpolate(replayTick, 0.0).floatValue() : 0.0f);
        float pitch = entity != null ? entity.getPitch() : (replay != null && replay.keyframes != null ? replay.keyframes.pitch.interpolate(replayTick, 0.0).floatValue() : 0.0f);
        float radPitch = -pitch * ((float) Math.PI / 180.0f);
        float radYaw = -yaw * ((float) Math.PI / 180.0f);

        int count = 1 + RANDOM.nextInt(3);
        for (int i = 0; i < count; ++i) {
            Vec3d vel = new Vec3d((RANDOM.nextFloat() - 0.5) * 0.1, RANDOM.nextFloat() * 0.1 + 0.1, 0.0)
                    .rotateX(radPitch)
                    .rotateY(radYaw);
            double d = -RANDOM.nextFloat() * 0.4 - 0.2;
            Vec3d offset = new Vec3d((RANDOM.nextFloat() - 0.5) * 0.3, d, 0.6)
                    .rotateX(radPitch)
                    .rotateY(radYaw);
            Vec3d pos = origin.add(0.0, height * 0.85, 0.0).add(offset);
            client.particleManager.addParticle(effect, pos.x, pos.y, pos.z, vel.x, vel.y + 0.05, vel.z);
        }
    }

    private static Vec3d pointInActorAabb(Vec3d origin, float width, float height, Random random) {
        return origin.add((random.nextDouble() - 0.5) * width, random.nextDouble() * height, (random.nextDouble() - 0.5) * width);
    }

    private static Vec3d lerpPos(IEntity entity, float tickDelta) {
        return new Vec3d(
                Lerps.lerp(entity.getPrevX(), entity.getX(), tickDelta),
                Lerps.lerp(entity.getPrevY(), entity.getY(), tickDelta),
                Lerps.lerp(entity.getPrevZ(), entity.getZ(), tickDelta)
        );
    }

    private static float width(IEntity entity) {
        if (entity instanceof MCEntity mc) {
            Entity mcEntity = mc.getMcEntity();
            if (mcEntity instanceof LivingEntity living) {
                return living.getWidth();
            }
        }
        return 0.6f;
    }

    private static float height(IEntity entity) {
        if (entity instanceof MCEntity mc) {
            Entity mcEntity = mc.getMcEntity();
            if (mcEntity instanceof LivingEntity living) {
                return living.getHeight();
            }
        }
        return 1.8f;
    }

    private static BaseFilmController activeWorldController() {
        List<BaseFilmController> controllers = ((FilmsPovAccess) BBSModClient.getFilms()).bbsPov$getControllers();
        if (controllers == null || controllers.isEmpty()) {
            return null;
        }
        for (int i = controllers.size() - 1; i >= 0; --i) {
            BaseFilmController controller = controllers.get(i);
            if (controller == null || controller.hasFinished()) {
                continue;
            }
            return controller;
        }
        return null;
    }

    private static final class ParticleMotionState {
        double lastX;
        double lastY;
        double lastZ;
        boolean lastInWater;
        double verticalVelocity;
        int lastTick = Integer.MIN_VALUE;
        float lastRightSwing = 0.0f;
        float lastLeftSwing = 0.0f;
        double lastSpeed = 0.0;
        int lastFireworkLaunchTick = -1000;
        int fireworkBoostTicks = 0;
        boolean lastFireworkIsOffHand = false;
        Item lastMainItem = Items.AIR;
        int lastMainCount = 0;
        Item lastOffItem = Items.AIR;
        int lastOffCount = 0;
        double lastOriginX = Double.NaN;
        double lastOriginY = Double.NaN;
        double lastOriginZ = Double.NaN;

        void reset(Vec3d origin, int tick) {
            this.lastX = origin.x;
            this.lastY = origin.y;
            this.lastZ = origin.z;
            this.lastInWater = false;
            this.verticalVelocity = 0.0;
            this.lastTick = tick;
            this.lastRightSwing = 0.0f;
            this.lastLeftSwing = 0.0f;
            this.lastSpeed = 0.0;
            this.lastOriginX = Double.NaN;
            this.lastOriginY = Double.NaN;
            this.lastOriginZ = Double.NaN;
            this.lastFireworkLaunchTick = -1000;
            this.fireworkBoostTicks = 0;
            this.lastFireworkIsOffHand = false;
            this.lastMainItem = Items.AIR;
            this.lastMainCount = 0;
            this.lastOffItem = Items.AIR;
            this.lastOffCount = 0;
        }
    }
}
