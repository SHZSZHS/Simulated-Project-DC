package dev.simulated_team.simulated.util;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import dev.ryanhcode.sable.api.physics.force.ForceGroup;
import dev.ryanhcode.sable.api.physics.force.ForceGroups;
import dev.ryanhcode.sable.api.physics.force.QueuedForceGroup;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.util.SableBufferUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3d;
import org.joml.Vector3dc;


public class SimCodecUtil {

    private SimCodecUtil() {
    }

    public static void writeVector3d(final FriendlyByteBuf buf, final Vector3dc vector) {
        buf.writeDouble(vector.x());
        buf.writeDouble(vector.y());
        buf.writeDouble(vector.z());
    }

    public static Vector3d readVector3d(final FriendlyByteBuf buf) {
        return new Vector3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    public static void writeBoundingBox3d(final FriendlyByteBuf buf, final BoundingBox3d box) {
        buf.writeDouble(box.minX);
        buf.writeDouble(box.minY);
        buf.writeDouble(box.minZ);
        buf.writeDouble(box.maxX);
        buf.writeDouble(box.maxY);
        buf.writeDouble(box.maxZ);
    }

    public static BoundingBox3d readBoundingBox3d(final FriendlyByteBuf buf) {
        return new BoundingBox3d(
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    private static final byte FORCE_GROUP_NONE = 0;
    private static final byte FORCE_GROUP_BY_ID = 1;
    private static final byte FORCE_GROUP_BY_NAME = 2;

    public static void writeForceGroup(final FriendlyByteBuf buf, final ForceGroup forceGroup) {
        // 1.20.1 的注册表（Forge ForgeRegistry）按实例查键，ForceGroup 又是含 Component 的 record，
        // 所以同值副本查不到键；ForceGroupIds 保留 1.21.1 的按值语义。
        //
        // 另外，服务端的 ForceGroups.REGISTRY 偶尔拿不到条目（亡者世界实测：sable:gravity 解析不到，见
        // AERONAUTICS-PORT-PLAN.md §31），1.21.1 在那种情况下会直接抛异常把服务器带崩。这里改成永不上抛：
        // 解析不到 id 时退化成发送名字翻译键，让客户端自己去注册表里按名字找；客户端也找不到就整组跳过。
        final ResourceLocation id = ForceGroupIds.idOf(forceGroup);
        if (id != null) {
            buf.writeByte(FORCE_GROUP_BY_ID);
            buf.writeResourceLocation(id);
            return;
        }

        final String nameKey = forceGroup == null ? null : ForceGroupIds.nameKey(forceGroup);
        if (nameKey != null && !nameKey.isEmpty()) {
            ForceGroupIds.warnMissingId(forceGroup);
            buf.writeByte(FORCE_GROUP_BY_NAME);
            buf.writeUtf(nameKey);
            return;
        }

        if (forceGroup != null) {
            ForceGroupIds.warnMissingId(forceGroup);
        }
        buf.writeByte(FORCE_GROUP_NONE);
    }

    public static ForceGroup readForceGroup(final FriendlyByteBuf buf) {
        final byte kind = buf.readByte();
        if (kind == FORCE_GROUP_BY_ID) {
            final ResourceLocation id = buf.readResourceLocation();
            return ForceGroups.REGISTRY.get(id);
        }
        if (kind == FORCE_GROUP_BY_NAME) {
            return ForceGroupIds.byNameKey(buf.readUtf(256));
        }
        return null;
    }

    public static void writePointForce(final FriendlyByteBuf buf, final QueuedForceGroup.PointForce pointForce) {
        writeVector3d(buf, pointForce.point());
        writeVector3d(buf, pointForce.force());
    }

    public static QueuedForceGroup.PointForce readPointForce(final FriendlyByteBuf buf) {
        return new QueuedForceGroup.PointForce(readVector3d(buf), readVector3d(buf));
    }

    public static <T> Codec<T> withAlternative(final Codec<T> first, final Codec<T> second) {
        return new WithAlternativeButGood<>(first, second);
    }

    private record WithAlternativeButGood<T>(Codec<T> first, Codec<T> second) implements Codec<T> {
        @Override
        public <T1> DataResult<Pair<T, T1>> decode(final DynamicOps<T1> ops, final T1 input) {
            final DataResult<Pair<T, T1>> result = this.first.decode(ops, input);
            // TODO(1.20.1 port): 1.20.1 的 DataResult 没有 isSuccess()，用 result().isPresent() 等价判断
            if (result.result().isPresent()) return result;
            return this.second.decode(ops, input);
        }

        @Override
        public <T1> DataResult<T1> encode(final T input, final DynamicOps<T1> ops, final T1 prefix) {
            final DataResult<T1> result = this.first.encode(input, ops, prefix);
            if (result.result().isPresent()) return result;
            return this.second.encode(input, ops, prefix);
        }
    }
}

