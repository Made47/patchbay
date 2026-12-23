package pl.geesio.patchbay.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import pl.geesio.patchbay.cabinet.CabinetMenu;
import pl.geesio.patchbay.platform.Message;
import pl.geesio.patchbay.rule.Rule;

import java.util.List;

/** Klient -> serwer: nowa lista reguł. {@code revision} to wersja, na podstawie której powstała. */
public record SaveRulesPayload(int containerId, int revision, List<Rule> rules) implements Message {
    static SaveRulesPayload read(FriendlyByteBuf buffer) {
        return new SaveRulesPayload(buffer.readVarInt(), buffer.readVarInt(), Rule.readList(buffer));
    }

    @Override
    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(containerId);
        buffer.writeVarInt(revision);
        Rule.writeList(buffer, rules);
    }

    @Override
    public boolean toServer() {
        return true;
    }

    @Override
    public void handle(Player player) {
        ModNetwork.withMenu(player, CabinetMenu.class, containerId, menu -> menu.saveRules(revision, rules));
    }
}
