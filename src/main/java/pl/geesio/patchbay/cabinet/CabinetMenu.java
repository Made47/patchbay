package pl.geesio.patchbay.cabinet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.registry.ModBlocks;
import pl.geesio.patchbay.registry.ModMenus;
import pl.geesio.patchbay.rule.Rule;

import java.util.List;

/** Okno szafy z edytorem reguł. */
public class CabinetMenu extends LinkedMenu {
    private final ContainerLevelAccess access;

    /** Konstruktor klienta. */
    public CabinetMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    public CabinetMenu(int id, Inventory inventory, @Nullable CabinetBlockEntity cabinet) {
        super(ModMenus.CABINET.get(), id, inventory, cabinet);
        this.access = cabinet == null ? ContainerLevelAccess.NULL
                : ContainerLevelAccess.create(cabinet.getLevel(), cabinet.getBlockPos());
    }

    /**
     * Zapisuje reguły od gracza. Odrzuca je, jeśli gracz nie może budować albo układał je
     * na podstawie nieaktualnej listy (np. ktoś inny edytował szafę w tym samym czasie).
     */
    public boolean saveRules(int baseRevision, List<Rule> rules) {
        boolean accepted = cabinet != null && player.mayBuild() && stillValid(player)
                && baseRevision == cabinet.getRevision()
                && rules.size() <= CabinetBlockEntity.MAX_RULES
                && rules.stream().allMatch(Rule::isValid);
        if (accepted) {
            cabinet.setRules(rules);
            cabinet.evaluate((ServerLevel) player.level());
        }
        syncView(true, !accepted);
        return accepted;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.CABINET.get());
    }
}
