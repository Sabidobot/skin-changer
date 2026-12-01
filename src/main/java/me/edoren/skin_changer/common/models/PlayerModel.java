package me.edoren.skin_changer.common.models;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.UUIDUtil;
import org.apache.commons.lang3.StringUtils;

import java.util.Locale;
import java.util.UUID;

public class PlayerModel {
    private final String name; // Player Name
    private final String uuid; // Player UUID

    public PlayerModel(GameProfile profile) {
        // authlib 7+: GameProfile is a record (name(), id())
        this.name = profile.name();
        UUID id = profile.id();
        this.uuid = id != null ? id.toString() : null;
    }

    public PlayerModel(String name, String uuid) {
        if (StringUtils.isBlank(uuid) && StringUtils.isBlank(name)) {
            throw new IllegalArgumentException("Name and UUID cannot both be blank");
        }
        this.name = StringUtils.isBlank(name) ? null : name;
        this.uuid = StringUtils.isBlank(uuid) ? null : uuid;
    }

    public String getName() {
        return name;
    }

    public String getId() {
        return uuid;
    }

    @Override
    public int hashCode() {
        if (name != null) {
            return name.toLowerCase(Locale.ROOT).hashCode();
        } else {
            return uuid.toLowerCase(Locale.ROOT).hashCode();
        }
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null || this.getClass() != obj.getClass())
            return false;
        PlayerModel other = (PlayerModel) obj;
        return (this.uuid != null && this.uuid.equalsIgnoreCase(other.uuid))
            || (this.name != null && this.name.equalsIgnoreCase(other.name));
    }

    @Override
    public String toString() {
        return String.format("%s[%s]", name, uuid);
    }

    public GameProfile toGameProfile() {
        UUID id;
        try {
            id = uuid != null ? UUID.fromString(uuid) : null;
        } catch (IllegalArgumentException e) {
            id = null;
        }
        if (id == null) {
            // Same scheme the vanilla server uses for offline-mode players
            id = UUIDUtil.createOfflinePlayerUUID(name != null ? name : "");
        }
        return new GameProfile(id, name != null ? name : "");
    }
}
