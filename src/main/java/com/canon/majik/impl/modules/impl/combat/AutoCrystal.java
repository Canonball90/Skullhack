package com.canon.majik.impl.modules.impl.combat;

import com.canon.majik.api.event.eventBus.EventListener;
import com.canon.majik.api.event.events.PacketEvent;
import com.canon.majik.api.event.events.PlayerUpdateEvent;
import com.canon.majik.api.event.events.Render3DEvent;
import com.canon.majik.api.utils.client.TColor;
import com.canon.majik.api.utils.crystal.AutoCrystalThread;
import com.canon.majik.api.utils.player.BlockUtil;
import com.canon.majik.api.utils.player.PlayerUtils;
import com.canon.majik.api.utils.player.rotation.Rotation;
import com.canon.majik.api.utils.player.rotation.RotationUtil;
import com.canon.majik.api.utils.render.RenderUtils;
import com.canon.majik.impl.modules.api.Category;
import com.canon.majik.impl.modules.api.Module;
import com.canon.majik.impl.setting.settings.BooleanSetting;
import com.canon.majik.impl.setting.settings.ColorSetting;
import com.canon.majik.impl.setting.settings.ModeSetting;
import com.canon.majik.impl.setting.settings.NumberSetting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityEnderCrystal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.network.play.client.CPacketPlayerTryUseItemOnBlock;
import net.minecraft.network.play.client.CPacketUseEntity;
import net.minecraft.network.play.server.SPacketDestroyEntities;
import net.minecraft.network.play.server.SPacketSpawnObject;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

public class AutoCrystal extends Module {

    private final NumberSetting placeRange = setting("Place Range", 5.0f, 1.0f, 6.0f);
    private final NumberSetting placeWallRange = setting("Place Wall Range", 3.0f, 1.0f, 6.0f);
    private final NumberSetting breakRange = setting("BreakRange", 5.0f, 1.0f, 6.0f);
    private final NumberSetting breakWallRange = setting("Break Wall Range", 3.0f, 1.0f, 6.0f);
    private final NumberSetting targetRange = setting("Target Range", 5.0f, 0.1f, 15.0f);
    private final NumberSetting minimumDamage = setting("Minimum Damage", 6.0f, 0.1f, 12.0f);
    private final NumberSetting maximumDamage = setting("Maximum SelfDamage", 8.0f, 0.1f, 12.0f);
    private final ModeSetting logicMode = setting("Logic", "BreakPlace", "BreakPlace", "PlaceBreak");
    private final NumberSetting placeDelay = setting("Place Delay", 0.0f, 0f, 500.0f);
    private final NumberSetting breakDelay = setting("Break Delay", 50.0f, 0f, 500.0f);
    private final ModeSetting mode = setting("Mode", "Sequential", "Sequential", "Adaptive");
    private final ModeSetting setDead = setting("Set Dead", "Set Dead", "None", "Set Dead", "Remove", "Both");
    private final BooleanSetting inhibit = setting("Inhibit", false);
    private final BooleanSetting autoSwitch = setting("AutoSwitch", true);
    private final ColorSetting color = setting("Color", new TColor(255,0,0,100));
    public static AutoCrystal instance;

    public AutoCrystal(String name, Category category) {
        super(name, category);
        instance = this;
    }
    private final Map<Integer, Long> breakMap = new ConcurrentHashMap<>();
    ArrayList<EntityEnderCrystal> crystals = new ArrayList<>();
    Rotation spoofed = new Rotation(0,0);
    private BlockPos currentPos;
    private BlockPos placedPos;
    public EntityPlayer targetPlayer;
    private long placeTime;
    private long breakTime;
    private EnumHand enumHand;

    @Override
    public void onDisable() {
        crystals.clear();
        super.onDisable();
    }

    @EventListener
    public void onUpdate(final PlayerUpdateEvent event) {
        final EntityPlayer entityPlayer = target(targetRange.getValue().floatValue());
        if (entityPlayer == null) {
            placedPos = null;
        } else {
            int crystalSlot = mc.player.getHeldItemMainhand().getItem() == Items.END_CRYSTAL ? mc.player.inventory.currentItem : -1;
            if (crystalSlot == -1) {
                for (int l = 0; l < 9; ++l) {
                    if (mc.player.inventory.getStackInSlot(l).getItem() == Items.END_CRYSTAL) {
                        crystalSlot = l;
                        break;
                    }
                }
            }

            boolean offhand = false;
            if (mc.player.getHeldItemOffhand().getItem() == Items.END_CRYSTAL) {
                offhand = true;
            } else if (crystalSlot == -1) {
                return;
            }

            if (!offhand && mc.player.inventory.currentItem != crystalSlot) {
                if (autoSwitch.getValue()) {
                    PlayerUtils.switchToSlot(crystalSlot);
                }
                return;
            }
            final BlockPos pos = pos(entityPlayer);
            currentPos = pos;
            targetPlayer = entityPlayer;
            assert pos != null;
            rotateOnly(event, new Vec3d(pos));
            if(logicMode.getValue().equalsIgnoreCase("BreakPlace")) {
                breakCrystal(entityPlayer);
                placeCrystal(pos);
            }else{
                placeCrystal(pos);
                breakCrystal(entityPlayer);
            }
        }
    }

    private void rotateOnly(PlayerUpdateEvent event, Vec3d safe) {
        spoofed = RotationUtil.facePos(safe, event, spoofed, 45);
    }

    private void rotateOnly(PlayerUpdateEvent event, Entity safe) {
        spoofed = RotationUtil.faceEntity(safe, event, spoofed, 45);
    }


    public void swingHand() {
        if (mc.player.getHeldItemMainhand().getItem().equals(Items.END_CRYSTAL)) {
            mc.player.swingArm(EnumHand.MAIN_HAND);
            enumHand = EnumHand.MAIN_HAND;
        } else if (mc.player.getHeldItemOffhand().getItem().equals(Items.END_CRYSTAL)) {
            mc.player.swingArm(EnumHand.OFF_HAND);
            enumHand = EnumHand.OFF_HAND;
        }
    }

    public void placeCrystal(BlockPos pos) {
        if (System.currentTimeMillis() - placeTime > placeDelay.getValue().floatValue()) {
            if (pos != null && enumHand != null) {
                Objects.requireNonNull(mc.getConnection()).sendPacket(new CPacketPlayerTryUseItemOnBlock(pos, EnumFacing.UP, enumHand, 0.5f, 0.5f, 0.5f));
                swingHand();
            }
            placedPos = pos;
            placeTime = System.currentTimeMillis();
        }
        if (pos == null)
            placedPos = null;
    }

    public void breakCrystal(EntityPlayer entityPlayer) {
        final EntityEnderCrystal entityEnderCrystal = crystal(entityPlayer);
        final boolean isCrystalNotListed = !inhibit.getValue() || !crystals.contains(entityEnderCrystal);
        if (System.currentTimeMillis() - breakTime > breakDelay.getValue().floatValue() && entityEnderCrystal != null && isCrystalNotListed) {
            crystals.add(entityEnderCrystal);
            Objects.requireNonNull(mc.getConnection()).sendPacket(new CPacketUseEntity(entityEnderCrystal));
            swingHand();
            handleSetDead(entityEnderCrystal);
        }
        breakTime = System.currentTimeMillis();
        try {
            assert entityEnderCrystal != null;
            breakMap.put(entityEnderCrystal.getEntityId(), System.currentTimeMillis());
        } catch (Exception ignored) {
        }
    }

    @EventListener
    public void onRender(Render3DEvent event){
        if(currentPos != null){
            RenderUtils.renderBox(new AxisAlignedBB(currentPos), true, true, color.getValue());
        }
    }


    @EventListener
    public void onPacketReceive(PacketEvent.Receive event) {
        if (event.getPacket() instanceof SPacketSpawnObject && mode.getValue().equals("Adaptive")) {
            SPacketSpawnObject packet = (SPacketSpawnObject) event.getPacket();
            if (packet.getType() != 51 || !(mc.world.getEntityByID(packet.getEntityID()) instanceof EntityEnderCrystal))
                return;
            EntityEnderCrystal crystal = (EntityEnderCrystal) mc.world.getEntityByID(packet.getEntityID());
            if (crystal == null)
                return;
            final EntityPlayer entityPlayer = target(targetRange.getValue().floatValue());
            if (entityPlayer == null)
                return;
            final float selfDamage = BlockUtil.calculateEntityDamage(crystal, mc.player);
            if (selfDamage > maximumDamage.getValue().floatValue()) {
                return;
            }
            final float enemyDamage = BlockUtil.calculateEntityDamage(crystal, entityPlayer);
            if (enemyDamage < minimumDamage.getValue().floatValue()) {
                return;
            }
            if (selfDamage > mc.player.getHealth() + mc.player.getAbsorptionAmount()) {
                return;
            }
            Objects.requireNonNull(mc.getConnection()).sendPacket(new CPacketUseEntity(crystal));
            swingHand();
            handleSetDead(crystal);
            breakTime = System.currentTimeMillis();
            try {
                breakMap.put(crystal.getEntityId(), System.currentTimeMillis());
            } catch (Exception ignored) {
            }
        }
        if (event.getPacket() instanceof SPacketDestroyEntities) {
            SPacketDestroyEntities packet = (SPacketDestroyEntities) event.getPacket();
            for (int id : packet.getEntityIDs()) {
                try {
                    if (breakMap.containsKey(id) && breakMap.get(id) > 1500) {
                        breakMap.remove(id);
                        continue;
                    }
                    if (!breakMap.containsKey(id)) continue;
                    mc.world.removeEntityFromWorld(id);
                } catch (Exception ignored) {
                }
            }
        }
    }

    @EventListener
    public void onPacketSend(PacketEvent.Send event) {
        if (event.getPacket() instanceof CPacketPlayerTryUseItemOnBlock && mode.getValue().equals("Adaptive")) {
            CPacketPlayerTryUseItemOnBlock placePacket = (CPacketPlayerTryUseItemOnBlock) event.getPacket();
            if (placePacket.getPos().equals(currentPos) && getCrystal(currentPos) != null) {
                breakCrystal(targetPlayer);
            }
            if (event.getPacket() instanceof CPacketUseEntity && mode.getValue().equals("Adaptive")) {
                CPacketUseEntity breakPacket = (CPacketUseEntity) event.getPacket();
                if (breakPacket.getEntityFromWorld(mc.world) instanceof EntityEnderCrystal && breakPacket.getAction().equals(CPacketUseEntity.Action.ATTACK)) {
                    placeCrystal(currentPos);
                }
            }
        }
    }

    public EntityEnderCrystal getCrystal(BlockPos pos) {
        if (mc.player == null || mc.world == null) {
            return null;
        }
        java.util.List<Entity> entities = mc.world.getEntitiesWithinAABB(Entity.class, new AxisAlignedBB(pos));
        for (Entity entity : entities) {
            if (entity instanceof EntityEnderCrystal) {
                return (EntityEnderCrystal) entity;
            }
        }
        return null;
    }

    private void handleSetDead(EntityEnderCrystal crystal) {
        mc.getConnection().sendPacket(new CPacketUseEntity(crystal));
        if (setDead.getValue().equals("Set Dead") || setDead.getValue().equals("Both"))
            crystal.setDead();
        if (setDead.getValue().equals("Remove") || setDead.getValue().equals("Both"))
            mc.world.removeEntity(crystal);
    }

    private EntityEnderCrystal crystal(final EntityPlayer entityPlayer) {
        final TreeMap<Float, EntityEnderCrystal> map = new TreeMap<>();

        mc.world.loadedEntityList.stream().filter(entity -> entity instanceof EntityEnderCrystal && !(mc.player.getDistance(entity) > breakRange(entity))).map(entity -> (EntityEnderCrystal) entity).forEach(entityEnderCrystal -> {
            final float selfDamage = BlockUtil.calculateEntityDamage(entityEnderCrystal, mc.player);
            if (selfDamage > maximumDamage.getValue().floatValue()) {
                return;
            }
            final float enemyDamage = BlockUtil.calculateEntityDamage(entityEnderCrystal, entityPlayer);
            if (enemyDamage < minimumDamage.getValue().floatValue()) {
                return;
            }
            final float damage = enemyDamage - selfDamage;
            if (selfDamage > mc.player.getHealth() + mc.player.getAbsorptionAmount()) {
                return;
            }
            map.put(damage, entityEnderCrystal);
        });

        if (!map.isEmpty()) {
            return map.lastEntry().getValue();
        }

        return null;
    }

    private float breakRange(Entity entity) {
        if (mc.player.canEntityBeSeen(entity))
            return breakRange.getValue().floatValue();
        return breakWallRange.getValue().floatValue();
    }

    private BlockPos pos(final EntityPlayer entityPlayer) {
        final TreeMap<Float, BlockPos> map = new TreeMap<>();

        BlockUtil.getBlocksInRadius(targetRange.getValue().floatValue()).stream().filter(BlockUtil::valid).forEach(pos -> {
            AutoCrystalThread.start(targetRange.getValue().floatValue(),true);
            if (mc.world.rayTraceBlocks(mc.player.getPositionVector().add(0, mc.player.eyeHeight, 0), new Vec3d(pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5), false, true, false) != null) {
                if (mc.player.getDistance(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > placeWallRange.getValue().floatValue())
                    return;
            }
            if (Math.sqrt(mc.player.getDistanceSq(pos)) > placeRange.getValue().floatValue()) {
                return;
            }
            if (!mc.world.getEntitiesWithinAABB(EntityPlayer.class, new AxisAlignedBB(new BlockPos(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5))).isEmpty()) {
                return;
            }
            final float selfDamage = BlockUtil.calculatePosDamage(pos, mc.player);
            if (selfDamage > maximumDamage.getValue().floatValue()) {
                return;
            }
            final float enemyDamage = BlockUtil.calculatePosDamage(pos, entityPlayer);
            if (enemyDamage < minimumDamage.getValue().floatValue()) {
                return;
            }
            final float damage = enemyDamage - selfDamage;
            if (selfDamage > mc.player.getHealth() + mc.player.getAbsorptionAmount()) {
                return;
            }
            map.put(damage, pos);
        });

        if (!map.isEmpty()) {
            return map.lastEntry().getValue();
        }

        return null;
    }

    private EntityPlayer target(final float range) {
        final TreeMap<Float, EntityPlayer> map = new TreeMap<>();
        mc.world.playerEntities.stream().filter(e -> !e.equals(mc.player) && !e.isDead).forEach(entityPlayer -> {
            if (entityPlayer.getHealth() <= 0)
                return;
            final float distance = entityPlayer.getDistance(mc.player);
            if (distance < range) {
                map.put(distance, entityPlayer);
            }
        });
        if (!map.isEmpty()) {
            return map.firstEntry().getValue();
        }
        return null;
    }
}
