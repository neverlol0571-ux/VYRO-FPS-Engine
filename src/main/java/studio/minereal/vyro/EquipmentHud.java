package studio.minereal.vyro;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Compact local-only HUD. Player inventory and effects are sampled every five
 * client ticks; the render callback only draws cached values.
 */
public final class EquipmentHud {
    private static final String MOD_ID = "vyro_fps_engine";
    private static final List<String> armorLines = new ArrayList<>(4);
    private static final List<PotionLine> potionLines = new ArrayList<>();
    private static String handLine = "";
    private static String offhandLine = "";
    private static String totemLine = "";
    private static final List<String> durabilityWarningLines = new ArrayList<>(6);
    private static boolean armorEnabled;
    private static boolean weaponEnabled;
    private static boolean offhandEnabled;
    private static boolean potionsEnabled;
    private static boolean totemsEnabled;
    private static boolean durabilityWarningEnabled;
    private static int tickDivider;

    private EquipmentHud() {}

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (++tickDivider < 5) return;
            tickDivider = 0;
            refresh(client);
        });
        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            Identifier.of(MOD_ID, "equipment_hud"),
            (context, tickCounter) -> HudScale.renderScaled(context, () -> EquipmentHud.render(context, tickCounter))
        );
    }

    public static void setArmorEnabled(boolean enabled) { armorEnabled = enabled; }
    public static void setWeaponEnabled(boolean enabled) { weaponEnabled = enabled; }
    public static void setOffhandEnabled(boolean enabled) { offhandEnabled = enabled; }
    public static void setPotionsEnabled(boolean enabled) { potionsEnabled = enabled; }
    public static void setTotemsEnabled(boolean enabled) { totemsEnabled = enabled; }
    public static void setDurabilityWarningEnabled(boolean enabled) { durabilityWarningEnabled = enabled; }

    private static void refresh(MinecraftClient client) {
        if (client.player == null) {
            armorLines.clear();
            potionLines.clear();
            handLine = "";
            offhandLine = "";
            totemLine = "";
            durabilityWarningLines.clear();
            return;
        }

        armorLines.clear();
        if (armorEnabled) {
            addArmorLine("HELM", client.player.getEquippedStack(EquipmentSlot.HEAD));
            addArmorLine("CHEST", client.player.getEquippedStack(EquipmentSlot.CHEST));
            addArmorLine("LEGS", client.player.getEquippedStack(EquipmentSlot.LEGS));
            addArmorLine("BOOTS", client.player.getEquippedStack(EquipmentSlot.FEET));
        }

        if (weaponEnabled) {
            ItemStack stack = client.player.getMainHandStack();
            handLine = stack.isEmpty() ? "HAND —" : "HAND " + shortName(stack) + durabilityText(stack);
        } else {
            handLine = "";
        }

        if (offhandEnabled) {
            ItemStack stack = client.player.getOffHandStack();
            offhandLine = stack.isEmpty() ? "OFFHAND —" : "OFFHAND " + shortName(stack)
                + (stack.getCount() > 1 ? " ×" + stack.getCount() : "") + durabilityText(stack);
        } else {
            offhandLine = "";
        }

        potionLines.clear();
        if (potionsEnabled) {
            for (var effect : client.player.getStatusEffects()) {
                String name = effect.getEffectType().value().getName().getString();
                int ticks = effect.getDuration();
                int seconds = ticks < 0 ? Integer.MAX_VALUE : ticks / 20;
                String time = ticks < 0 ? "∞" : formatDuration(seconds);
                int amplifier = effect.getAmplifier();
                String level = amplifier > 0 ? " " + romanLevel(amplifier + 1) : "";
                int color = seconds <= 10 ? 0xFFFF5555 : seconds <= 30 ? 0xFFFFB347 : 0xFFF5F5F5;
                potionLines.add(new PotionLine(name + level + "  " + time, color, seconds));
            }
            potionLines.sort(Comparator.comparingInt(PotionLine::seconds));
            if (potionLines.size() > 8) potionLines.subList(8, potionLines.size()).clear();
        }

        if (totemsEnabled) {
            int count = 0;
            for (int slot = 0; slot < client.player.getInventory().size(); slot++) {
                ItemStack stack = client.player.getInventory().getStack(slot);
                if (stack.isOf(Items.TOTEM_OF_UNDYING)) count += stack.getCount();
            }
            totemLine = "TOTEMS " + count;
        } else {
            totemLine = "";
        }

        durabilityWarningLines.clear();
        if (durabilityWarningEnabled) {
            addDurabilityWarning("MAIN HAND", client.player.getMainHandStack());
            addDurabilityWarning("OFF HAND", client.player.getOffHandStack());
            addDurabilityWarning("HELMET", client.player.getEquippedStack(EquipmentSlot.HEAD));
            addDurabilityWarning("CHEST", client.player.getEquippedStack(EquipmentSlot.CHEST));
            addDurabilityWarning("LEGS", client.player.getEquippedStack(EquipmentSlot.LEGS));
            addDurabilityWarning("BOOTS", client.player.getEquippedStack(EquipmentSlot.FEET));
        }
    }

    private static String formatDuration(int seconds) {
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    private static String romanLevel(int level) {
        return switch (level) {
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            case 6 -> "VI";
            case 7 -> "VII";
            case 8 -> "VIII";
            case 9 -> "IX";
            case 10 -> "X";
            default -> Integer.toString(level);
        };
    }

    private record PotionLine(String text, int color, int seconds) {}

    private static void addArmorLine(String label, ItemStack stack) {
        if (!stack.isEmpty()) armorLines.add(label + " " + shortName(stack) + durabilityText(stack));
    }

    private static String shortName(ItemStack stack) {
        String name = stack.getName().getString();
        return name.length() > 13 ? name.substring(0, 12) + "…" : name;
    }

    private static String durabilityText(ItemStack stack) {
        if (!stack.isDamageable() || stack.getMaxDamage() <= 0) return " ∞";
        int percent = Math.max(0, Math.min(100,
            (stack.getMaxDamage() - stack.getDamage()) * 100 / stack.getMaxDamage()));
        return " " + percent + "%";
    }

    private static void render(DrawContext context, RenderTickCounter tickCounter) {
        if (VyroClickGui.isMinimalHudEnabled()) return;
        if (!armorEnabled && !weaponEnabled && !offhandEnabled && !potionsEnabled && !totemsEnabled && !durabilityWarningEnabled) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        int screenWidth = client.getWindow().getScaledWidth();
        int screenHeight = client.getWindow().getScaledHeight();
        int[] position = HudLayout.position("equipment", 8, 8, 150, 128, screenWidth, screenHeight);
        int x = position[0];
        int y = position[1];
        int lineHeight = 12;
        int lineCount = 0;
        if (armorEnabled) {
            context.drawTextWithShadow(client.textRenderer, Text.literal("VYRO ARMOR"),
                x, y, 0xFFF97316);
            lineCount++;
            for (String line : armorLines) {
                context.drawTextWithShadow(client.textRenderer, Text.literal(line),
                    x, y + lineCount * lineHeight, colorForLine(line));
                lineCount++;
            }
        }
        if (weaponEnabled) {
            context.drawTextWithShadow(client.textRenderer, Text.literal(handLine),
                x, y + lineCount * lineHeight + 3, 0xFFA3E635);
            lineCount++;
        }
        if (offhandEnabled) {
            context.drawTextWithShadow(client.textRenderer, Text.literal(offhandLine),
                x, y + lineCount * lineHeight + 3, 0xFF9BC7FF);
            lineCount++;
        }
        if (totemsEnabled) {
            context.drawTextWithShadow(client.textRenderer, Text.literal(totemLine),
                x, y + lineCount * lineHeight + 3, 0xFFF97316);
            lineCount++;
        }
        if (durabilityWarningEnabled && !durabilityWarningLines.isEmpty()) {
            for (String warning : durabilityWarningLines) {
                int warningWidth = client.textRenderer.getWidth(warning);
                context.fill(x - 3, y + lineCount * lineHeight + 1,
                    x + warningWidth + 5, y + lineCount * lineHeight + 14, 0xAA550000);
                context.drawTextWithShadow(client.textRenderer, Text.literal(warning),
                    x, y + lineCount * lineHeight + 3, 0xFFFF5555);
                lineCount++;
            }
        }
        if (potionsEnabled && !potionLines.isEmpty()) {
            int potionY = y + lineCount * lineHeight + 3;
            context.drawTextWithShadow(client.textRenderer,
                Text.literal("EFFECTS (" + potionLines.size() + ")"), x, potionY, 0xFFA3E635);
            for (int i = 0; i < potionLines.size(); i++) {
                PotionLine line = potionLines.get(i);
                context.drawTextWithShadow(client.textRenderer, Text.literal(line.text()),
                    x, potionY + (i + 1) * lineHeight, line.color());
            }
        }
    }

    private static void addDurabilityWarning(String label, ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamageable() || stack.getMaxDamage() <= 0) return;
        int remaining = Math.max(0, stack.getMaxDamage() - stack.getDamage());
        int percent = remaining * 100 / stack.getMaxDamage();
        if (percent <= 20) durabilityWarningLines.add("LOW  " + label + "  " + percent + "%");
    }

    private static int colorForLine(String line) {
        int marker = line.lastIndexOf(' ');
        if (marker >= 0 && line.endsWith("%")) {
            try {
                int value = Integer.parseInt(line.substring(marker + 1, line.length() - 1));
                if (value <= 15) return 0xFFEF4444;
                if (value <= 35) return 0xFFF97316;
            } catch (NumberFormatException ignored) {
                // Keep the neutral equipment color for non-numeric durability text.
            }
        }
        return 0xFFF5F5F5;
    }
}
