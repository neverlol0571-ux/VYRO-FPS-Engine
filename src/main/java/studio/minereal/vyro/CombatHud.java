package studio.minereal.vyro;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Fair, client-side combat feedback. CPS is measured from physical mouse
 * button transitions; the hit pulse follows the target's normal hurt animation.
 */
public final class CombatHud {
    private static final String MOD_ID = "vyro_fps_engine";
    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();
    private static boolean cpsEnabled;
    private static boolean hitIndicatorEnabled;
    private static boolean combatTimerEnabled;
    private static boolean reachEnabled;
    private static boolean targetInfoEnabled;
    private static boolean attackCooldownEnabled;
    private static long lastCombatAtMillis;
    private static int lastPlayerHurtTime;
    private static boolean leftWasDown;
    private static boolean rightWasDown;
    private static int leftCps;
    private static int rightCps;
    private static int lastTargetId = -1;
    private static int lastHurtTime;
    private static int hitPulseTicks;

    private CombatHud() {}

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.getWindow() == null) {
                LEFT_CLICKS.clear();
                RIGHT_CLICKS.clear();
                leftWasDown = false;
                rightWasDown = false;
                lastTargetId = -1;
                lastHurtTime = 0;
                lastPlayerHurtTime = 0;
                lastCombatAtMillis = 0L;
                hitPulseTicks = 0;
                return;
            }

            long now = System.currentTimeMillis();
            if (combatTimerEnabled && client.player.hurtTime > lastPlayerHurtTime) {
                lastCombatAtMillis = now;
            }
            lastPlayerHurtTime = client.player.hurtTime;
            boolean inGame = client.currentScreen == null && !client.options.hudHidden;
            boolean leftDown = inGame && GLFW.glfwGetMouseButton(
                client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            boolean rightDown = inGame && GLFW.glfwGetMouseButton(
                client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;

            if (cpsEnabled && leftDown && !leftWasDown) LEFT_CLICKS.addLast(now);
            if (cpsEnabled && rightDown && !rightWasDown) RIGHT_CLICKS.addLast(now);
            leftWasDown = leftDown;
            rightWasDown = rightDown;

            trimOld(LEFT_CLICKS, now);
            trimOld(RIGHT_CLICKS, now);
            leftCps = LEFT_CLICKS.size();
            rightCps = RIGHT_CLICKS.size();

            if (hitPulseTicks > 0) hitPulseTicks--;
            if ((hitIndicatorEnabled || combatTimerEnabled) && client.crosshairTarget instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity living) {
                Entity target = hit.getEntity();
                int targetId = target.getId();
                int hurtTime = living.hurtTime;
                if (targetId == lastTargetId && hurtTime > lastHurtTime) {
                    if (hitIndicatorEnabled) hitPulseTicks = 8;
                    if (combatTimerEnabled) lastCombatAtMillis = now;
                }
                lastTargetId = targetId;
                lastHurtTime = hurtTime;
            } else {
                lastTargetId = -1;
                lastHurtTime = 0;
            }
        });

        HudElementRegistry.attachElementAfter(
            VanillaHudElements.CROSSHAIR,
            Identifier.of(MOD_ID, "combat_hud"),
            (context, tickCounter) -> HudScale.renderScaled(context, () -> CombatHud.render(context, tickCounter))
        );
    }

    public static void setCpsEnabled(boolean enabled) {
        cpsEnabled = enabled;
        LEFT_CLICKS.clear();
        RIGHT_CLICKS.clear();
        leftCps = 0;
        rightCps = 0;
        leftWasDown = false;
        rightWasDown = false;
    }

    public static void setHitIndicatorEnabled(boolean enabled) {
        hitIndicatorEnabled = enabled;
        hitPulseTicks = 0;
        lastTargetId = -1;
        lastHurtTime = 0;
    }

    public static void setReachEnabled(boolean enabled) {
        reachEnabled = enabled;
    }

    public static void setTargetInfoEnabled(boolean enabled) {
        targetInfoEnabled = enabled;
    }

    public static void setAttackCooldownEnabled(boolean enabled) {
        attackCooldownEnabled = enabled;
    }

    public static void setCombatTimerEnabled(boolean enabled) {
        combatTimerEnabled = enabled;
        lastCombatAtMillis = 0L;
        lastPlayerHurtTime = 0;
        lastTargetId = -1;
        lastHurtTime = 0;
    }

    private static void trimOld(Deque<Long> clicks, long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() >= 1000L) {
            clicks.removeFirst();
        }
    }


    /** Draws only normal client-synchronized information for the entity under the crosshair. */
    private static void renderTargetInfo(DrawContext context, MinecraftClient client,
                                         LivingEntity target, int centerX) {
        String name = client.textRenderer.trimToWidth(target.getName().getString(), 176);
        float maxHealth = Math.max(1.0f, target.getMaxHealth());
        float health = Math.max(0.0f, Math.min(maxHealth, target.getHealth()));
        float ratio = health / maxHealth;
        double distance = client.player.distanceTo(target);
        String stats = String.format(java.util.Locale.ROOT, "HP %.1f/%.1f  •  ARM %d  •  %.1fm",
            health, maxHealth, target.getArmor(), distance);
        int panelWidth = 188;
        int panelHeight = 38;
        int x = centerX - panelWidth / 2;
        int y = 34;
        context.fill(x, y, x + panelWidth, y + panelHeight, 0xC9101018);
        context.fill(x, y, x + panelWidth, y + 2, 0xFFF97316);
        context.drawTextWithShadow(client.textRenderer, Text.literal(name), x + 6, y + 5, 0xFFF5F5F5);
        context.drawTextWithShadow(client.textRenderer, Text.literal(stats), x + 6, y + 17, 0xFFD8D2E2);
        context.fill(x + 6, y + 29, x + panelWidth - 6, y + 33, 0xFF393342);
        int filled = Math.round((panelWidth - 12) * ratio);
        int color = ratio <= 0.25f ? 0xFFFF5555 : ratio <= 0.5f ? 0xFFFFB347 : 0xFF72E0A2;
        if (filled > 0) context.fill(x + 6, y + 29, x + 6 + filled, y + 33, color);
    }

    private static void render(DrawContext context, RenderTickCounter tickCounter) {
        if (VyroClickGui.isMinimalHudEnabled()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden || client.currentScreen != null) return;

        int centerX = client.getWindow().getScaledWidth() / 2;
        int centerY = client.getWindow().getScaledHeight() / 2;

        if (targetInfoEnabled && client.crosshairTarget instanceof EntityHitResult hit
            && hit.getEntity() instanceof LivingEntity living) {
            renderTargetInfo(context, client, living, centerX);
        }

        int statusY = centerY + 16;

        if (reachEnabled && client.crosshairTarget instanceof EntityHitResult hit) {
            double distance = client.player.distanceTo(hit.getEntity());
            String value = String.format(java.util.Locale.ROOT, "REACH  %.2fm", distance);
            int width = client.textRenderer.getWidth(value);
            int x = centerX - width / 2;
            context.fill(x - 4, statusY - 2, x + width + 4, statusY + client.textRenderer.fontHeight + 2, 0x99000000);
            context.drawTextWithShadow(client.textRenderer, Text.literal(value), x, statusY, 0xFFF5F5F5);
            statusY += 16;
        }

        if (hitIndicatorEnabled && hitPulseTicks > 0) {
            int alpha = Math.min(255, hitPulseTicks * 30);
            int color = (alpha << 24) | 0x00A3E635;
            int arm = 7;
            int gap = 4;
            context.fill(centerX - gap - arm, centerY - 1, centerX - gap, centerY + 1, color);
            context.fill(centerX + gap, centerY - 1, centerX + gap + arm, centerY + 1, color);
            context.fill(centerX - 1, centerY - gap - arm, centerX + 1, centerY - gap, color);
            context.fill(centerX - 1, centerY + gap, centerX + 1, centerY + gap + arm, color);
        }

        if (cpsEnabled) {
            String value = "CPS  L " + leftCps + "  R " + rightCps;
            int width = client.textRenderer.getWidth(value);
            int x = centerX - width / 2;
            context.fill(x - 4, statusY - 2, x + width + 4, statusY + client.textRenderer.fontHeight + 2, 0x99000000);
            context.drawTextWithShadow(client.textRenderer, Text.literal(value), x, statusY, 0xFFF5F5F5);
            statusY += 16;
        }

        if (combatTimerEnabled && lastCombatAtMillis > 0L) {
            long elapsed = Math.max(0L, System.currentTimeMillis() - lastCombatAtMillis);
            long remaining = 10_000L - elapsed;
            if (remaining > 0L) {
                String value = String.format(java.util.Locale.ROOT, "COMBAT  %.1fs", remaining / 1000.0);
                int width = client.textRenderer.getWidth(value);
                int x = centerX - width / 2;
                context.fill(x - 4, statusY - 2, x + width + 4, statusY + client.textRenderer.fontHeight + 2, 0x99000000);
                context.drawTextWithShadow(client.textRenderer, Text.literal(value), x, statusY, 0xFFF97316);
                statusY += 16;
            } else {
                lastCombatAtMillis = 0L;
            }
        }

        if (attackCooldownEnabled) {
            float progress = Math.max(0.0f, Math.min(1.0f, client.player.getAttackCooldownProgress(0.0f)));
            String value = String.format(java.util.Locale.ROOT, "ATTACK  %d%%", Math.round(progress * 100.0f));
            int width = Math.max(88, client.textRenderer.getWidth(value));
            int x = centerX - width / 2;
            context.fill(x - 4, statusY - 2, x + width + 4, statusY + 21, 0x99000000);
            context.drawTextWithShadow(client.textRenderer, Text.literal(value), x, statusY, 0xFFF5F5F5);
            int barY = statusY + 12;
            context.fill(x, barY, x + width, barY + 4, 0xFF393342);
            int filled = Math.round(width * progress);
            int color = progress >= 0.999f ? 0xFF72E0A2 : progress >= 0.5f ? 0xFFF97316 : 0xFFFFB347;
            if (filled > 0) context.fill(x, barY, x + filled, barY + 4, color);
        }
    }
}
