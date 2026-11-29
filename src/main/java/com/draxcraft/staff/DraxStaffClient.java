package com.draxcraft.staff;

import com.draxcraft.staff.data.DataStore;
import com.draxcraft.staff.screen.StaffScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Punto de entrada: tecla configurable (K por defecto) y comandos /dstaff y /draxstaff. */
public class DraxStaffClient implements ClientModInitializer {
    public static KeyBinding openKey;

    @Override
    public void onInitializeClient() {
        DataStore.load();

        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.draxstaff.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K,
            KeyBinding.Category.create(Identifier.of("draxstaff", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.wasPressed()) mc.setScreen(new StaffScreen());
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            for (String name : new String[]{"dstaff", "draxstaff"}) {
                dispatcher.register(ClientCommandManager.literal(name).executes(ctx -> {
                    MinecraftClient mc = MinecraftClient.getInstance();
                    mc.send(() -> mc.setScreen(new StaffScreen()));
                    return 1;
                }));
            }
        });
    }
}
