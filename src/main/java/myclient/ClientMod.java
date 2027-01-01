package myclient;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.IngameMenuScreen;
import net.minecraft.client.gui.screen.MainMenuScreen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.lwjgl.glfw.GLFW;

@Mod("myclient")
public class ClientMod {
    private static final KeyBinding MENU = key("menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
    private static final KeyBinding PLAY = key("play", GLFW.GLFW_KEY_KP_5);
    private static final KeyBinding NEXT = key("next", GLFW.GLFW_KEY_KP_6);
    private static final KeyBinding PREV = key("prev", GLFW.GLFW_KEY_KP_4);

    private static KeyBinding key(String name, int code) {
        return new KeyBinding("WaterLyrics " + name, code, "WaterLyrics");
    }

    public ClientMod() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
    }

    private void setup(FMLClientSetupEvent e) {
        ModuleManager.load();
        ClientRegistry.registerKeyBinding(MENU);
        ClientRegistry.registerKeyBinding(PLAY);
        ClientRegistry.registerKeyBinding(NEXT);
        ClientRegistry.registerKeyBinding(PREV);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        while (MENU.consumeClick()) if (mc.screen == null) mc.setScreen(new PlayerScreen(null));
        while (PLAY.consumeClick()) ModuleManager.MUSIC.toggle();
        while (NEXT.consumeClick()) ModuleManager.MUSIC.next();
        while (PREV.consumeClick()) ModuleManager.MUSIC.previous();
        for (Module m : ModuleManager.ALL) if (m.isEnabled()) m.onTick();
    }

    @SubscribeEvent
    public void onRenderHud(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL || mc.options.renderDebug) return;
        MatrixStack ms = e.getMatrixStack();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        int w = e.getWindow().getGuiScaledWidth(), h = e.getWindow().getGuiScaledHeight();
        for (Module m : ModuleManager.ALL) if (m.isEnabled()) m.onRenderHud(ms, w, h);
        RenderSystem.color4f(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        for (Module m : ModuleManager.ALL) if (m.isEnabled()) m.onRenderWorld(e.getMatrixStack());
    }

    // на телефоне клавиш нет: кнопка в меню паузы и нажатия по виджету при открытом чате
    @SubscribeEvent
    public void onScreen(GuiScreenEvent.InitGuiEvent.Post e) {
        if (!(e.getGui() instanceof IngameMenuScreen) && !(e.getGui() instanceof MainMenuScreen)) return;
        e.addWidget(new Button(4, 4, 98, 20, new StringTextComponent("Музыка"),
                b -> Minecraft.getInstance().setScreen(new PlayerScreen(e.getGui()))));
    }

    @SubscribeEvent
    public void onClick(GuiScreenEvent.MouseClickedEvent.Pre e) {
        if (e.getGui() instanceof ChatScreen && e.getButton() == 0 && ModuleManager.MUSIC.isEnabled()
                && ModuleManager.MUSIC.click(e.getMouseX(), e.getMouseY())) {
            e.setCanceled(true);
        }
    }
}
