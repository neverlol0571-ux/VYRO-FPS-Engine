package studio.minereal.vyro;

import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Optional bridge to LambDynamicLights.
 *
 * VYRO does not bundle or duplicate a lighting engine. When the compatible
 * Fabric mod is installed, this bridge controls its first-person player light
 * source through its public configuration API. Reflection keeps the dependency
 * optional and prevents class-loading failures when the mod is absent.
 */
public final class DynamicHandLight {
    private static final String MOD_ID = "lambdynlights";
    private static final String MOD_CLASS = "dev.lambdaurora.lambdynlights.LambDynLights";

    private DynamicHandLight() {}

    public static boolean isAvailable() {
        return FabricLoader.getInstance().isModLoaded(MOD_ID);
    }

    /**
     * Enables or disables the external mod's self/player dynamic light.
     *
     * @return true when the requested state was applied, or when disabling
     *         while the optional provider is absent
     */
    public static boolean setEnabled(boolean enabled) {
        if (!isAvailable()) return !enabled;

        try {
            Class<?> modClass = Class.forName(MOD_CLASS, true, DynamicHandLight.class.getClassLoader());
            Field instanceField = modClass.getField("INSTANCE");
            Object instance = instanceField.get(null);
            Object config = modClass.getField("config").get(instance);
            Object setting = config.getClass().getMethod("getSelfLightSource").invoke(config);
            Method setter = setting.getClass().getMethod("set", Object.class);
            setter.invoke(setting, Boolean.valueOf(enabled));
            config.getClass().getMethod("save").invoke(config);
            return true;
        } catch (ReflectiveOperationException | LinkageError exception) {
            VyroFpsEngine.LOGGER.warn("Could not control LambDynamicLights self-light setting", exception);
            return false;
        }
    }
}
