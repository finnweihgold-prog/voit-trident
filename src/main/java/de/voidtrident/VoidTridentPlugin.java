package de.voidtrident;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemEnchantments;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class VoidTridentPlugin extends JavaPlugin implements Listener {

    private static final Key MODEL = Key.key("voidtrident", "void_trident");
    private static final int RIPTIDE_LEVEL = 3;
    private static final long COOLDOWN_MS = 1000;

    private final Map<UUID, Long> cooldowns = new HashMap<>();

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
    }

    private ItemStack createVoidTrident() {
        ItemStack item = ItemStack.of(Material.TRIDENT);
        item.setData(DataComponentTypes.ITEM_MODEL, MODEL);
        item.setData(DataComponentTypes.ITEM_NAME, Component.text("Void Trident", NamedTextColor.LIGHT_PURPLE));
        item.setData(DataComponentTypes.ENCHANTMENTS,
                ItemEnchantments.itemEnchantments().add(Enchantment.RIPTIDE, RIPTIDE_LEVEL).build());
        return item;
    }

    private boolean isVoidTrident(ItemStack item) {
        return item != null
                && item.getType() == Material.TRIDENT
                && MODEL.equals(item.getData(DataComponentTypes.ITEM_MODEL));
    }

    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick()) return;
        ItemStack item = event.getItem();
        if (!isVoidTrident(item)) return;

        Player player = event.getPlayer();

        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && !player.isSneaking()
                && event.getClickedBlock() != null && event.getClickedBlock().getType().isInteractable()) {
            return;
        }

        event.setCancelled(true);

        long now = System.currentTimeMillis();
        Long last = cooldowns.get(player.getUniqueId());
        if (last != null && now - last < COOLDOWN_MS) return;
        cooldowns.put(player.getUniqueId(), now);

        double power = 3.0 * ((1.5 + RIPTIDE_LEVEL) / 4.0);
        Vector velocity = player.getLocation().getDirection().normalize().multiply(power);
        if (player.isOnGround()) {
            velocity.setY(Math.max(velocity.getY(), 0.6));
        }

        player.setVelocity(velocity);
        player.startRiptideAttack(20, 8.0f, item);
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_TRIDENT_RIPTIDE_3,
                SoundCategory.PLAYERS, 1.0f, 1.0f);
    }

    @Override
    public void onDisable() {
        cooldowns.clear();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        Player target;
        if (args.length > 0) {
            target = getServer().getPlayerExact(args[0]);
            if (target == null) {
                sender.sendMessage(Component.text("Spieler nicht gefunden.", NamedTextColor.RED));
                return true;
            }
        } else if (sender instanceof Player p) {
            target = p;
        } else {
            sender.sendMessage(Component.text("Benutzung: /voidtrident <Spieler>", NamedTextColor.RED));
            return true;
        }
        target.getInventory().addItem(createVoidTrident())
                .values().forEach(rest -> target.getWorld().dropItemNaturally(target.getLocation(), rest));
        sender.sendMessage(Component.text("Void Trident gegeben an " + target.getName() + ".", NamedTextColor.LIGHT_PURPLE));
        return true;
    }
}
