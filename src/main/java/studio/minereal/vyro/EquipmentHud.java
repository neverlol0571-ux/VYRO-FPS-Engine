package studio.minereal.vyro;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Compact, local-only equipment HUD. Inventory data is sampled on client ticks;
 * the HUD renderer only draws cached strings and never scans entities/world state.
 */
public final class EquipmentHud {
    private static final String MOD_ID = "vyro_fps_engine";
    private static final List<String> armorLines = new ArrayList<>(4);
    private static String handLine = "";
    private static boolean armorEnabled;
    private static boolean weaponEnabled;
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
            EquipmentHud::render
        );
    }

    public static void setArmorEnabled(boolean enabled) {
        armorEnabled = enabled;
    }

    public static void setWeaponEnabled(boolean enabled) {
        weaponEnabled = enabled;
    }

    private static void refresh(MinecraftClient client) {
        if (client.player == null) {
            armorLines.clear();
            handLine = "";
            return;
        }

        if (armorEnabled) {
            armorLines.clear();
            addArmorLine("HELM", client.player.getEquippedStack(EquipmentSlot.HEAD));
            addArmorLine("CHEST", client.player.getEquippedStack(EquipmentSlot.CHEST));
            addArmorLine("LEGS", client.player.getEquippedStack(EquipmentSlot.LEGS));
            addArmorLine("BOOTS", client.player.getEquippedStack(EquipmentSlot.FEET));
        } else {
            armorLines.clear();
        }

        if (weaponEnabled) {
            ItemStack stack = client.player.getMainHandStack();
            handLine = stack.isEmpty() ? "HAND —" : "HAND " + shortName(stack) + durabilityText(stack);
        } else {
            handLine = "";
        }
    }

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
        if (!armorEnabled && !weaponEnabled) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        int x = 8;
        int y = 8;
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
            int handY = y + lineCount * lineHeight + (armorEnabled ? 3 : 0);
            context.drawTextWithShadow(client.textRenderer, Text.literal(handLine),
                x, handY, 0xFFA3E635);
        }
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
