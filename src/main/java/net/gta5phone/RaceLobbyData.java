package net.gta5phone;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.util.Identifier;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class RaceLobbyData {
    public static final int MAX_PLAYERS = 16;

    private static final String[] TEST_PLAYER_NAMES = new String[]{
            "SBRM13",
            "сьюзи",
            "ChapaClutch",
            "бульбенко",
            "филяндра",
            "rigo",
            "Gasvvv",
            "Вяч",
            "Ryto0",
            "BARVIKHA",
            "Мазелв",
            "SORRELL",
            "asperlove",
            "цитрус Реакци...",
            "shina chuvak"
    };

    public static final SkinTextures STEVE_SKIN = new SkinTextures(
            Identifier.ofVanilla("textures/entity/player/wide/steve.png"),
            null,
            null,
            null,
            SkinTextures.Model.WIDE,
            true
    );

    public record LobbyPlayer(UUID uuid, String name, SkinTextures skinTextures, boolean host) {
    }

    private static final Map<UUID, LobbyPlayer> LOBBY_PLAYERS = new LinkedHashMap<>();
    private static final Set<UUID> INVITED_PLAYERS = new LinkedHashSet<>();

    private static final Map<UUID, LobbyPlayer> TEST_LOBBY_PLAYERS = new LinkedHashMap<>();
    private static final Set<UUID> TEST_INVITED_PLAYERS = new LinkedHashSet<>();
    private static final List<LobbyPlayer> TEST_SERVER_PLAYERS = buildTestPlayers();

    private RaceLobbyData() {
    }

    private static List<LobbyPlayer> buildTestPlayers() {
        List<LobbyPlayer> list = new ArrayList<>(TEST_PLAYER_NAMES.length);
        for (int i = 0; i < TEST_PLAYER_NAMES.length; i++) {
            String name = TEST_PLAYER_NAMES[i];
            UUID uuid = UUID.nameUUIDFromBytes(("gta5phone_test_" + i + "_" + name).getBytes(StandardCharsets.UTF_8));
            list.add(new LobbyPlayer(uuid, name, STEVE_SKIN, false));
        }
        return Collections.unmodifiableList(list);
    }

    private static Map<UUID, LobbyPlayer> lobbyMap(boolean testMode) {
        return testMode ? TEST_LOBBY_PLAYERS : LOBBY_PLAYERS;
    }

    private static Set<UUID> invitedSet(boolean testMode) {
        return testMode ? TEST_INVITED_PLAYERS : INVITED_PLAYERS;
    }

    public static void ensureHost(MinecraftClient client, boolean testMode) {
        if (client == null || client.player == null) {
            return;
        }
        ClientPlayerEntity player = client.player;
        UUID id = player.getUuid();
        String name = player.getName().getString();
        SkinTextures skin = resolveSkin(client, id, player.getSkinTextures());

        Map<UUID, LobbyPlayer> map = lobbyMap(testMode);
        if (map.isEmpty()) {
            map.put(id, new LobbyPlayer(id, name, skin, true));
        } else if (map.containsKey(id)) {
            LobbyPlayer existing = map.get(id);
            map.put(id, new LobbyPlayer(id, name, skin, existing.host()));
        } else {
            map.put(id, new LobbyPlayer(id, name, skin, false));
        }
    }

    public static List<LobbyPlayer> getLobbyPlayers(boolean testMode) {
        return new ArrayList<>(lobbyMap(testMode).values());
    }

    public static void addLobbyPlayer(LobbyPlayer player, boolean testMode) {
        if (player == null) {
            return;
        }
        Map<UUID, LobbyPlayer> map = lobbyMap(testMode);
        if (!map.containsKey(player.uuid()) && map.size() < MAX_PLAYERS) {
            map.put(player.uuid(), player);
        }
    }

    public static void invitePlayer(UUID uuid, boolean testMode) {
        if (uuid != null) {
            invitedSet(testMode).add(uuid);
        }
    }

    public static boolean isInvited(UUID uuid, boolean testMode) {
        return uuid != null && invitedSet(testMode).contains(uuid);
    }

    public static Set<UUID> getInvitedPlayers(boolean testMode) {
        return Collections.unmodifiableSet(invitedSet(testMode));
    }

    public static List<LobbyPlayer> getServerPlayers(MinecraftClient client, boolean testMode) {
        if (testMode) {
            return new ArrayList<>(TEST_SERVER_PLAYERS);
        }

        List<LobbyPlayer> result = new ArrayList<>();
        if (client == null) {
            return result;
        }

        UUID selfId = (client.player != null) ? client.player.getUuid() : null;
        ClientPlayNetworkHandler handler = client.getNetworkHandler();
        if (handler != null) {
            for (PlayerListEntry entry : handler.getPlayerList()) {
                if (entry == null || entry.getProfile() == null) {
                    continue;
                }
                UUID uuid = entry.getProfile().getId();
                String name = entry.getProfile().getName();
                if (uuid == null || name == null || name.isBlank()) {
                    continue;
                }
                SkinTextures skin = entry.getSkinTextures();
                if (skin == null) {
                    skin = DefaultSkinHelper.getSkinTextures(uuid);
                }
                boolean isHost = uuid.equals(selfId);
                result.add(new LobbyPlayer(uuid, name, skin, isHost));
            }
        }

        if (result.isEmpty() && client.player != null) {
            UUID uuid = client.player.getUuid();
            result.add(new LobbyPlayer(
                    uuid,
                    client.player.getName().getString(),
                    resolveSkin(client, uuid, client.player.getSkinTextures()),
                    true
            ));
        }

        result.sort(Comparator.comparing(p -> p.name().toLowerCase()));
        return result;
    }

    public static SkinTextures resolveSkin(MinecraftClient client, UUID uuid, SkinTextures fallback) {
        if (client != null && client.getNetworkHandler() != null && uuid != null) {
            PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(uuid);
            if (entry != null && entry.getSkinTextures() != null) {
                return entry.getSkinTextures();
            }
        }
        if (fallback != null) {
            return fallback;
        }
        return DefaultSkinHelper.getSkinTextures(uuid != null ? uuid : UUID.randomUUID());
    }
}
