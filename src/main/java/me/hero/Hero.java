package me.hero;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

import java.util.Map;

public enum Hero {
    VOLT("Вольт", Material.LIGHTNING_ROD, "Скорость и молнии",
            Map.of(PotionEffectType.SPEED, 1),
            new Ability("Рывок", 15, 3, Abilities::dash),
            new Ability("Молния", 30, 8, Abilities::lightning),
            new Ability("ГРОЗА", 80, 60, Abilities::storm)),
    TITAN("Титан", Material.ANVIL, "Сила и защита, нет урона от падения",
            Map.of(PotionEffectType.STRENGTH, 0, PotionEffectType.RESISTANCE, 0),
            new Ability("Удар о землю", 25, 7, Abilities::slam),
            new Ability("Прыжок", 20, 5, Abilities::leap),
            new Ability("НЕСОКРУШИМЫЙ", 80, 60, Abilities::unbreakable)),
    EMBER("Пламя", Material.BLAZE_POWDER, "Огонь, не горит",
            Map.of(PotionEffectType.FIRE_RESISTANCE, 0),
            new Ability("Огненный шар", 15, 2, Abilities::fireball),
            new Ability("Кольцо огня", 30, 8, Abilities::fireRing),
            new Ability("СВЕРХНОВАЯ", 80, 60, Abilities::nova)),
    FROST("Иней", Material.BLUE_ICE, "Замораживает врагов",
            Map.of(PotionEffectType.RESISTANCE, 0),
            new Ability("Ледяной снаряд", 15, 2, Abilities::iceShot),
            new Ability("Мороз", 30, 10, Abilities::freezeAround),
            new Ability("ВЕЧНАЯ ЗИМА", 80, 60, Abilities::blizzard)),
    GALE("Шквал", Material.FEATHER, "Ветер и полёт, нет урона от падения",
            Map.of(PotionEffectType.JUMP_BOOST, 1),
            new Ability("Порыв ветра", 20, 4, Abilities::gust),
            new Ability("Взлёт", 25, 6, Abilities::updraft),
            new Ability("ПОЛЁТ", 80, 60, Abilities::flight)),
    SHADE("Тень", Material.ENDER_EYE, "Невидимость и телепортация",
            Map.of(PotionEffectType.NIGHT_VISION, 0),
            new Ability("Шаг сквозь тень", 20, 4, Abilities::blink),
            new Ability("Невидимость", 30, 20, Abilities::vanish),
            new Ability("ТЬМА", 80, 60, Abilities::darkness));

    public interface Action {
        /** false = не получилось, энергия не тратится */
        boolean use(HeroPlugin plugin, Player player);
    }

    public record Ability(String name, int cost, int cooldown, Action action) {}

    public final String title;
    public final Material icon;
    public final String about;
    public final Map<PotionEffectType, Integer> passives;
    public final Ability[] abilities;

    Hero(String title, Material icon, String about, Map<PotionEffectType, Integer> passives, Ability... abilities) {
        this.title = title;
        this.icon = icon;
        this.about = about;
        this.passives = passives;
        this.abilities = abilities;
    }
}
