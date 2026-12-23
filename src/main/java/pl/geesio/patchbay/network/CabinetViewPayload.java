package pl.geesio.patchbay.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import pl.geesio.patchbay.cabinet.CabinetView;
import pl.geesio.patchbay.cabinet.LinkedMenu;
import pl.geesio.patchbay.platform.Message;

/** Serwer -> klient: aktualny stan szafy, z której korzysta otwarte okno. {@code reset} cofa zmiany, których serwer nie przyjął. */
public record CabinetViewPayload(int containerId, boolean reset, CabinetView view) implements Message {
    static CabinetViewPayload read(FriendlyByteBuf buffer) {
        return new CabinetViewPayload(buffer.readVarInt(), buffer.readBoolean(), CabinetView.read(buffer));
    }

    @Override
    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(containerId);
        buffer.writeBoolean(reset);
        view.write(buffer);
    }

    @Override
    public boolean toServer() {
        return false;
    }

    @Override
    public void handle(Player player) {
        ModNetwork.withMenu(player, LinkedMenu.class, containerId, menu -> {
            // starszy widok cofnąłby na chwilę zmianę, którą klient już pokazuje
            if (reset || view.revision() >= menu.getView().revision()) {
                menu.setView(view);
            }
        });
    }
}
