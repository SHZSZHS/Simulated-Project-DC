package dev.simulated_team.simulated.content.entities.diagram;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.ryanhcode.sable.api.physics.force.ForceGroups;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.util.SimCodecUtil;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public class DiagramConfig {

    public static final Codec<DiagramConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.list(ResourceLocation.CODEC).fieldOf("enabled_force_groups").forGetter(DiagramConfig::enabledForceGroups),
            Codec.BOOL.fieldOf("display_center_of_mass").forGetter(DiagramConfig::displayCenterOfMass),
            Codec.BOOL.fieldOf("merge_forces").forGetter(DiagramConfig::mergeForces),
            Codec.DOUBLE.fieldOf("yaw").forGetter(DiagramConfig::yaw),
            Codec.DOUBLE.fieldOf("pitch").forGetter(DiagramConfig::pitch),
            NoteConfigs.NOTE_CONFIG_CODEC.fieldOf("note").forGetter(DiagramConfig::getNoteConfigs)
    ).apply(instance, DiagramConfig::new));

    public void write(final FriendlyByteBuf buf) {
        int written = 0;
        for (final ResourceLocation group : this.enabledForceGroups) {
            if (group != null) {
                written++;
            }
        }
        // 1.20.1 的注册表按实例查键，历史上可能已经往配置里写进过 null（见 ForceGroupIds），
        // 这里把 null 过滤掉，避免一个坏条目让整个配置包编码崩溃。
        if (written != this.enabledForceGroups.size()) {
            Simulated.LOGGER.warn("Dropping {} unset force group ids while saving a contraption diagram config",
                    this.enabledForceGroups.size() - written);
        }
        buf.writeVarInt(written);
        for (final ResourceLocation group : this.enabledForceGroups) {
            if (group != null) {
                buf.writeResourceLocation(group);
            }
        }
        buf.writeBoolean(this.displayCenterOfMass);
        buf.writeBoolean(this.mergeForces);
        buf.writeDouble(this.yaw);
        buf.writeDouble(this.pitch);
        this.noteConfig.write(buf);
    }

    public static DiagramConfig read(final FriendlyByteBuf buf) {
        final int groupCount = buf.readVarInt();
        if (groupCount < 0 || groupCount > 4096) {
            throw new IllegalArgumentException("Invalid diagram force-group count: " + groupCount);
        }
        final List<ResourceLocation> groups = new ObjectArrayList<>(groupCount);
        for (int i = 0; i < groupCount; i++) {
            groups.add(buf.readResourceLocation());
        }
        final boolean displayCenterOfMass = buf.readBoolean();
        final boolean mergeForces = buf.readBoolean();
        final double yaw = buf.readDouble();
        final double pitch = buf.readDouble();
        return new DiagramConfig(groups, displayCenterOfMass, mergeForces, yaw, pitch, NoteConfigs.read(buf));
    }

    private final List<ResourceLocation> enabledForceGroups;
    private boolean displayCenterOfMass;
    private boolean mergeForces;
    private double yaw;
    private double pitch;

    private final NoteConfigs noteConfig;

    public static DiagramConfig makeDefault(final DiagramEntity entity) {
        final ObjectList<ResourceLocation> enabledForceGroups = new ObjectArrayList<>();

        for (final ResourceLocation groupId : ForceGroups.REGISTRY.keySet()) {
            if (ForceGroups.REGISTRY.get(groupId).defaultDisplayed())
                enabledForceGroups.add(groupId);
        }

        final NoteConfigs noteConfig = new NoteConfigs(new BoundingBox3d(), -entity.getYRot(), entity.getXRot(), false);
        return new DiagramConfig(enabledForceGroups, false, false, -entity.getYRot(), entity.getXRot(), noteConfig);
    }

    public DiagramConfig(final List<ResourceLocation> enabledForceGroups,
                         final boolean displayCenterOfMass,
                         final boolean mergeForces,
                         final double yaw,
                         final double pitch,
                         final NoteConfigs noteConfig) {
        this.enabledForceGroups = enabledForceGroups;
        this.displayCenterOfMass = displayCenterOfMass;
        this.mergeForces = mergeForces;
        this.yaw = yaw;
        this.pitch = pitch;

        this.noteConfig = noteConfig;
    }

    public List<ResourceLocation> enabledForceGroups() {
        return this.enabledForceGroups;
    }

    public boolean displayCenterOfMass() {
        return this.displayCenterOfMass;
    }

    public boolean mergeForces() {
        return this.mergeForces;
    }

    public double yaw() {
        return this.yaw;
    }

    public double pitch() {
        return this.pitch;
    }

    public void setDisplayCenterOfMass(final boolean displayCenterOfMass) {
        this.displayCenterOfMass = displayCenterOfMass;
    }

    public void setMergeForces(final boolean mergeForces) {
        this.mergeForces = mergeForces;
    }

    public void setYaw(final double yaw) {
        this.yaw = yaw;
    }

    public void setPitch(final double pitch) {
        this.pitch = pitch;
    }

    public NoteConfigs getNoteConfigs() {
        return this.noteConfig;
    }

    public static final class NoteConfigs {
        public static final Codec<NoteConfigs> NOTE_CONFIG_CODEC = RecordCodecBuilder.create(i ->
                i.group(BoundingBox3d.CODEC.fieldOf("note_scope").forGetter(NoteConfigs::getNoteScope),
                        Codec.DOUBLE.fieldOf("note_yaw").forGetter(NoteConfigs::getNoteYaw),
                        Codec.DOUBLE.fieldOf("note_pitch").forGetter(NoteConfigs::getNotePitch),
                        Codec.BOOL.fieldOf("note_active").forGetter(NoteConfigs::isActive)
                ).apply(i, NoteConfigs::new));

        public void write(final FriendlyByteBuf buf) {
            SimCodecUtil.writeBoundingBox3d(buf, this.noteScope);
            buf.writeDouble(this.noteYaw);
            buf.writeDouble(this.notePitch);
            buf.writeBoolean(this.active);
        }

        public static NoteConfigs read(final FriendlyByteBuf buf) {
            return new NoteConfigs(
                    SimCodecUtil.readBoundingBox3d(buf),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readBoolean());
        }

        private final BoundingBox3d noteScope;
        private double noteYaw;
        private double notePitch;
        private boolean active;

        public NoteConfigs(final BoundingBox3d noteScope, final double noteYaw, final double notePitch, final boolean active) {
            this.noteScope = noteScope;
            this.noteYaw = noteYaw;
            this.notePitch = notePitch;
            this.active = active;
        }

        public BoundingBox3d getNoteScope() {
            return this.noteScope;
        }

        public double getNotePitch() {
            return this.notePitch;
        }

        public double getNoteYaw() {
            return this.noteYaw;
        }

        public boolean isActive() {
            return this.active;
        }

        public void setActive(final boolean active) {
            this.active = active;
        }

        public void setNotePitch(final double notePitch) {
            this.notePitch = notePitch;
        }

        public void setNoteYaw(final double noteYaw) {
            this.noteYaw = noteYaw;
        }
    }
}


