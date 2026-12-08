package com.gmebe.client;

import com.gmebe.GmebeClient;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

import java.lang.reflect.Method;

public final class GmebeKeybind {
        private static KeyMapping openKey;

        private GmebeKeybind() {
        }

        public static void register() {
                KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(GmebeClient.MOD_ID, "main"));
                int keyCode = InputConstants.getKey("key.keyboard.g").getValue();
                openKey = new KeyMapping("key." + GmebeClient.MOD_ID + ".open", keyCode, category);
                registerWithFabric(openKey);
        }

        public static boolean consumeClick() {
                return openKey != null && openKey.consumeClick();
        }

        private static void registerWithFabric(KeyMapping key) {
                String[][] candidates = {
                                {"net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper", "registerKeyMapping"},
                                {"net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper", "registerKeyBinding"},
                };
                for (String[] candidate : candidates) {
                        try {
                                Method method = Class.forName(candidate[0]).getMethod(candidate[1], KeyMapping.class);
                                method.invoke(null, key);
                                return;
                        } catch (ReflectiveOperationException | LinkageError ignored) {
                        }
                }
                GmebeClient.LOGGER.warn("Could not register the settings hotkey with Fabric API - use /gmebe instead");
        }
}