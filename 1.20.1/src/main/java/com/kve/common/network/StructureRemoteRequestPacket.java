package com.kve.common.network;

import com.kve.common.structure.StructureNbtIO;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client -> Server. Sent by {@code StructureEditorScreen#doLoad} only as a fallback, when
 * {@link StructureNbtIO#loadEffective} failed locally: no kubejs override AND no integrated server to
 * read {@code PackType.SERVER_DATA} from (a remote/dedicated server). The server has that resource
 * manager, so it reads the raw bytes and answers with a {@link StructureRemoteResponsePacket}.
 * <p>
 * Read-only, so it is gated the same way as {@link StructureNbtIO#loadEffective}.
 */
public class StructureRemoteRequestPacket {

    /** Echoed back in the response so the client can tell a stale reply from the one it's waiting for. */
    public final int requestId;
    public final String id;

    public StructureRemoteRequestPacket(int requestId, String id) {
        this.requestId = requestId;
        this.id = id;
    }

    public static void encode(StructureRemoteRequestPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.requestId);
        buf.writeUtf(msg.id, 256);
    }

    public static StructureRemoteRequestPacket decode(FriendlyByteBuf buf) {
        return new StructureRemoteRequestPacket(buf.readVarInt(), buf.readUtf(256));
    }

    public static void handle(StructureRemoteRequestPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender == null) return;
            MinecraftServer server = sender.getServer();

            // like the other structure packets: without permission it answers empty (the client doesn't hang waiting)
            if (!com.kve.common.permission.KvePermissionManager.resolve(sender).atLeast(com.kve.common.permission.KvePermissionRole.VIEW)) {
                KVENetwork.CHANNEL.reply(new StructureRemoteResponsePacket(msg.requestId, msg.id, null), ctx);
                return;
            }

            byte[] data = null;
            try {
                ResourceLocation id = new ResourceLocation(msg.id);
                data = StructureNbtIO.readRawBytesFromServer(server, id);
            } catch (RuntimeException ignored) {
            }
            KveSplitPacket.reply(new StructureRemoteResponsePacket(msg.requestId, msg.id, data), ctx);
        });
        ctx.setPacketHandled(true);
    }
}
