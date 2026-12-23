package pl.geesio.patchbay.platform.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** Osobna klasa, żeby serwer nie musiał ładować kodu klienta. */
public final class ClientPlayer {
    private ClientPlayer() {}

    public static Player get() {
        return Minecraft.getInstance().player;
    }
}
