package pl.geesio.patchbay.platform;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;

/** Pakiet sieciowy. Rejestracja razem z odczytem: {@link Network#register}. */
public interface Message {
    /** Kierunek. Wiadomość odebrana po niewłaściwej stronie zostaje zignorowana. */
    boolean toServer();

    void write(FriendlyByteBuf buffer);

    /** Działa w głównym wątku. */
    void handle(Player player);
}
