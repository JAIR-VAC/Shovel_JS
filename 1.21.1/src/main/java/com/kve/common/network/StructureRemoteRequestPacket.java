package com.kve.common.network;

import com.kve.CraftEditorMod;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.kve.common.structure.StructureNbtIO;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;


/**
 * Client -> Server. Sent by {@code StructureEditorScreen#doLoad} only as a fallback, when
 * {@link StructureNbtIO#loadEffective} failed locally: no kubejs override AND no integrated server to
 * read {@code PackType.SERVER_DATA} from (a remote/dedicated server). The server has that resource
 * manager, so it reads the raw bytes and answers with a {@link StructureRemoteResponsePacket}.
 * <p>
 * Read-only, so it is gated the same way as {@link StructureNbtIO#loadEffective}.
 */
public class StructureRemoteRequestPacket implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<StructureRemoteRequestPacket> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(CraftEditorMod.MODID, "structure_remote_request"));

    public static final StreamCodec<FriendlyByteBuf, StructureRemoteRequestPacket> STREAM_CODEC =
            KvePayloadCodecs.of(StructureRemoteRequestPacket::encode, StructureRemoteRequestPacket::decode);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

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

    public static void handle(StructureRemoteRequestPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer sender = (ServerPlayer) ctx.player();
            if (sender == null) return;
            MinecraftServer server = sender.getServer();

            // like the other structure packets: without permission it answers empty (the client doesn't hang waiting)
            if (!com.kve.common.permission.KvePermissionManager.resolve(sender).atLeast(com.kve.common.permission.KvePermissionRole.VIEW)) {
                ctx.reply(new StructureRemoteResponsePacket(msg.requestId, msg.id, null));
                return;
            }

            byte[] data = null;
            try {
                ResourceLocation id = ResourceLocation.parse(msg.id);
                data = StructureNbtIO.readRawBytesFromServer(server, id);
            } catch (RuntimeException ignored) {
            }
            ctx.reply(new StructureRemoteResponsePacket(msg.requestId, msg.id, data));
        });
    }
}
