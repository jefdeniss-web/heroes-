package me.hero;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;

import java.util.*;

public class HeroPlugin extends JavaPlugin implements Listener {
    private final Map<UUID, Integer> energy = new HashMap<>();
    private final Map<String, Long> cooldowns = new HashMap<>();
    private final Map<UUID, Long> flights = new HashMap<>();
    private NamespacedKey heroKey, orbKey, shotKey;

    private static class Menu implements InventoryHolder {
        Inventory inventory;
        @Override public Inventory getInventory() { return inventory; }
    }

    @Override
    public void onEnable() {
        heroKey = new NamespacedKey(this, "hero");
        orbKey = new NamespacedKey(this, "orb");
        shotKey = new NamespacedKey(this, "shot");
        getServer().getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTaskTimer(this, this::tick, 20L, 20L);
    }

    @Override
    public void onDisable() {
        Bukkit.getOnlinePlayers().forEach(this::stopFlight);
    }

    private static Component text(String s, NamedTextColor color) {
        return Component.text(s, color).decoration(TextDecoration.ITALIC, false);
    }

    private Hero hero(Player p) {
        String id = p.getPersistentDataContainer().get(heroKey, PersistentDataType.STRING);
        if (id == null) return null;
        try { return Hero.valueOf(id); } catch (IllegalArgumentException e) { return null; }
    }

    private boolean isOrb(ItemStack item) {
        return item != null && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(orbKey);
    }

    private ItemStack describe(Material material, Hero h) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(text(h.title, NamedTextColor.GOLD));
        meta.lore(List.of(
                text(h.about, NamedTextColor.GRAY),
                text("ПКМ: " + h.abilities[0].name(), NamedTextColor.AQUA),
                text("Shift + ПКМ: " + h.abilities[1].name(), NamedTextColor.AQUA),
                text("F: " + h.abilities[2].name(), NamedTextColor.LIGHT_PURPLE)));
        item.setItemMeta(meta);
        return item;
    }

    private void giveOrb(Player p, Hero h) {
        removeOrb(p);
        ItemStack orb = describe(Material.NETHER_STAR, h);
        ItemMeta meta = orb.getItemMeta();
        meta.getPersistentDataContainer().set(orbKey, PersistentDataType.BYTE, (byte) 1);
        meta.setEnchantmentGlintOverride(true);
        orb.setItemMeta(meta);
        if (!p.getInventory().addItem(orb).isEmpty())
            p.sendMessage(text("Освободи слот и выбери героя снова", NamedTextColor.RED));
    }

    private void removeOrb(Player p) {
        for (ItemStack item : p.getInventory().getContents())
            if (isOrb(item)) item.setAmount(0);
    }

    private void clear(Player p) {
        Hero old = hero(p);
        if (old != null) old.passives.keySet().forEach(p::removePotionEffect);
        stopFlight(p);
        removeOrb(p);
        p.getPersistentDataContainer().remove(heroKey);
    }

    private void choose(Player p, Hero h) {
        clear(p);
        p.getPersistentDataContainer().set(heroKey, PersistentDataType.STRING, h.name());
        energy.putIfAbsent(p.getUniqueId(), 100);
        giveOrb(p, h);
        p.sendMessage(text("Теперь ты " + h.title + "!", NamedTextColor.GOLD));
        p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
    }

    private void tick() {
        long now = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            Long end = flights.get(p.getUniqueId());
            if (end != null && now >= end) stopFlight(p);
            Hero h = hero(p);
            if (h == null) continue;
            h.passives.forEach((type, level) ->
                    p.addPotionEffect(new PotionEffect(type, 320, level, true, false)));
            int value = Math.min(100, energy.getOrDefault(p.getUniqueId(), 100) + 4);
            energy.put(p.getUniqueId(), value);
            if (isOrb(p.getInventory().getItemInMainHand())) showEnergy(p);
        }
    }

    private void showEnergy(Player p) {
        p.sendActionBar(text("Энергия: " + energy.getOrDefault(p.getUniqueId(), 100) + "/100",
                NamedTextColor.YELLOW));
    }

    private void use(Player p, int index) {
        Hero h = hero(p);
        if (h == null || !p.hasPermission("hero.use") || p.getGameMode() == GameMode.SPECTATOR) return;
        Hero.Ability a = h.abilities[index];
        String key = p.getUniqueId() + ":" + h.name() + index;
        long left = cooldowns.getOrDefault(key, 0L) - System.currentTimeMillis();
        int have = energy.getOrDefault(p.getUniqueId(), 100);
        if (left > 0) {
            p.sendActionBar(text(a.name() + ": ещё " + (left / 1000 + 1) + " с", NamedTextColor.RED));
        } else if (have < a.cost()) {
            p.sendActionBar(text("Мало энергии: " + have + "/" + a.cost(), NamedTextColor.RED));
        } else if (a.action().use(this, p)) {
            energy.put(p.getUniqueId(), have - a.cost());
            cooldowns.put(key, System.currentTimeMillis() + a.cooldown() * 1000L);
            p.sendActionBar(text(a.name() + "!  Энергия: " + (have - a.cost()), NamedTextColor.GREEN));
        } else {
            p.sendActionBar(text("Нет цели или места", NamedTextColor.GRAY));
        }
    }

    void shoot(Player p, String type, Material look) {
        Snowball ball = p.launchProjectile(Snowball.class, p.getLocation().getDirection().multiply(2.2));
        ball.setItem(new ItemStack(look));
        ball.getPersistentDataContainer().set(shotKey, PersistentDataType.STRING, type);
    }

    void startFlight(Player p, int seconds) {
        if (p.getGameMode() == GameMode.CREATIVE) return;
        flights.put(p.getUniqueId(), System.currentTimeMillis() + seconds * 1000L);
        p.setAllowFlight(true);
        p.setFlying(true);
    }

    private void stopFlight(Player p) {
        if (flights.remove(p.getUniqueId()) == null) return;
        if (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR) return;
        p.setFlying(false);
        p.setAllowFlight(false);
        p.addPotionEffect(new PotionEffect(org.bukkit.potion.PotionEffectType.SLOW_FALLING, 160, 0));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) return true;
        if (args.length == 1 && args[0].equalsIgnoreCase("off")) {
            clear(p);
            p.sendMessage(text("Ты снова обычный человек", NamedTextColor.GRAY));
            return true;
        }
        Menu menu = new Menu();
        menu.inventory = Bukkit.createInventory(menu, 9, Component.text("Выбери героя"));
        for (Hero h : Hero.values()) menu.inventory.addItem(describe(h.icon, h));
        p.openInventory(menu.inventory);
        return true;
    }

    @EventHandler
    public void onMenu(InventoryClickEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Menu) {
            e.setCancelled(true);
            int slot = e.getRawSlot();
            if (e.getWhoClicked() instanceof Player p && slot >= 0 && slot < Hero.values().length) {
                p.closeInventory();
                choose(p, Hero.values()[slot]);
            }
            return;
        }
        // Сферу нельзя переложить в сундук и т.п.
        if (e.getView().getTopInventory().getType() == InventoryType.CRAFTING) return;
        ItemStack hotbar = e.getHotbarButton() >= 0
                ? e.getWhoClicked().getInventory().getItem(e.getHotbarButton()) : null;
        if (isOrb(e.getCurrentItem()) || isOrb(e.getCursor()) || isOrb(hotbar)) e.setCancelled(true);
    }

    @EventHandler
    public void onUse(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || !isOrb(e.getItem())) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        e.setCancelled(true);
        use(e.getPlayer(), e.getPlayer().isSneaking() ? 1 : 0);
    }

    @EventHandler
    public void onSwap(PlayerSwapHandItemsEvent e) {
        if (!isOrb(e.getOffHandItem())) return;
        e.setCancelled(true);
        use(e.getPlayer(), 2);
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        if (isOrb(e.getItemDrop().getItemStack())) e.setCancelled(true);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        e.getDrops().removeIf(this::isOrb);
        stopFlight(e.getEntity());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTask(this, () -> {
            Hero h = hero(p);
            if (h != null) giveOrb(p, h);
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) { stopFlight(e.getPlayer()); }

    @EventHandler(ignoreCancelled = true)
    public void onFall(EntityDamageEvent e) {
        if (e.getCause() != EntityDamageEvent.DamageCause.FALL || !(e.getEntity() instanceof Player p)) return;
        Hero h = hero(p);
        if (h == Hero.TITAN || h == Hero.GALE) e.setCancelled(true);
    }

    @EventHandler
    public void onHit(ProjectileHitEvent e) {
        String type = e.getEntity().getPersistentDataContainer().get(shotKey, PersistentDataType.STRING);
        if (type == null || !(e.getEntity().getShooter() instanceof Player p)) return;
        Location at = e.getEntity().getLocation();
        boolean fire = type.equals("fire");
        at.getWorld().spawnParticle(fire ? Particle.FLAME : Particle.SNOWFLAKE, at, 40, 0.5, 0.5, 0.5, 0.05);
        for (LivingEntity t : Abilities.targets(p, at, 2)) {
            t.damage(fire ? 7 : 5, p);
            if (fire) t.setFireTicks(80);
            else Abilities.freeze(t, 4);
        }
    }
}
