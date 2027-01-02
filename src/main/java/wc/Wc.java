package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.IngameMenuScreen;
import net.minecraft.client.gui.screen.MainMenuScreen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.lwjgl.glfw.GLFW;

@Mod("waterclient")
public class Wc {
    private static final KeyBinding MENU = new KeyBinding("WaterClient menu", GLFW.GLFW_KEY_RIGHT_SHIFT, "WaterClient");

    public Wc() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
    }

    private static final KeyBinding EMOTES = new KeyBinding("WaterClient emotes", GLFW.GLFW_KEY_B, "WaterClient");

    private void setup(FMLClientSetupEvent e) {
        Config.load();
        ClientRegistry.registerKeyBinding(MENU);
        ClientRegistry.registerKeyBinding(EMOTES);
        MinecraftForge.EVENT_BUS.register(new Emotes());
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new Hud());
        MinecraftForge.EVENT_BUS.register(new WorldLyrics());
        Effects effects = new Effects();
        MinecraftForge.EVENT_BUS.register(effects);
        MinecraftForge.EVENT_BUS.register(new Features(effects));
        MinecraftForge.EVENT_BUS.register(new World3D());
        MinecraftForge.EVENT_BUS.register(new More());
        MinecraftForge.EVENT_BUS.register(new Hotbar());
        Config.dir("backgrounds");
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Music.tick();
        Minecraft mc = Minecraft.getInstance();
        while (EMOTES.consumeClick()) if (mc.screen == null && mc.player != null) mc.setScreen(new EmoteScreen());
        while (MENU.consumeClick()) if (mc.screen == null) mc.setScreen(new Menu(null));
    }

    @SubscribeEvent
    public void onOpen(net.minecraftforge.client.event.GuiOpenEvent e) {
        if (!(e.getGui() instanceof MainMenuScreen) || !Module.MAIN_MENU.on()) return;
        try {
            // если шрифт на устройстве не создаётся, остаётся обычное меню
            Gfx.width("W", 10, true);
            e.setGui(new MainScreen());
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    // на телефоне удобнее кнопкой, чем клавишей
    @SubscribeEvent
    public void onScreen(GuiScreenEvent.InitGuiEvent.Post e) {
        if (!(e.getGui() instanceof IngameMenuScreen) && !(e.getGui() instanceof MainMenuScreen)) return;
        Minecraft mc = Minecraft.getInstance();
        e.addWidget(new Button(4, 4, 98, 20, new StringTextComponent("WaterClient"), b -> mc.setScreen(new Menu(e.getGui()))));
        e.addWidget(new Button(4, 28, 98, 20, new StringTextComponent("Музыка"), b -> mc.setScreen(new PlayerScreen(e.getGui()))));
        if (e.getGui() instanceof IngameMenuScreen) {
            e.addWidget(new Button(4, 52, 98, 20, new StringTextComponent("Эмоции"), b -> mc.setScreen(new EmoteScreen())));
        }
    }
}
