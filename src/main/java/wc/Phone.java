package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Кнопка клиента в меню паузы: на телефоне нет правого Shift. */
public class Phone {
    @SubscribeEvent
    public void onInit(GuiScreenEvent.InitGuiEvent.Post e) {
        if (e.gui instanceof GuiIngameMenu) e.buttonList.add(new GuiButton(77001, 4, 4, 110, 20, "WaterClient"));
        if (e.gui instanceof GuiIngameMenu) e.buttonList.add(new GuiButton(77002, 4, 28, 110, 20, "HUD редактор"));
        if (e.gui instanceof GuiIngameMenu) {
            e.buttonList.add(new GuiButton(77004, 4, 76, 110, 20, "Редактор текстур"));
            e.buttonList.add(new GuiButton(77005, 4, 100, 110, 20, "Небо"));
            e.buttonList.add(new GuiButton(77006, 4, 124, 110, 20, "Музыка"));
            e.buttonList.add(new GuiButton(77007, 4, 148, 110, 20, "Стиль как на видео"));
        }
        if (e.gui instanceof GuiIngameMenu) e.buttonList.add(new GuiButton(77003, 4, 52, 110, 20, "Подарки (" + Gifts.count() + ")"));
    }

    @SubscribeEvent
    public void onClick(GuiScreenEvent.ActionPerformedEvent.Post e) {
        if (e.gui instanceof GuiIngameMenu && e.button.id == 77002) Minecraft.getMinecraft().displayGuiScreen(new HudEditor());
        if (e.gui instanceof GuiIngameMenu && e.button.id >= 77004 && e.button.id <= 77007) {
            Studio.open = Studio.SCREENS.get(e.button.id - 77004);
        }
        if (e.gui instanceof GuiIngameMenu && e.button.id == 77003) Minecraft.getMinecraft().displayGuiScreen(new Gifts.Screen(e.gui));
        if (e.gui instanceof GuiIngameMenu && e.button.id == 77001) {
            Minecraft.getMinecraft().displayGuiScreen(Client.water() ? new WaterGui() : new Menu());
        }
    }
}
