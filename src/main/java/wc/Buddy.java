package wc;

import com.mojang.authlib.GameProfile;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLog;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.*;
import net.minecraft.world.WorldServer;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.*;

/** Друг-напарник: ходит рядом, разговаривает голосом, играет и помогает. */
public class Buddy extends CommandBase {
    private static final ResourceLocation SKIN = new ResourceLocation("waterclient", "bro.png");

    private static class Body extends EntityOtherPlayerMP {
        Body(net.minecraft.world.World world) {
            super(world, new GameProfile(UUID.nameUUIDFromBytes("waterbro".getBytes()), "Бро"));
            getDataWatcher().updateObject(10, (byte) 0x7F);
        }

        @Override
        public ResourceLocation getLocationSkin() {
            return SKIN;
        }

        @Override
        public String getSkinType() {
            return "default";
        }
    }

    private final Minecraft mc = Minecraft.getMinecraft();
    private final Random random = new Random();
    private final Map<String, List<String>> lines = new HashMap<String, List<String>>();
    private Body body;
    private String bubble = "";
    private long bubbleUntil, nextIdle, nextFood, victimTime, voiceUntil;
    private int secret, tries, wave, jump, dance, greet = -1, riddle = -1;
    private boolean stay, lowSaid, wasDead, night, rain, swimming, deep, high, guard;
    private String held = "";
    private EntityLivingBase victim;
    // задание: что добываем, сколько осталось и какой блок сейчас
    private String task;
    private int left, mining;
    private BlockPos block, guide;

    public Buddy() {
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(
                    Buddy.class.getResourceAsStream("/assets/waterclient/lines.txt"), "UTF-8"));
            for (String s; (s = in.readLine()) != null; ) {
                int bar = s.indexOf('|');
                if (bar < 0) continue;
                String key = s.substring(0, bar);
                if (!lines.containsKey(key)) lines.put(key, new ArrayList<String>());
                lines.get(key).add(s.substring(bar + 1));
            }
            in.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void say(String key) {
        say(key, "");
    }

    /** Случайная фраза из набора: пузырь над головой, чат и голос. */
    private void say(String key, String extra) {
        List<String> list = lines.get(key);
        if (mc.thePlayer == null || list == null) return;
        int i = random.nextInt(list.size());
        String text = list.get(i) + extra;
        long now = System.currentTimeMillis();
        bubble = text;
        bubbleUntil = now + 2500 + text.length() * 60;
        mc.thePlayer.addChatMessage(new ChatComponentText("\u00a7a<Бро>\u00a7r " + text));
        nextIdle = now + 35000 + random.nextInt(40000);
        if (Client.on("BuddyVoice")) {
            voiceUntil = now + 2500;
            mc.getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation("waterclient", "bro." + key + i), 1f));
        }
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

    private static boolean has(String text, String... words) {
        for (String w : words) if (text.contains(w)) return true;
        return false;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (!Client.on("Buddy")) Client.toggle("Buddy");
        StringBuilder b = new StringBuilder();
        for (String s : args) b.append(s).append(' ');
        String t = b.toString().toLowerCase().trim().replace('ё', 'е');
        wave = 20;
        String[] riddleWords = {"елк", "урок", "ям", "ветер"};
        if (t.isEmpty() || t.equals("помощь")) {
            say("help");
        } else if (secret > 0 && t.matches("\\d{1,3}")) {
            int n = Integer.parseInt(t);
            tries++;
            if (n == secret) {
                say("num_win", " Попыток: " + tries);
                secret = 0;
                jump = 30;
            } else {
                say(n < secret ? "num_more" : "num_less");
            }
        } else if (riddle >= 0 && t.contains(riddleWords[riddle])) {
            say("right");
            riddle = -1;
            jump = 30;
        } else if (riddle >= 0 && t.contains("сдаюсь")) {
            say("answer" + riddle);
            riddle = -1;
        } else if (has(t, "хватит", "брось", "отмена")) {
            task = null;
            guide = null;
            say("task_stop");
        } else if (has(t, "дерев", "дров", "бревн")) {
            start("wood");
        } else if (has(t, "добудь кам", "принеси кам", "накопай кам", "камня", "булыжник")) {
            start("stone");
        } else if (has(t, "земл")) {
            start("dirt");
        } else if (has(t, "песок", "песка")) {
            start("sand");
        } else if (has(t, "защит", "охран")) {
            if (mc.getIntegratedServer() == null) {
                say("guard_server");
            } else {
                guard = !guard;
                say(guard ? "guard_on" : "guard_off");
            }
        } else if (has(t, "еды", "поесть", "хлеб", "голод")) {
            food();
        } else if (has(t, "это дом", "запомни дом")) {
            Client.setGift("home.x", (int) Math.floor(mc.thePlayer.posX));
            Client.setGift("home.z", (int) Math.floor(mc.thePlayer.posZ));
            Client.setGift("home.y", (int) Math.floor(mc.thePlayer.posY));
            Client.setGift("home.set", 1);
            Client.save();
            say("home_set");
        } else if (has(t, "домой", "где дом")) {
            if (Client.gift("home.set", 0) == 0) {
                say("home_none");
            } else {
                guide = new BlockPos(Client.gift("home.x", 0), Client.gift("home.y", 0), Client.gift("home.z", 0));
                stay = false;
                say("home_go", " " + where(guide));
            }
        } else if (has(t, "камень", "ножницы", "бумага")) {
            String[] all = {"камень", "ножницы", "бумага"};
            int me = random.nextInt(3), you = t.contains("камень") ? 0 : t.contains("ножницы") ? 1 : 2;
            int result = (me - you + 3) % 3;
            say(result == 0 ? "rps_draw" : result == 1 ? "rps_win" : "rps_lose", " У меня " + all[me] + ".");
            if (result == 2) jump = 30;
        } else if (t.startsWith("угадай")) {
            secret = 1 + random.nextInt(100);
            tries = 0;
            say("num_start", " Пиши /bro 50");
        } else if (t.startsWith("загадк")) {
            riddle = random.nextInt(4);
            say("riddle" + riddle);
        } else if (t.startsWith("шутк")) {
            say("joke");
        } else if (t.startsWith("кубик")) {
            say("dice", " Выпало " + (1 + random.nextInt(6)));
        } else if (t.startsWith("танц")) {
            dance = 100;
            say("dance");
        } else if (t.startsWith("стой") || t.startsWith("жди")) {
            stay = true;
            say("stay");
        } else if (has(t, "за мной", "идем", "пошли")) {
            stay = false;
            guide = null;
            say("follow");
        } else if (has(t, "печень")) {
            if (body != null) body.setCurrentItemOrArmor(0, new ItemStack(Items.cookie));
            say("cookie");
        } else if (has(t, "тише", "молчи")) {
            say("quiet");
            Client.setGift("bro.quiet", 1);
        } else if (has(t, "болтай", "говори")) {
            Client.setGift("bro.quiet", 0);
            say("loud");
        } else if (has(t, "скучн", "одинок", "грустн")) {
            say(random.nextBoolean() ? "sad" : "bored");
        } else if (has(t, "привет", "здаров", "салам")) {
            jump = 20;
            say("hi");
        } else if (has(t, "как дела", "как ты")) {
            say("howru");
        } else if (has(t, "хорошо", "норм", "отлично")) {
            say("good");
        } else if (has(t, "спасибо")) {
            say("thanks");
        } else if (has(t, "люблю", "крутой", "милый")) {
            jump = 20;
            say("love");
        } else if (has(t, "новым годом", "с нг")) {
            jump = 40;
            Gifts.salute();
            Gifts.salute();
            say("ny");
        } else {
            say("unknown");
        }
    }

    private void food() {
        final MinecraftServer server = mc.getIntegratedServer();
        if (server == null) {
            say("food_server");
        } else if (System.currentTimeMillis() < nextFood) {
            say("food_wait");
        } else {
            nextFood = System.currentTimeMillis() + 600000;
            final UUID id = mc.thePlayer.getUniqueID();
            server.addScheduledTask(new Runnable() {
                public void run() {
                    EntityPlayerMP p = server.getConfigurationManager().getPlayerByUUID(id);
                    if (p != null) p.inventory.addItemStackToInventory(new ItemStack(Items.bread, 3));
                }
            });
            say("food");
        }
    }

    private void start(String what) {
        stay = false;
        task = what;
        left = 12;
        mining = 0;
        block = find(what);
        if (block == null) {
            task = null;
            say("task_none");
        } else if (mc.getIntegratedServer() == null) {
            // на сервере только показываем дорогу, сам не копает
            task = null;
            guide = block;
            say("task_server", " " + where(block));
        } else {
            say(what + "_go");
        }
    }

    private String where(BlockPos p) {
        double dx = p.getX() + 0.5 - mc.thePlayer.posX, dz = p.getZ() + 0.5 - mc.thePlayer.posZ;
        float angle = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(-dx, dz)) - mc.thePlayer.rotationYaw);
        String side = Math.abs(angle) < 45 ? "впереди" : Math.abs(angle) > 135 ? "сзади" : angle > 0 ? "справа" : "слева";
        return "(" + (int) Math.sqrt(dx * dx + dz * dz) + " блоков " + side + ")";
    }

    private boolean open(BlockPos p) {
        for (EnumFacing f : EnumFacing.values()) {
            Block n = mc.theWorld.getBlockState(p.offset(f)).getBlock();
            if (!n.isOpaqueCube()) return true;
        }
        return false;
    }

    /** Ствол настоящего дерева: над ним есть листва. Постройки из брёвен не трогаем. */
    private boolean tree(BlockPos p) {
        BlockPos top = p;
        for (int i = 0; i < 12 && mc.theWorld.getBlockState(top.up()).getBlock() instanceof BlockLog; i++) top = top.up();
        return mc.theWorld.getBlockState(top.up()).getBlock().getMaterial() == net.minecraft.block.material.Material.leaves;
    }

    private boolean wanted(String what, BlockPos p) {
        Block b = mc.theWorld.getBlockState(p).getBlock();
        if (what.equals("wood")) return b instanceof BlockLog && tree(p);
        if (what.equals("stone")) return b == Blocks.stone && open(p);
        if (what.equals("dirt")) return (b == Blocks.dirt || b == Blocks.grass) && open(p);
        return b == Blocks.sand && open(p);
    }

    /** Ближайший открытый блок. Внутрь породы не заглядываем. */
    private BlockPos find(String what) {
        BlockPos me = new BlockPos(mc.thePlayer), best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int x = -20; x <= 20; x++) {
            for (int z = -20; z <= 20; z++) {
                for (int y = -3; y <= 7; y++) {
                    BlockPos p = me.add(x, y, z);
                    double d = x * x + z * z + y * y * 3;
                    // не копаем прямо под ногами игрока
                    if (d >= bestDistance || (Math.abs(x) <= 1 && Math.abs(z) <= 1 && y < 0) || !wanted(what, p)) continue;
                    best = p;
                    bestDistance = d;
                }
            }
        }
        return best;
    }

    private void work() {
        if (task == null || block == null || body == null) return;
        double dx = block.getX() + 0.5 - body.posX, dz = block.getZ() + 0.5 - body.posZ;
        if (dx * dx + dz * dz > 6 && mining < 60) {
            // если застрял по дороге, копает издалека через пару секунд
            mining++;
            if (mining < 60) return;
        }
        body.setCurrentItemOrArmor(0, new ItemStack(task.equals("wood") ? Items.iron_axe : task.equals("stone") ? Items.iron_pickaxe : Items.iron_shovel));
        mining = Math.max(mining, 60) + 1;
        if (body.ticksExisted % 5 == 0) {
            IBlockState state = mc.theWorld.getBlockState(block);
            mc.theWorld.playSound(block.getX(), block.getY(), block.getZ(), state.getBlock().stepSound.getStepSound(), 0.6f, 1f, false);
        }
        if (mining < 85) return;
        mining = 0;
        final MinecraftServer server = mc.getIntegratedServer();
        if (server == null) {
            task = null;
            return;
        }
        if (mc.thePlayer.inventory.getFirstEmptyStack() < 0) {
            finish("task_full");
            return;
        }
        final BlockPos target = block;
        final UUID id = mc.thePlayer.getUniqueID();
        final int dimension = mc.thePlayer.dimension;
        final Block expected = mc.theWorld.getBlockState(target).getBlock();
        server.addScheduledTask(new Runnable() {
            public void run() {
                WorldServer world = server.worldServerForDimension(dimension);
                EntityPlayerMP p = server.getConfigurationManager().getPlayerByUUID(id);
                IBlockState state = world.getBlockState(target);
                if (p == null || state.getBlock() != expected) return;
                Item item = expected.getItemDropped(state, world.rand, 0);
                world.destroyBlock(target, false);
                if (item != null) {
                    ItemStack stack = new ItemStack(item, 1, expected.damageDropped(state));
                    if (!p.inventory.addItemStackToInventory(stack)) p.dropPlayerItemWithRandomChoice(stack, false);
                }
            }
        });
        if (--left <= 0) {
            finish("task_done");
            return;
        }
        // мир клиента обновится позже, поэтому сразу убираем блок у себя
        mc.theWorld.setBlockToAir(target);
        block = find(task);
        if (block == null) finish(left < 12 ? "task_done" : "task_none");
    }

    private void finish(String line) {
        task = null;
        block = null;
        if (body != null) body.setCurrentItemOrArmor(0, null);
        say(line);
        jump = 25;
    }

    private void defend() {
        final MinecraftServer server = mc.getIntegratedServer();
        if (!guard || server == null || body.ticksExisted % 12 != 0) return;
        for (Entity en : mc.theWorld.loadedEntityList) {
            if (!(en instanceof IMob) || !(en instanceof EntityLivingBase) || !en.isEntityAlive() || en.getDistanceSqToEntity(mc.thePlayer) > 36) continue;
            final int entity = en.getEntityId(), dimension = mc.thePlayer.dimension;
            final UUID id = mc.thePlayer.getUniqueID();
            server.addScheduledTask(new Runnable() {
                public void run() {
                    Entity target = server.worldServerForDimension(dimension).getEntityByID(entity);
                    EntityPlayerMP p = server.getConfigurationManager().getPlayerByUUID(id);
                    if (target != null && p != null) target.attackEntityFrom(DamageSource.causePlayerDamage(p), 4);
                }
            });
            wave = 8;
            mc.theWorld.spawnParticle(EnumParticleTypes.CRIT_MAGIC, en.posX, en.posY + 1, en.posZ, 0, 0.2, 0);
            return;
        }
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        if (e.entityPlayer == mc.thePlayer && e.target instanceof EntityLivingBase) {
            victim = (EntityLivingBase) e.target;
            victimTime = System.currentTimeMillis();
        }
    }

    private void spawn() {
        body = new Body(mc.theWorld);
        body.setPosition(mc.thePlayer.posX + 1.5, mc.thePlayer.posY, mc.thePlayer.posZ + 1.5);
        body.prevPosX = body.posX;
        body.prevPosY = body.posY;
        body.prevPosZ = body.posZ;
        stay = guard = false;
        task = null;
        guide = block = null;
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
        Body b = body;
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
        double stop = 0.7, leash = 144;
        if (task != null && block != null) {
            tx = block.getX() + 0.5;
            tz = block.getZ() + 0.5;
            stop = 1.6;
            leash = 1600;
        } else if (guide != null) {
            double dx = guide.getX() + 0.5 - mc.thePlayer.posX, dz = guide.getZ() + 0.5 - mc.thePlayer.posZ;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d < 5) {
                guide = null;
            } else {
                tx = mc.thePlayer.posX + dx / d * 5;
                tz = mc.thePlayer.posZ + dz / d * 5;
            }
        }
        double x = b.posX, y = b.posY, z = b.posZ;
        if (!stay) {
            double dx = tx - x, dz = tz - z, d = Math.sqrt(dx * dx + dz * dz);
            if (b.getDistanceSqToEntity(mc.thePlayer) > leash) {
                x = mc.thePlayer.posX + 1;
                z = mc.thePlayer.posZ + 1;
                y = mc.thePlayer.posY;
            } else if (d > stop) {
                double speed = Math.min(d * 0.2, 0.35);
                x += dx / d * speed;
                z += dz / d * speed;
            }
            double base = task != null && block != null ? y : Math.max(y, mc.thePlayer.posY);
            double floor = mc.thePlayer.capabilities.isFlying ? mc.thePlayer.posY : ground(x, base + 0.6, z);
            y += (floor - y) * 0.4;
        }
        if (jump > 0) jump--;
        if (dance > 0) dance--;
        b.setPosition(x, y, z);
        double moved = Math.sqrt((x - b.prevPosX) * (x - b.prevPosX) + (z - b.prevPosZ) * (z - b.prevPosZ));
        b.limbSwingAmount += (Math.min((float) moved * 4, 1f) - b.limbSwingAmount) * 0.4f;
        b.limbSwing += b.limbSwingAmount;

        double lx = task != null && block != null ? block.getX() + 0.5 : mc.thePlayer.posX;
        double lz = task != null && block != null ? block.getZ() + 0.5 : mc.thePlayer.posZ;
        float look = (float) Math.toDegrees(Math.atan2(-(lx - x), lz - z));
        float turn = moved > 0.03 ? (float) Math.toDegrees(Math.atan2(-(x - b.prevPosX), z - b.prevPosZ)) : look;
        if (dance > 0) turn = b.renderYawOffset + 25;
        b.renderYawOffset += MathHelper.wrapAngleTo180_float(turn - b.renderYawOffset) * (dance > 0 ? 1 : 0.3f);
        b.rotationYawHead += MathHelper.wrapAngleTo180_float((dance > 0 ? turn : look) - b.rotationYawHead) * 0.4f;
        b.rotationYaw = b.rotationYawHead;
        // живые мелочи: наклоняет голову, иногда подпрыгивает и машет
        b.rotationPitch = (float) (Math.sin(b.ticksExisted / 37.0) * 10);
        if (moved < 0.02 && random.nextInt(600) == 0) {
            if (random.nextBoolean()) jump = 12;
            else wave = 20;
        }
        b.setSneaking(dance > 0 && dance / 5 % 2 == 0);
        if (wave > 0) wave--;
        // пока говорит, кивает
        if (System.currentTimeMillis() < voiceUntil) b.rotationPitch = (float) (Math.sin(b.ticksExisted * 0.9) * 8);
        boolean swing = wave > 0 || dance > 0 || mining > 60;
        b.swingProgress = swing ? (b.ticksExisted % 8) / 8f : 0;
        if (b.swingProgress < b.prevSwingProgress) b.prevSwingProgress = 0;

        work();
        defend();
        react();
    }

    private void react() {
        long now = System.currentTimeMillis();
        if (greet > 0 && --greet == 0) {
            wave = 30;
            say("greet", " Напиши /bro помощь");
        }
        if (greet > 0) return;
        if (victim != null && victim.deathTime > 0 && now - victimTime < 5000) {
            say("kill");
            jump = 25;
            victim = null;
        }
        float hp = mc.thePlayer.getHealth();
        if (hp > 0 && hp <= 6 && !lowSaid) {
            lowSaid = true;
            say("lowhp");
        }
        if (hp > 10) lowSaid = false;
        boolean dead = hp <= 0;
        if (dead && !wasDead) say("death");
        wasDead = dead;
        if (Client.gift("bro.quiet", 0) == 1) return;

        long time = mc.theWorld.getWorldTime() % 24000;
        boolean dark = time > 13000 && time < 23000 && mc.theWorld.provider.getDimensionId() == 0;
        boolean wet = mc.theWorld.isRaining(), inWater = mc.thePlayer.isInWater();
        boolean low = mc.thePlayer.posY < 30, up = mc.thePlayer.posY > 110;
        ItemStack hand = mc.thePlayer.getHeldItem();
        String item = hand == null ? "" : hand.getItem() instanceof ItemSword ? "sword" : hand.getItem() instanceof ItemPickaxe ? "pick" : "";
        // замечания о том, что вокруг, не чаще раза в 20 секунд
        if (now > nextIdle - 15000 && mc.thePlayer.ticksExisted > 200) {
            String event = dark && !night ? "night" : wet && !rain ? "rain" : inWater && !swimming ? "water"
                    : low && !deep ? "deep" : up && !high ? "high" : !item.isEmpty() && !item.equals(held) && random.nextInt(3) == 0 ? item : null;
            night = dark;
            rain = wet;
            swimming = inWater;
            deep = low;
            high = up;
            held = item;
            if (event != null) say(event);
        }
        if (now > nextIdle && task == null) say("idle");
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent e) {
        Body b = body;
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
            List<String> rows = mc.fontRendererObj.listFormattedStringToWidth(bubble, 150);
            int top = -rows.size() * 10;
            for (int i = 0; i < rows.size(); i++) {
                int half = mc.fontRendererObj.getStringWidth(rows.get(i)) / 2;
                Gui.drawRect(-half - 3, top + i * 10 - 1, half + 3, top + i * 10 + 9, 0xC0101820);
                mc.fontRendererObj.drawString(rows.get(i), -half, top + i * 10, 0xFFFFFF);
            }
            GlStateManager.popMatrix();
        }
    }
}
