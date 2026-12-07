package com.sevensins.cosmetics.client.fx;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.SkinTextures;

import java.util.UUID;

/**
 * A client-only visual copy of a player that the kill/death animation can move around freely.
 * It never ticks (no AI, physics, sounds) - the animation drives position/rotation directly,
 * and it is never sent to or from the server.
 */
public class GhostPlayerEntity extends OtherClientPlayerEntity {
    private final UUID owner;
    private final SkinTextures skin;

    public GhostPlayerEntity(ClientWorld world, GameProfile profile, UUID owner, SkinTextures skin) {
        super(world, profile);
        this.owner = owner;
        this.skin = skin;
        this.noClip = true;
        this.setNoGravity(true);
    }

    public UUID ownerUuid() {
        return owner;
    }

    @Override
    public SkinTextures getSkinTextures() {
        return skin != null ? skin : super.getSkinTextures();
    }

    @Override
    public void tick() {
        // Driven by the animation, not by vanilla logic.
    }

    @Override
    protected void updatePose() {
        // Pose is set explicitly by the animation.
    }

    /** Move to a position with render interpolation from the previous one. */
    public void moveTo(double x, double y, double z, float yaw) {
        this.lastRenderX = this.getX();
        this.lastRenderY = this.getY();
        this.lastRenderZ = this.getZ();
        this.lastYaw = this.getYaw();
        this.lastBodyYaw = this.getBodyYaw();
        this.lastHeadYaw = this.getHeadYaw();
        this.setPosition(x, y, z);
        this.setYaw(yaw);
        this.setBodyYaw(yaw);
        this.setHeadYaw(yaw);
        this.age++;
    }

    public void setGhostPose(EntityPose pose) {
        this.setPose(pose);
    }
}
