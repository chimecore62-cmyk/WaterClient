package wc;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Random;
import java.util.UUID;

/** Друг-напарник: ходит рядом, болтает и играет в мини-игры. Виден только тебе. */
public class Buddy extends CommandBase {
    private static final String[] IDLE = {"Куда пойдём?", "Построим что-нибудь? Я за дом с гирляндой", "Напиши /bro шутка, у меня есть одна",
            "Сыграем? /bro камень, ножницы или бумага", "Я бы сейчас съел мандарин", "Смотри под ноги, лава не шутит",
            "Может найдём алмазы?", "/bro угадай - я загадаю число"};
    private static final String[] JOKES = {"Крипер зашёл в гости. Дома больше нет",
            "Почему скелет не пошёл на праздник? Ему было не с кем: ни души, ни тела",
            "Я копал вниз всего один раз. Больше не копаю", "Эндермен обиделся: на него даже не посмотрели... и слава богу",
            "Житель посмотрел на мой изумруд и сказал: хрм"};
    private static final String[][] RIDDLES = {{"Зимой и летом одним цветом?", "ёлка"}, {"Что можно приготовить, но нельзя съесть?", "уроки"},
            {"Чем больше из неё берёшь, тем больше она становится?", "яма"}, {"Без рук, без ног, а ворота открывает?", "ветер"}};

    private final Minecraft mc = Minecraft.getMinecraft();
    private final Random random = new Random();
    private EntityOtherPlayerMP body;
    private String bubble = "", answer;
    private long bubbleUntil, nextIdle;
    private int secret, tries, wave, jump, dance, greet = -1;
    private boolean stay, lowSaid, wasDead, night;
    private EntityLivingBase victim;
    private long victimTime;

    private void say(String text) {
        if (mc.thePlayer == null) return;
        bubble = text;
        bubbleUntil = System.currentTimeMillis() + 5000;
        mc.thePlayer.addChatMessage(new ChatComponentText("\u00a7a<Бро>\u00a7r " + text));
        nextIdle = System.currentTimeMillis() + 90000 + random.nextInt(90000);
    }

    private String pick(String... s) {
        return s[random.nextInt(s.length)];
    }

    @Override
    public String getCommandName() {
        return "bro";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/bro <текст>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (!Client.on("Buddy")) Client.toggle("Buddy");
        String t = join(args).toLowerCase().trim();
        wave = 20;
        if (t.isEmpty() || t.equals("помощь")) {
            say("Пиши: /bro привет, шутка, загадка, угадай, камень, кубик, танцуй, стой, за мной, печенье");
        } else if (secret > 0 && t.matches("\\d{1,3}")) {
            int n = Integer.parseInt(t);
            tries++;
            if (n == secret) {
                say("Угадал за " + tries + "! Красавчик");
                secret = 0;
                jump = 30;
            } else {
                say(n < secret ? "Больше" : "Меньше");
            }
        } else if (answer != null && t.replace('е', 'ё').contains(answer.replace('е', 'ё'))) {
            say("Верно! Ты умный");
            answer = null;
            jump = 30;
        } else if (answer != null && t.equals("сдаюсь")) {
            say("Это " + answer);
            answer = null;
        } else if (t.startsWith("камень") || t.startsWith("ножницы") || t.startsWith("бумага")) {
            String[] all = {"камень", "ножницы", "бумага"};
            int me = random.nextInt(3), you = t.startsWith("камень") ? 0 : t.startsWith("ножницы") ? 1 : 2;
            int result = (me - you + 3) % 3;
            say("У меня " + all[me] + ". " + (result == 0 ? "Ничья!" : result == 1 ? "Ты выиграл!" : "Я выиграл!"));
            if (result == 2) jump = 30;
        } else if (t.startsWith("угадай")) {
            secret = 1 + random.nextInt(100);
            tries = 0;
            say("Загадал число от 1 до 100. Пиши /bro 50");
        } else if (t.startsWith("загадк")) {
            String[] r = RIDDLES[random.nextInt(RIDDLES.length)];
            answer = r[1];
            say(r[0] + " (/bro ответ или /bro сдаюсь)");
        } else if (t.startsWith("шутк")) {
            say(pick(JOKES));
        } else if (t.startsWith("кубик")) {
            say("Выпало " + (1 + random.nextInt(6)));
        } else if (t.startsWith("танц")) {
            dance = 100;
            say("Смотри, как умею!");
        } else if (t.startsWith("стой") || t.startsWith("жди")) {
            stay = true;
            say("Стою тут");
        } else if (t.startsWith("за мной") || t.startsWith("идём") || t.startsWith("пошли")) {
            stay = false;
            say("Иду!");
        } else if (t.startsWith("печень")) {
            if (body != null) body.setCurrentItemOrArmor(0, new ItemStack(Items.cookie));
            say("О, печенька! Спасибо");
        } else if (t.contains("скучн") || t.contains("одиноко") || t.contains("грустн")) {
            say("Давай поиграем: /bro угадай. И напиши кому-нибудь из своих «с Новым годом», вдруг тоже не спят");
        } else if (t.contains("привет") || t.contains("здаров") || t.contains("салам")) {
            jump = 20;
            say(pick("Салам!", "Привет, бро!", "О, привет! Как дела?"));
        } else if (t.contains("как дела") || t.contains("как ты")) {
            say("Норм, гуляю с тобой. А у тебя как?");
        } else if (t.contains("новым годом") || t.contains("с нг")) {
            jump = 40;
            Gifts.salute();
            Gifts.salute();
            say("С Новым 2027 годом!");
        } else {
            say(pick("Понял тебя", "Ага, расскажи ещё", "Интересно! А дальше?", "Я простой бро из мода, не всё понимаю. /bro помощь"));
        }
    }

    private static String join(String[] a) {
        StringBuilder b = new StringBuilder();
        for (String s : a) b.append(s).append(' ');
        return b.toString();
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        if (e.entityPlayer == mc.thePlayer && e.target instanceof EntityLivingBase) {
            victim = (EntityLivingBase) e.target;
            victimTime = System.currentTimeMillis();
        }
    }

    private void spawn() {
        body = new EntityOtherPlayerMP(mc.theWorld, new GameProfile(UUID.nameUUIDFromBytes("waterbro".getBytes()), "Бро"));
        body.setPosition(mc.thePlayer.posX + 1.5, mc.thePlayer.posY, mc.thePlayer.posZ + 1.5);
        body.prevPosX = body.posX;
        body.prevPosY = body.posY;
        body.prevPosZ = body.posZ;
        stay = false;
        greet = 40;
    }

    private double ground(double x, double y, double z) {
        for (int i = 0; i < 6; i++) {
            BlockPos pos = new BlockPos(x, y + 0.5 - i, z);
            if (mc.theWorld.getBlockState(pos).getBlock().getMaterial().blocksMovement()) return pos.getY() + 1;
        }
        return y;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (mc.thePlayer == null || mc.theWorld == null || !Client.on("Buddy")) {
            body = null;
            return;
        }
        if (mc.isGamePaused()) return;
        if (body == null || body.worldObj != mc.theWorld) spawn();
        EntityOtherPlayerMP b = body;
        b.ticksExisted++;
        b.prevPosX = b.lastTickPosX = b.posX;
        b.prevPosY = b.lastTickPosY = b.posY;
        b.prevPosZ = b.lastTickPosZ = b.posZ;
        b.prevRotationYaw = b.rotationYaw;
        b.prevRotationYawHead = b.rotationYawHead;
        b.prevRenderYawOffset = b.renderYawOffset;
        b.prevRotationPitch = b.rotationPitch;
        b.prevLimbSwingAmount = b.limbSwingAmount;
        b.prevSwingProgress = b.swingProgress;

        double yaw = Math.toRadians(mc.thePlayer.rotationYaw);
        // место чуть впереди и справа, чтобы его было видно
        double tx = mc.thePlayer.posX - Math.sin(yaw) * 1.6 - Math.cos(yaw) * 1.7;
        double tz = mc.thePlayer.posZ + Math.cos(yaw) * 1.6 - Math.sin(yaw) * 1.7;
        double x = b.posX, y = b.posY, z = b.posZ;
        double far = b.getDistanceSqToEntity(mc.thePlayer);
        if (!stay) {
            double dx = tx - x, dz = tz - z, d = Math.sqrt(dx * dx + dz * dz);
            if (far > 144) {
                x = tx;
                z = tz;
                y = mc.thePlayer.posY;
            } else if (d > 0.7) {
                double speed = Math.min(d * 0.2, 0.4);
                x += dx / d * speed;
                z += dz / d * speed;
            }
            double floor = mc.thePlayer.capabilities.isFlying ? mc.thePlayer.posY : ground(x, Math.max(y, mc.thePlayer.posY) + 0.5, z);
            y += (floor - y) * 0.4;
        }
        if (jump > 0) jump--;
        if (dance > 0) dance--;
        b.setPosition(x, y, z);
        double moved = Math.sqrt((x - b.prevPosX) * (x - b.prevPosX) + (z - b.prevPosZ) * (z - b.prevPosZ));
        b.limbSwingAmount += (Math.min((float) moved * 4, 1f) - b.limbSwingAmount) * 0.4f;
        b.limbSwing += b.limbSwingAmount;

        float look = (float) Math.toDegrees(Math.atan2(-(mc.thePlayer.posX - x), mc.thePlayer.posZ - z));
        float body = moved > 0.03 ? (float) Math.toDegrees(Math.atan2(-(x - b.prevPosX), z - b.prevPosZ)) : look;
        if (dance > 0) body = b.renderYawOffset + 25;
        b.renderYawOffset += net.minecraft.util.MathHelper.wrapAngleTo180_float(body - b.renderYawOffset) * (dance > 0 ? 1 : 0.3f);
        b.rotationYawHead += net.minecraft.util.MathHelper.wrapAngleTo180_float((dance > 0 ? body : look) - b.rotationYawHead) * 0.4f;
        b.rotationYaw = b.rotationYawHead;
        b.setSneaking(dance > 0 && dance / 5 % 2 == 0);
        if (wave > 0) wave--;
        boolean swing = wave > 0 || dance > 0;
        b.swingProgress = swing ? (b.ticksExisted % 8) / 8f : 0;
        if (b.swingProgress < b.prevSwingProgress) b.prevSwingProgress = 0;

        react();
    }

    private void react() {
        long now = System.currentTimeMillis();
        if (greet > 0 && --greet == 0) {
            wave = 30;
            say("Привет! Я Бро, буду рядом в игре. Напиши /bro помощь");
        }
        if (victim != null && victim.deathTime > 0 && now - victimTime < 5000) {
            say(pick("Хорош!", "Ого, как ты его!", "Чисто сделано", "Ещё один готов"));
            jump = 25;
            victim = null;
        }
        float hp = mc.thePlayer.getHealth();
        if (hp > 0 && hp <= 6 && !lowSaid) {
            lowSaid = true;
            say("Осторожно, мало здоровья! Поешь или отойди");
        }
        if (hp > 10) lowSaid = false;
        boolean dead = hp <= 0;
        if (dead && !wasDead) say("Ничего, сейчас вернём твои вещи");
        wasDead = dead;
        long time = mc.theWorld.getWorldTime() % 24000;
        boolean dark = time > 13000 && time < 23000;
        if (dark && !night && mc.thePlayer.ticksExisted > 200) say("Темнеет. Держусь поближе");
        night = dark;
        if (now > nextIdle && greet <= 0) say(pick(IDLE));
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent e) {
        EntityOtherPlayerMP b = body;
        if (b == null || mc.thePlayer == null) return;
        float pt = e.partialTicks;
        double x = b.lastTickPosX + (b.posX - b.lastTickPosX) * pt - mc.getRenderManager().viewerPosX;
        double y = b.lastTickPosY + (b.posY - b.lastTickPosY) * pt - mc.getRenderManager().viewerPosY;
        double z = b.lastTickPosZ + (b.posZ - b.lastTickPosZ) * pt - mc.getRenderManager().viewerPosZ;
        if (jump > 0) y += Math.abs(Math.sin((jump - pt) * Math.PI / 10)) * 0.45;

        GlStateManager.pushMatrix();
        mc.entityRenderer.enableLightmap();
        int light = mc.theWorld.getCombinedLight(new BlockPos(b.posX, b.posY + 1, b.posZ), 0);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, Math.max(light % 65536, 120), light / 65536);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.color(1, 1, 1, 1);
        mc.getRenderManager().renderEntityWithPosYaw(b, x, y, z, b.rotationYaw, pt);
        RenderHelper.disableStandardItemLighting();
        mc.entityRenderer.disableLightmap();
        GlStateManager.popMatrix();

        if (System.currentTimeMillis() < bubbleUntil) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y + 2.6, z);
            GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0, 1, 0);
            GlStateManager.rotate(mc.getRenderManager().playerViewX, 1, 0, 0);
            GlStateManager.scale(-0.018f, -0.018f, 0.018f);
            GlStateManager.disableLighting();
            java.util.List<String> lines = mc.fontRendererObj.listFormattedStringToWidth(bubble, 150);
            int top = -lines.size() * 10;
            for (int i = 0; i < lines.size(); i++) {
                int half = mc.fontRendererObj.getStringWidth(lines.get(i)) / 2;
                Gui.drawRect(-half - 3, top + i * 10 - 1, half + 3, top + i * 10 + 9, 0xC0101820);
                mc.fontRendererObj.drawString(lines.get(i), -half, top + i * 10, 0xFFFFFF);
            }
            GlStateManager.popMatrix();
        }
    }
}
